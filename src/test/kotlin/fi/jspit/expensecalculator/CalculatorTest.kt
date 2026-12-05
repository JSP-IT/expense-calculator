package fi.jspit.expensecalculator

import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.ComparedFigure
import fi.jspit.expensecalculator.domain.Comparison
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.Vat
import fi.jspit.expensecalculator.domain.round
import fi.jspit.expensecalculator.domain.toPercent
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun d(s: String) = BigDecimal(s)

/** Compares money after rounding to cents, which is what the user sees. */
private fun assertMoney(expected: String, actual: BigDecimal?) = assertEquals(d(expected), actual?.round())

private fun fixed(name: String, amount: String, period: Period = Period.MONTHLY, vat: String = "0", includesVat: Boolean = false, month: Int = 1, category: Long? = null) =
    Expense(name = name, amount = d(amount), period = period, vatRate = d(vat), includesVat = includesVat, paymentMonth = month, categoryId = category)

private fun variable(name: String, percent: String, category: Long? = null) =
    Expense(name = name, type = CostType.VARIABLE, percentOfRevenue = d(percent), categoryId = category)

class CalculatorTest {
    private val scenario = Scenario(
        id = 1,
        name = "Shop",
        expectedMonthlyRevenue = d("10000"),
        salesVatRate = d("25.5"),
        vatRegistered = true,
        targetMonthlyProfit = d("1000"),
        averageSalePrice = d("20"),
    )
    private val expenses = listOf(
        fixed("Rent", "1255", vat = "25.5", includesVat = true, category = 1), // 1000 without VAT
        fixed("Insurance", "1200", Period.ANNUAL, month = 1, category = 2), // 100 / month
        fixed("Advertising", "300", Period.QUARTERLY, month = 2, category = 3), // 100 / month
        variable("Materials", "30", category = 4),
        variable("Card fees", "2", category = 2),
        fixed("Second shop", "5000").copy(included = false),
    )
    private val result = Calculator.calculate(scenario, expenses)

    @Test
    fun `aggregates fixed costs per month, spreading quarterly and annual costs evenly`() {
        assertMoney("1200.00", result.fixedMonthly)
        assertEquals(5, result.expenseCount)
    }

    @Test
    fun `variable costs are a share of the expected revenue`() {
        assertEquals(d("0.32"), result.variableRatio.stripTrailingZeros())
        assertMoney("3200.00", result.variableMonthly)
        assertMoney("4400.00", result.totalMonthly)
        assertMoney("52800.00", result.totalAnnual)
        assertEquals(d("68.0"), result.contributionMarginRatio.toPercent())
    }

    @Test
    fun `break-even revenue is fixed costs divided by the contribution margin`() {
        // 1200 / 0.68 = 1764.70588...
        assertMoney("1764.71", result.breakEvenMonthly)
        assertMoney("21176.47", result.breakEvenAnnual)
        // 1764.71 / 20 = 88.2 -> 89 sales are needed
        assertEquals(d("89"), result.breakEvenSalesPerMonth)
    }

    @Test
    fun `revenue requirement includes the target profit and sales VAT`() {
        // (1200 + 1000) / 0.68 = 3235.29411...
        assertMoney("3235.29", result.requiredMonthlyRevenue)
        // 3235.29411... * 1.255 = 4060.29411...
        assertMoney("4060.29", result.requiredMonthlyRevenueWithVat)
    }

    @Test
    fun `profit, profit margin and margin of safety at the expected revenue`() {
        assertMoney("5600.00", result.profitMonthly)
        assertMoney("67200.00", result.profitAnnual)
        assertEquals(d("56.0"), result.profitMargin!!.toPercent())
        assertEquals(d("82.4"), result.safetyMargin!!.toPercent())
    }

    @Test
    fun `at break-even revenue the profit is zero`() {
        val atBreakEven = Calculator.calculate(scenario.copy(expectedMonthlyRevenue = result.breakEvenMonthly!!), expenses)
        assertMoney("0.00", atBreakEven.profitMonthly)
        val atRequired = Calculator.calculate(scenario.copy(expectedMonthlyRevenue = result.requiredMonthlyRevenue!!), expenses)
        assertMoney("1000.00", atRequired.profitMonthly)
    }

    @Test
    fun `quarterly and annual costs fall in their payment months`() {
        val months = result.profile.months.map { it.round() }
        assertEquals(d("5400.00"), months[0]) // January: insurance
        assertEquals(d("4500.00"), months[1]) // February: advertising
        assertEquals(d("4200.00"), months[2])
        assertEquals(d("4500.00"), months[4]) // May
        assertEquals(d("4500.00"), months[10]) // November
        assertMoney("4400.00", result.profile.average)
        assertMoney("5400.00", result.profile.highest)
        assertMoney("4200.00", result.profile.lowest)
    }

    @Test
    fun `quarterly payments repeat every three months from any first month`() {
        val e = fixed("Fee", "90", Period.QUARTERLY, month = 11)
        assertEquals(listOf(2, 5, 8, 11), (1..12).filter { Calculator.isPaidIn(e, it) })
        assertEquals(listOf(7), (1..12).filter { Calculator.isPaidIn(fixed("Tax", "1", Period.ANNUAL, month = 7), it) })
        assertEquals(12, (1..12).count { Calculator.isPaidIn(fixed("Rent", "1"), it) })
    }

    @Test
    fun `excluded expenses are left out of every figure`() {
        assertTrue(result.byCategory.none { it.monthly.round() == d("5000.00") })
        assertMoney("4400.00", result.totalMonthly)
    }

