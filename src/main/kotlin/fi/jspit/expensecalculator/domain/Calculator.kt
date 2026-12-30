package fi.jspit.expensecalculator.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Decimal arithmetic rules (see docs/calculations.md):
 * - Amounts are [BigDecimal], never floating point.
 * - Intermediate results keep full precision; divisions use 34 significant digits ([MC], IEEE 754 decimal128).
 * - Only displayed and exported values are rounded, to cents, half away from zero ([round]).
 */
val MC: MathContext = MathContext.DECIMAL128
private val HUNDRED = BigDecimal(100)
private val TWELVE = BigDecimal(12)

/** Rounds money to cents, half away from zero (0.005 → 0.01, -0.005 → -0.01). */
fun BigDecimal.round(): BigDecimal = setScale(2, RoundingMode.HALF_UP)

/** Rounds a ratio (0.25 = 25 %) to a percentage with [decimals] decimals. */
fun BigDecimal.toPercent(decimals: Int = 1): BigDecimal = multiply(HUNDRED).setScale(decimals, RoundingMode.HALF_UP)

fun percentToRatio(percent: BigDecimal): BigDecimal = percent.divide(HUNDRED, MC)

object Vat {
    /** The amount without VAT. */
    fun net(amount: BigDecimal, ratePercent: BigDecimal, includesVat: Boolean): BigDecimal =
        if (includesVat) amount.divide(BigDecimal.ONE + percentToRatio(ratePercent), MC) else amount

    /** The amount including VAT. */
    fun gross(amount: BigDecimal, ratePercent: BigDecimal, includesVat: Boolean): BigDecimal =
        if (includesVat) amount else amount.multiply(BigDecimal.ONE + percentToRatio(ratePercent), MC)
}

/** Monthly figures of one category at the expected revenue. */
data class CategoryShare(val categoryId: Long?, val monthly: BigDecimal, val share: BigDecimal)

/** Payments in each calendar month (index 0 = January) at the expected revenue. */
data class MonthlyProfile(val months: List<BigDecimal>) {
    val average: BigDecimal get() = months.fold(BigDecimal.ZERO, BigDecimal::add).divide(TWELVE, MC)
    val highest: BigDecimal get() = months.max()
    val lowest: BigDecimal get() = months.min()
}

data class ScenarioResult(
    val scenario: Scenario,
    /** Fixed costs per month (quarterly and annual costs spread evenly). */
    val fixedMonthly: BigDecimal,
    /** Sum of the variable percentages as a ratio of net revenue (0.35 = 35 %). */
    val variableRatio: BigDecimal,
    /** Variable costs per month at the expected revenue. */
    val variableMonthly: BigDecimal,
    /** Average operating costs per month at the expected revenue. */
    val totalMonthly: BigDecimal,
    val totalAnnual: BigDecimal,
    /** 1 - variable ratio: the part of each euro of revenue left to cover fixed costs and profit. */
    val contributionMarginRatio: BigDecimal,
    /** Net revenue per month at which the profit is zero; null if variable costs take all revenue. */
    val breakEvenMonthly: BigDecimal?,
    val breakEvenAnnual: BigDecimal?,
    /** Number of average sales per month to break even (rounded up); null without an average sale price. */
    val breakEvenSalesPerMonth: BigDecimal?,
    /** Net revenue per month needed for the target profit. */
    val requiredMonthlyRevenue: BigDecimal?,
    /** [requiredMonthlyRevenue] including sales VAT (the same without VAT registration). */
    val requiredMonthlyRevenueWithVat: BigDecimal?,
    val profitMonthly: BigDecimal,
    val profitAnnual: BigDecimal,
    /** Profit as a ratio of the expected revenue; null when there is no revenue. */
    val profitMargin: BigDecimal?,
    /** How far revenue may fall before a loss, as a ratio of the expected revenue; null without break-even. */
    val safetyMargin: BigDecimal?,
    val byCategory: List<CategoryShare>,
    val profile: MonthlyProfile,
    val expenseCount: Int,
)

