package fi.jspit.expensecalculator.domain

import java.math.BigDecimal

/** How often a fixed expense is paid. Monthly equivalents divide the amount by [months]. */
enum class Period(val months: Int) {
    MONTHLY(1),
    QUARTERLY(3),
    ANNUAL(12),
}

/**
 * A fixed expense is an amount per period that does not depend on sales (rent, insurance, salaries).
 * A variable expense is a percentage of net revenue (materials, payment fees, commissions).
 */
enum class CostType { FIXED, VARIABLE }

data class Category(
    val id: Long,
    val name: String,
    /** Index into the chart palette, see `ui/Theme.kt`. */
    val color: Int,
)

data class Expense(
    val id: Long = 0,
    val scenarioId: Long = 0,
    val categoryId: Long? = null,
    val name: String,
    val type: CostType = CostType.FIXED,
    /** Fixed expenses: the amount per [period], with or without VAT as given by [includesVat]. */
    val amount: BigDecimal = BigDecimal.ZERO,
    val period: Period = Period.MONTHLY,
    /** Month of the first payment in the year (1–12) for quarterly and annual expenses. */
    val paymentMonth: Int = 1,
    /** VAT rate of the expense in percent, for example 25.5. */
    val vatRate: BigDecimal = BigDecimal.ZERO,
    val includesVat: Boolean = false,
    /** Variable expenses: percentage of net revenue, for example 32 for 32 %. */
    val percentOfRevenue: BigDecimal = BigDecimal.ZERO,
    /** Excluded expenses stay in the list but are left out of every calculation. */
    val included: Boolean = true,
    val notes: String = "",
    val position: Int = 0,
)

data class Scenario(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    /** Expected net revenue (excluding VAT) per month. */
    val expectedMonthlyRevenue: BigDecimal = BigDecimal.ZERO,
    /** VAT rate charged on sales, used to show revenue including VAT. */
    val salesVatRate: BigDecimal = BigDecimal("25.5"),
    /**
     * A VAT-registered business deducts the VAT of its purchases, so expenses count without VAT. Otherwise the
     * VAT paid is part of the cost, and sales carry no VAT.
     */
    val vatRegistered: Boolean = true,
    /** Profit before taxes that the business wants to make per month. */
    val targetMonthlyProfit: BigDecimal = BigDecimal.ZERO,
    /** Average net price of one sale (a customer, a unit, an hour); used to express break-even as a count. */
    val averageSalePrice: BigDecimal? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

data class ScenarioWithExpenses(val scenario: Scenario, val expenses: List<Expense>)

/** Limits shared by the editor, CSV import and the database layer. */
object Limits {
    val MAX_AMOUNT: BigDecimal = BigDecimal("1000000000000") // one trillion
    val MAX_PERCENT: BigDecimal = BigDecimal("100")
    const val MAX_NAME = 120
    const val MAX_NOTES = 2000
    const val MAX_DESCRIPTION = 1000
    const val MAX_MONEY_DECIMALS = 2
    const val MAX_PERCENT_DECIMALS = 4
}