    @Test
    fun `costs by category add up to the total and are sorted by size`() {
        assertEquals(listOf(4L, 1L, 2L, 3L), result.byCategory.map { it.categoryId })
        assertMoney("3000.00", result.byCategory[0].monthly)
        assertMoney("300.00", result.byCategory[2].monthly) // insurance 100 + card fees 200
        assertMoney("4400.00", result.byCategory.fold(BigDecimal.ZERO) { a, c -> a + c.monthly })
        assertEquals(d("1.0000"), result.byCategory.fold(BigDecimal.ZERO) { a, c -> a + c.share }.setScale(4, java.math.RoundingMode.HALF_UP))
    }

    @Test
    fun `VAT is deducted for registered businesses and is a cost otherwise`() {
        val gross = fixed("Rent", "1255", vat = "25.5", includesVat = true)
        val net = fixed("Software", "100", vat = "25.5", includesVat = false)
        assertMoney("1000.00", Calculator.monthlyEquivalent(gross, vatRegistered = true))
        assertMoney("1255.00", Calculator.monthlyEquivalent(gross, vatRegistered = false))
        assertMoney("100.00", Calculator.monthlyEquivalent(net, vatRegistered = true))
        assertMoney("125.50", Calculator.monthlyEquivalent(net, vatRegistered = false))
        assertMoney("80.00", Vat.net(d("100"), d("25"), includesVat = true))
        assertMoney("124.00", Vat.gross(d("100"), d("24"), includesVat = false))
    }

    @Test
    fun `without VAT registration the revenue requirement has no sales VAT`() {
        val r = Calculator.calculate(scenario.copy(vatRegistered = false), expenses)
        assertMoney("1255.00", Calculator.monthlyEquivalent(expenses[0], false))
        assertEquals(r.requiredMonthlyRevenue, r.requiredMonthlyRevenueWithVat)
    }

    @Test
    fun `there is no break-even point when variable costs take all revenue`() {
        val r = Calculator.calculate(scenario, listOf(fixed("Rent", "1000"), variable("Goods", "60"), variable("Commission", "40")))
        assertNull(r.breakEvenMonthly)
        assertNull(r.requiredMonthlyRevenue)
        assertNull(r.breakEvenSalesPerMonth)
        assertNull(r.safetyMargin)
        assertMoney("-1000.00", r.profitMonthly)
    }

    @Test
    fun `without fixed costs the break-even revenue is zero`() {
        val r = Calculator.calculate(scenario, listOf(variable("Goods", "40")))
        assertMoney("0.00", r.breakEvenMonthly)
        assertEquals(d("0"), r.breakEvenSalesPerMonth)
    }

    @Test
    fun `an empty scenario and zero revenue do not divide by zero`() {
        val r = Calculator.calculate(scenario.copy(expectedMonthlyRevenue = BigDecimal.ZERO), emptyList())
        assertMoney("0.00", r.totalMonthly)
        assertNull(r.profitMargin)
        assertNull(r.safetyMargin)
        assertTrue(r.byCategory.isEmpty())
    }

    @Test
    fun `money is rounded to cents half away from zero, only at the end`() {
        assertEquals(d("0.01"), d("0.005").round())
        assertEquals(d("-0.01"), d("-0.005").round())
        assertEquals(d("2.68"), d("2.675").round()) // exact decimal, unlike the double 2.675
        assertEquals(d("0.00"), d("0.0049").round())
        // 100 per year is 8.333... per month; twelve months add back up to exactly 100.00.
        val r = Calculator.calculate(scenario, listOf(fixed("Licence", "100", Period.ANNUAL)))
        assertMoney("8.33", r.fixedMonthly)
        assertMoney("100.00", r.totalAnnual.subtract(r.variableMonthly.multiply(BigDecimal(12))))
        // Three expenses of 0.333... per month do not lose a cent when added before rounding.
        val thirds = List(3) { fixed("Part", "1", Period.QUARTERLY) }
        assertMoney("1.00", Calculator.calculate(scenario, thirds).fixedMonthly)
    }

    @Test
    fun `scenario comparison shows differences against the first scenario`() {
        val bigger = Calculator.calculate(
            scenario.copy(id = 2, name = "Bigger", expectedMonthlyRevenue = d("12000")),
            expenses + fixed("Extra rent", "800"),
        )
        val results = listOf(result, bigger)
        val total = Comparison.row(results, ComparedFigure.TOTAL_MONTHLY)
        assertMoney("4400.00", total.values[0])
        assertMoney("5840.00", total.values[1]) // 2000 fixed + 32 % of 12000
        assertNull(total.differences[0])
        assertMoney("1440.00", total.differences[1])
        val profit = Comparison.row(results, ComparedFigure.PROFIT_MONTHLY)
        assertMoney("560.00", profit.differences[1]) // 6160 - 5600
        assertEquals("Bigger", Comparison.mostProfitable(results)!!.scenario.name)
        assertEquals("Shop", Comparison.lowestBreakEven(results)!!.scenario.name)
    }

    @Test
    fun `comparison handles scenarios that cannot break even`() {
        val impossible = Calculator.calculate(scenario.copy(id = 3, name = "Impossible"), listOf(fixed("Rent", "1"), variable("All", "100")))
        val row = Comparison.row(listOf(result, impossible), ComparedFigure.BREAK_EVEN_MONTHLY)
        assertNull(row.values[1])
        assertNull(row.differences[1])
        assertEquals("Shop", Comparison.lowestBreakEven(listOf(impossible, result))!!.scenario.name)
        assertFalse(Comparison.lowestBreakEven(listOf(impossible)) != null)
    }
}