/** What one hour or unit costs, and what it was counted from. */
data class UnitCostResult(
    val unitCost: UnitCost,
    /** The chosen expenses that are included in the calculations. */
    val expenses: List<Expense>,
    /** Chosen expenses that are left out because they are excluded in the scenario. */
    val excluded: Int,
    /** The monthly cost of [expenses], unrounded. */
    val monthlyCost: BigDecimal,
    /** [monthlyCost] divided by the units of a month, unrounded. */
    val perUnit: BigDecimal,
    /** Whether the cost includes the VAT of the purchases (a business that is not VAT registered cannot deduct it). */
    val vatIncluded: Boolean,
    /** The VAT rate that all [expenses] share, in percent; null with several rates or a percentage of revenue. */
    val vatRate: BigDecimal?,
) {
    /** Whether part of the cost depends on the expected revenue. */
    val dependsOnRevenue: Boolean get() = expenses.any { it.type == CostType.VARIABLE }

    /** The cost as it is shown and exported: at most four decimals, half away from zero. */
    val rounded: BigDecimal get() = perUnit.setScale(Limits.MAX_UNIT_COST_DECIMALS, RoundingMode.HALF_UP)

    val exportable: Boolean
        get() = rounded.signum() > 0 && rounded <= Limits.MAX_UNIT_COST && expenses.size <= Limits.MAX_UNIT_COST_EXPENSES
}

object Calculator {
    /**
     * The cost of a fixed expense for the business: without VAT when the business is VAT registered (it deducts
     * the VAT), otherwise including VAT.
     */
    fun effectiveAmount(expense: Expense, vatRegistered: Boolean): BigDecimal =
        if (vatRegistered) {
            Vat.net(expense.amount, expense.vatRate, expense.includesVat)
        } else {
            Vat.gross(expense.amount, expense.vatRate, expense.includesVat)
        }

    /** The cost of a fixed expense spread evenly over the months. Zero for variable expenses. */
    fun monthlyEquivalent(expense: Expense, vatRegistered: Boolean): BigDecimal =
        if (expense.type != CostType.FIXED) {
            BigDecimal.ZERO
        } else {
            effectiveAmount(expense, vatRegistered).divide(BigDecimal(expense.period.months), MC)
        }

    /** Monthly cost of an expense at the given net revenue (variable expenses scale with revenue). */
    fun monthlyCost(expense: Expense, vatRegistered: Boolean, monthlyRevenue: BigDecimal): BigDecimal =
        when (expense.type) {
            CostType.FIXED -> monthlyEquivalent(expense, vatRegistered)
            CostType.VARIABLE -> monthlyRevenue.multiply(percentToRatio(expense.percentOfRevenue), MC)
        }

    /**
     * What one hour or unit costs: the monthly cost of the chosen, included expenses divided by the hours or units of
     * a month. Variable expenses count at the expected revenue of the scenario.
     */
    fun unitCost(scenario: Scenario, expenses: List<Expense>, unitCost: UnitCost): UnitCostResult {
        val chosen = expenses.filter { it.id in unitCost.expenseIds }
        val counted = chosen.filter { it.included }
        val monthly = counted.fold(BigDecimal.ZERO) { sum, e ->
            sum + monthlyCost(e, scenario.vatRegistered, scenario.expectedMonthlyRevenue)
        }
        val rates = counted.map { it.vatRate.stripTrailingZeros() }.distinct()
        return UnitCostResult(
            unitCost = unitCost,
            expenses = counted,
            excluded = chosen.size - counted.size,
            monthlyCost = monthly,
            perUnit = if (unitCost.unitsPerMonth.signum() > 0) monthly.divide(unitCost.unitsPerMonth, MC) else BigDecimal.ZERO,
            vatIncluded = !scenario.vatRegistered,
            vatRate = rates.singleOrNull()?.takeIf { counted.all { it.type == CostType.FIXED } },
        )
    }

    /** Whether a fixed expense is paid in [month] (1–12). */
    fun isPaidIn(expense: Expense, month: Int): Boolean {
        val first = ((expense.paymentMonth - 1).mod(12)) + 1
        return when (expense.period) {
            Period.MONTHLY -> true
            Period.QUARTERLY -> (month - first).mod(3) == 0
            Period.ANNUAL -> month == first
        }
    }

    /** Net revenue at which revenue covers fixed costs plus [profit]; null if variable costs take it all. */
    fun revenueFor(fixedMonthly: BigDecimal, variableRatio: BigDecimal, profit: BigDecimal): BigDecimal? {
        val margin = BigDecimal.ONE - variableRatio
        if (margin.signum() <= 0) return null
        return (fixedMonthly + profit).divide(margin, MC)
    }

