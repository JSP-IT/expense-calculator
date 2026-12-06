package fi.jspit.expensecalculator

import fi.jspit.expensecalculator.i18n.En
import fi.jspit.expensecalculator.i18n.Fi
import fi.jspit.expensecalculator.i18n.Formats
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.i18n.NumberError
import fi.jspit.expensecalculator.i18n.Numbers
import fi.jspit.expensecalculator.i18n.Parsed
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FormatsTest {
    private val fi = Formats(Language.FI)
    private val en = Formats(Language.EN)
    private val nbsp = '\u00A0'

    @Test
    fun `formats money per language with rounding half away from zero`() {
        assertEquals("1${nbsp}234,57${nbsp}€", fi.money(BigDecimal("1234.565")))
        assertEquals("€1,234.57", en.money(BigDecimal("1234.565")))
        assertEquals("-35,50${nbsp}€", fi.money(BigDecimal("-35.5")))
        assertEquals("-€35.50", en.money(BigDecimal("-35.5")))
        assertEquals("€0.00", en.money(BigDecimal("-0.004")))
        assertEquals("1${nbsp}234${nbsp}568${nbsp}€", fi.moneyShort(BigDecimal("1234567.5")))
        assertEquals("+€12.00", en.moneyDifference(BigDecimal("12")))
        assertEquals("-€12.00", en.moneyDifference(BigDecimal("-12")))
    }

    @Test
    fun `formats percentages and input values`() {
        assertEquals("25,5${nbsp}%", fi.percent(BigDecimal("25.50")))
        assertEquals("32%", en.percent(BigDecimal("32.00")))
        assertEquals("82.4%", en.percentOfRatio(BigDecimal("0.82352941")))
        assertEquals("1234,50", fi.input(BigDecimal("1234.5")))
        assertEquals("1234.50", en.input(BigDecimal("1234.5")))
        assertEquals("13,5", fi.percentInput(BigDecimal("13.500")))
        assertEquals("10", en.percentInput(BigDecimal("1E+1")))
        assertEquals("89", en.count(BigDecimal("88.2")))
    }

    @Test
    fun `month names follow the language`() {
        assertEquals("Tammikuu", fi.monthName(1))
        assertEquals("January", en.monthName(1))
        assertEquals("Feb", en.monthName(2, short = true))
    }

    private fun parse(text: String, lang: Language = Language.FI, decimals: Int = 2) =
        Numbers.parse(text, lang, decimals, BigDecimal("1000000"))

    private fun value(text: String, lang: Language = Language.FI) = (parse(text, lang) as Parsed.Ok).value

    @Test
    fun `reads numbers typed in either convention`() {
        assertEquals(BigDecimal("1234.5"), value("1234,5"))
        assertEquals(BigDecimal("1234.50"), value("1 234,50"))
        assertEquals(BigDecimal("1234.50"), value("1${nbsp}234,50 €"))
        assertEquals(BigDecimal("1234.5"), value("1234.5"))
        assertEquals(BigDecimal("1234.50"), value("1.234,50"))
        assertEquals(BigDecimal("1234.50"), value("1,234.50", Language.EN))
        assertEquals(BigDecimal("1234"), value("1,234", Language.EN))
        assertEquals(BigDecimal("12.5"), value("12,5", Language.EN))
        assertEquals(BigDecimal("1.234"), (parse("1,234", Language.FI, 3) as Parsed.Ok).value)
        assertEquals(BigDecimal("25.5"), value("25,5 %"))
        assertEquals(BigDecimal("40"), value("€40", Language.EN))
    }

    @Test
    fun `rejects what is not a valid amount`() {
        assertEquals(Parsed.Error(NumberError.EMPTY), parse("  "))
        assertEquals(Parsed.Error(NumberError.INVALID), parse("12a"))
        assertEquals(Parsed.Error(NumberError.INVALID), parse("1e5"))
        assertEquals(Parsed.Error(NumberError.INVALID), parse("1,2,3"))
        assertEquals(Parsed.Error(NumberError.NEGATIVE), parse("-5"))
        assertEquals(Parsed.Error(NumberError.TOO_LARGE), parse("1000000,01"))
        assertEquals(Parsed.Error(NumberError.TOO_MANY_DECIMALS), parse("1,005"))
        assertTrue(Numbers.parse("-5", Language.EN, 2, BigDecimal.TEN, allowNegative = true) is Parsed.Ok)
        assertEquals(0, BigDecimal("1.5").compareTo(value("1,500"))) // trailing zeros are not extra decimals
    }

    @Test
    fun `both languages have the same parametrised texts`() {
        assertTrue(Fi.expenseCount(2).contains("2"))
        assertEquals("1 expense", En.expenseCount(1))
        assertTrue(Fi.importLine(7, "x").contains("7"))
        assertTrue(En.noBreakEven("80%").contains("80%"))
    }
}
