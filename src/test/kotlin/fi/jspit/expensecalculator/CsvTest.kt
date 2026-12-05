package fi.jspit.expensecalculator

import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.io.Csv
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CsvTest {
    private val categories = listOf(Category(1, "Premises", 0), Category(2, "Materials", 2))
    private val expenses = listOf(
        Expense(name = "Rent", categoryId = 1, amount = BigDecimal("2400.50"), vatRate = BigDecimal("25.5"), includesVat = true),
        Expense(name = "Insurance; annual", amount = BigDecimal("1450"), period = Period.ANNUAL, paymentMonth = 3, notes = "Policy \"A\"\nrenewed"),
        Expense(name = "Coffee", categoryId = 2, type = CostType.VARIABLE, percentOfRevenue = BigDecimal("31.25"), included = false),
    )

    @Test
    fun `exports Finnish with semicolons, decimal commas and a byte order mark`() {
        val text = Csv.export(expenses, categories, Language.FI)
        assertTrue(text.startsWith("\uFEFF"))
        val lines = text.removePrefix("\uFEFF").split("\r\n")
        assertEquals("Nimi;Kategoria;Tyyppi;Summa;Jakso;Maksukuukausi;Alv %;Summa sisältää alv:n;Prosenttia myynnistä;Mukana;Muistiinpanot", lines[0])
        assertEquals("Rent;Premises;kiinteä;2400,5;kuukausittain;1;25,5;kyllä;;kyllä;", lines[1])
        assertTrue(lines[2].startsWith("\"Insurance; annual\";;kiinteä;1450;vuosittain;3;0;ei;;kyllä;\"Policy \"\"A\"\"\nrenewed\""))
    }

    @Test
    fun `exports English with commas and decimal points`() {
        val lines = Csv.export(expenses, categories, Language.EN).removePrefix("\uFEFF").split("\r\n")
        assertEquals("Coffee,Materials,variable,,,,0,no,31.25,no,", lines.first { it.startsWith("Coffee") })
    }

    @Test
    fun `round-trips through export and import in both languages`() {
        for (lang in Language.entries) {
            val result = Csv.import(Csv.export(expenses, categories, lang), lang)
            assertTrue(result.ok, result.problems.toString())
            assertEquals(3, result.rows.size)
            val (rent, insurance, coffee) = result.rows
            assertEquals("Premises", rent.categoryName)
            assertEquals(0, BigDecimal("2400.50").compareTo(rent.expense.amount))
            assertTrue(rent.expense.includesVat)
            assertEquals("Insurance; annual", insurance.expense.name)
            assertEquals(Period.ANNUAL, insurance.expense.period)
            assertEquals(3, insurance.expense.paymentMonth)
            assertEquals("Policy \"A\"\nrenewed", insurance.expense.notes)
            assertEquals(CostType.VARIABLE, coffee.expense.type)
            assertEquals(0, BigDecimal("31.25").compareTo(coffee.expense.percentOfRevenue))
            assertFalse(coffee.expense.included)
        }
    }

    @Test
    fun `a Finnish file can be imported with English settings and the other way round`() {
        val fi = Csv.export(expenses, categories, Language.FI)
        assertTrue(Csv.import(fi, Language.EN).ok)
        val en = Csv.export(expenses, categories, Language.EN)
        assertTrue(Csv.import(en, Language.FI).ok)
    }

    @Test
    fun `neutralizes spreadsheet formulas and restores them on import`() {
        val evil = listOf(Expense(name = "=HYPERLINK(\"http://x\")", amount = BigDecimal.ONE, notes = "+1", categoryId = 9))
        val text = Csv.export(evil, listOf(Category(9, "@cat", 0)), Language.EN)
        val row = text.removePrefix("\uFEFF").split("\r\n")[1]
        assertTrue(row.startsWith("\"'=HYPERLINK(\"\"http://x\"\")\",'@cat,"), row)
        assertTrue(row.endsWith(",'+1"), row)
        val back = Csv.import(text, Language.EN).rows.single()
        assertEquals("=HYPERLINK(\"http://x\")", back.expense.name)
        assertEquals("@cat", back.categoryName)
        assertEquals("+1", back.expense.notes)
    }

    @Test
    fun `imports a minimal hand-written file with defaults`() {
        val text = "name;type;amount\nRent;fixed;1 200,00\nGoods;variable;\n"
        val result = Csv.import(text, Language.FI)
        assertEquals(Csv.Column.PERCENT, result.problems.single().column) // Goods has no percentage
        assertTrue(result.rows.isEmpty())
        val ok = Csv.import("Name,Type,Amount,Percent of revenue\nRent,fixed,1200\nGoods,variable,,35\n", Language.EN)
        assertTrue(ok.ok, ok.problems.toString())
        assertEquals(Period.MONTHLY, ok.rows[0].expense.period)
        assertEquals(0, BigDecimal("35").compareTo(ok.rows[1].expense.percentOfRevenue))
        assertTrue(ok.rows.all { it.expense.included && it.categoryName == null })
    }

    @Test
    fun `reports every problem with its line and imports nothing`() {
        val text = listOf(
            "Name,Type,Amount,Period,Payment month,VAT %,Percent of revenue,Included",
            "Rent,fixed,1200,monthly,1,25.5,,yes",
            ",fixed,10,monthly,1,0,,yes",
            "Phone,fixed,abc,weekly,13,120,,maybe",
            "Goods,variable,,,,0,150,yes",
            "Fee,flat,10,,,,,",
            "Tax,fixed,-5,,,,,",
            "Cents,fixed,1.005,,,,,",
        ).joinToString("\n")
        val result = Csv.import(text, Language.EN)
        assertFalse(result.ok)
        assertTrue(result.rows.isEmpty())
        val byLine = result.problems.groupBy { it.line }
        assertEquals(setOf(3, 4, 5, 6, 7, 8), byLine.keys)
        assertEquals(Csv.Problem.Kind.REQUIRED, byLine.getValue(3).single().kind)
        assertEquals(
            setOf(Csv.Column.AMOUNT, Csv.Column.PERIOD, Csv.Column.PAYMENT_MONTH, Csv.Column.VAT_RATE, Csv.Column.INCLUDED),
            byLine.getValue(4).map { it.column }.toSet(),
        )
        assertEquals(Csv.Problem.Kind.OUT_OF_RANGE, byLine.getValue(5).single().kind)
        assertEquals(Csv.Problem.Kind.UNKNOWN_VALUE, byLine.getValue(6).single().kind)
        assertEquals(Csv.Problem.Kind.NEGATIVE, byLine.getValue(7).single().kind)
        assertEquals(Csv.Problem.Kind.TOO_MANY_DECIMALS, byLine.getValue(8).single().kind)
    }

    @Test
    fun `line numbers count line breaks inside quoted fields`() {
        val text = "Name,Type,Amount,Notes\nA,fixed,1,\"two\nlines\"\nB,fixed,x,\n"
        assertEquals(4, Csv.import(text, Language.EN).problems.single().line)
    }

    @Test
    fun `semicolon files use decimal commas whatever the app language`() {
        val result = Csv.import("Nimi;Tyyppi;Summa\nVuokra;kiinteä;1,500\n", Language.EN)
        assertEquals(0, BigDecimal("1.5").compareTo(result.rows.single().expense.amount))
    }

    @Test
    fun `requires the name and type columns`() {
        val result = Csv.import("Amount;Period\n10;monthly\n", Language.FI)
        assertEquals(setOf(Csv.Column.NAME, Csv.Column.TYPE), result.problems.map { it.column }.toSet())
        assertEquals(Csv.Problem.Kind.NO_HEADER, Csv.import("", Language.FI).problems.single().kind)
    }

    @Test
    fun `limits the number of rows`() {
        val text = "Name,Type,Amount\n" + (1..Csv.MAX_ROWS + 1).joinToString("\n") { "E$it,fixed,1" }
        assertEquals(Csv.Problem.Kind.TOO_MANY_ROWS, Csv.import(text, Language.EN).problems.single().kind)
    }

    @Test
    fun `quotes fields with delimiters, quotes and line breaks`() {
        assertEquals("plain", Csv.field("plain", ';'))
        assertEquals("\"a;b\"", Csv.field("a;b", ';'))
        assertEquals("a,b", Csv.field("a,b", ';'))
        assertEquals("\"say \"\"hi\"\"\"", Csv.field("say \"hi\"", ','))
        assertEquals("'-5", Csv.field("-5", ','))
    }
}