    fun calculate(scenario: Scenario, expenses: List<Expense>): ScenarioResult {
        val active = expenses.filter { it.included }
        val registered = scenario.vatRegistered
        val revenue = scenario.expectedMonthlyRevenue

        val fixedMonthly = active.fold(BigDecimal.ZERO) { sum, e -> sum + monthlyEquivalent(e, registered) }
        val variableRatio = active.filter { it.type == CostType.VARIABLE }
            .fold(BigDecimal.ZERO) { sum, e -> sum + percentToRatio(e.percentOfRevenue) }
        val variableMonthly = revenue.multiply(variableRatio, MC)
        val totalMonthly = fixedMonthly + variableMonthly
        val contribution = BigDecimal.ONE - variableRatio

        val breakEven = revenueFor(fixedMonthly, variableRatio, BigDecimal.ZERO)
        val required = revenueFor(fixedMonthly, variableRatio, scenario.targetMonthlyProfit)
        val salesVat = if (registered) percentToRatio(scenario.salesVatRate) else BigDecimal.ZERO
        val price = scenario.averageSalePrice?.takeIf { it.signum() > 0 }
        val breakEvenSales = if (breakEven != null && price != null) {
            breakEven.divide(price, MC).setScale(0, RoundingMode.CEILING)
        } else {
            null
        }

        val profit = revenue - totalMonthly
        val byCategory = active.groupBy { it.categoryId }
            .map { (category, items) ->
                category to items.fold(BigDecimal.ZERO) { sum, e -> sum + monthlyCost(e, registered, revenue) }
            }
            .filter { it.second.signum() != 0 }
            .sortedByDescending { it.second }
            .map { (category, monthly) ->
                CategoryShare(
                    categoryId = category,
                    monthly = monthly,
                    share = if (totalMonthly.signum() == 0) BigDecimal.ZERO else monthly.divide(totalMonthly, MC),
                )
            }

        val profile = MonthlyProfile(
            (1..12).map { month ->
                active.fold(variableMonthly) { sum, e ->
                    if (e.type == CostType.FIXED && isPaidIn(e, month)) sum + effectiveAmount(e, registered) else sum
                }
            },
        )

        return ScenarioResult(
            scenario = scenario,
            fixedMonthly = fixedMonthly,
            variableRatio = variableRatio,
            variableMonthly = variableMonthly,
            totalMonthly = totalMonthly,
            totalAnnual = totalMonthly * TWELVE,
            contributionMarginRatio = contribution,
            breakEvenMonthly = breakEven,
            breakEvenAnnual = breakEven?.times(TWELVE),
            breakEvenSalesPerMonth = breakEvenSales,
            requiredMonthlyRevenue = required,
            requiredMonthlyRevenueWithVat = required?.multiply(BigDecimal.ONE + salesVat, MC),
            profitMonthly = profit,
            profitAnnual = profit * TWELVE,
            profitMargin = if (revenue.signum() > 0) profit.divide(revenue, MC) else null,
            safetyMargin = if (breakEven != null && revenue.signum() > 0) (revenue - breakEven).divide(revenue, MC) else null,
            byCategory = byCategory,
            profile = profile,
            expenseCount = active.size,
        )
    }
}

/** One key figure of a scenario compared with the baseline (the first scenario). */
data class ComparisonRow(val values: List<BigDecimal?>, val differences: List<BigDecimal?>)

enum class ComparedFigure(val pick: (ScenarioResult) -> BigDecimal?) {
    EXPECTED_REVENUE({ it.scenario.expectedMonthlyRevenue }),
    FIXED_MONTHLY({ it.fixedMonthly }),
    VARIABLE_MONTHLY({ it.variableMonthly }),
    TOTAL_MONTHLY({ it.totalMonthly }),
    TOTAL_ANNUAL({ it.totalAnnual }),
    BREAK_EVEN_MONTHLY({ it.breakEvenMonthly }),
    REQUIRED_REVENUE({ it.requiredMonthlyRevenue }),
    PROFIT_MONTHLY({ it.profitMonthly }),
    PROFIT_ANNUAL({ it.profitAnnual }),
}

object Comparison {
    /** Values of [figure] for each result and their differences to the first result (the baseline). */
    fun row(results: List<ScenarioResult>, figure: ComparedFigure): ComparisonRow {
        val values = results.map(figure.pick)
        val base = values.firstOrNull()
        val differences = values.mapIndexed { i, v -> if (i == 0 || v == null || base == null) null else v - base }
        return ComparisonRow(values, differences)
    }

    /** The scenario with the highest monthly profit, or null for an empty list. */
    fun mostProfitable(results: List<ScenarioResult>): ScenarioResult? = results.maxByOrNull { it.profitMonthly }

    /** The scenario with the lowest break-even revenue; scenarios that cannot break even come last. */
    fun lowestBreakEven(results: List<ScenarioResult>): ScenarioResult? =
        results.filter { it.breakEvenMonthly != null }.minByOrNull { it.breakEvenMonthly!! }
}
