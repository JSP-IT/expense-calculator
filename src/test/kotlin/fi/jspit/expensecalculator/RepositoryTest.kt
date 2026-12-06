package fi.jspit.expensecalculator

import fi.jspit.expensecalculator.data.AppPaths
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.DuplicateNameException
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.data.SampleData
import fi.jspit.expensecalculator.data.ThemeMode
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.round
import fi.jspit.expensecalculator.i18n.Language
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryTest {
    private val db = Database.inMemory()
    private val repo = Repository(db)

    private fun scenario(name: String = "Plan") =
        repo.saveScenario(Scenario(name = name, expectedMonthlyRevenue = BigDecimal("8000.50"), averageSalePrice = BigDecimal("12.40")))

    @Test
    fun `stores amounts as exact decimals`() {
        val id = scenario()
        repo.saveExpense(Expense(scenarioId = id, name = "Rent", amount = BigDecimal("1234.56"), vatRate = BigDecimal("25.5")))
        repo.saveExpense(Expense(scenarioId = id, name = "Fees", type = CostType.VARIABLE, percentOfRevenue = BigDecimal("1.2345")))
        val (rent, fees) = repo.expenses(id)
        assertEquals(BigDecimal("1234.56"), rent.amount)
        assertEquals(BigDecimal("25.5"), rent.vatRate)
        assertEquals(BigDecimal("1.2345"), fees.percentOfRevenue)
        val s = repo.scenario(id)!!
        assertEquals(BigDecimal("8000.50"), s.expectedMonthlyRevenue)
        assertEquals(BigDecimal("12.40"), s.averageSalePrice)
    }

    @Test
    fun `keeps the order in which expenses were added and updates in place`() {
        val id = scenario()
        val a = repo.saveExpense(Expense(scenarioId = id, name = "A", amount = BigDecimal.ONE))
        repo.saveExpense(Expense(scenarioId = id, name = "B", amount = BigDecimal.ONE))
        repo.saveExpense(repo.expenses(id).first { it.id == a }.copy(name = "A2", period = Period.QUARTERLY, paymentMonth = 2))
        assertEquals(listOf("A2", "B"), repo.expenses(id).map { it.name })
        assertEquals(Period.QUARTERLY, repo.expenses(id).first().period)
        repo.setIncluded(a, false)
        assertEquals(false, repo.expenses(id).first().included)
        repo.deleteExpense(a)
        assertEquals(listOf("B"), repo.expenses(id).map { it.name })
    }

    @Test
    fun `rejects invalid expenses even if the editor is bypassed`() {
        val id = scenario()
        assertFailsWith<IllegalArgumentException> { repo.saveExpense(Expense(scenarioId = id, name = " ")) }
        assertFailsWith<IllegalArgumentException> { repo.saveExpense(Expense(scenarioId = id, name = "X", amount = BigDecimal("-1"))) }
        assertFailsWith<IllegalArgumentException> { repo.saveExpense(Expense(scenarioId = id, name = "X", vatRate = BigDecimal("101"))) }
        assertFailsWith<IllegalArgumentException> { repo.saveExpense(Expense(scenarioId = id, name = "X", paymentMonth = 13)) }
    }

    @Test
    fun `adding several expenses is all or nothing`() {
        val id = scenario()
        assertFailsWith<IllegalArgumentException> {
            repo.addExpenses(id, listOf(Expense(name = "Good", amount = BigDecimal.ONE), Expense(name = "", amount = BigDecimal.ONE)))
        }
        assertTrue(repo.expenses(id).isEmpty())
    }

    @Test
    fun `duplicating a scenario copies its expenses and keeps them independent`() {
        val id = scenario()
        repo.saveExpense(Expense(scenarioId = id, name = "Rent", amount = BigDecimal("1000")))
        val copy = repo.duplicateScenario(id, "Plan B")
        assertEquals("Plan B", repo.scenario(copy)!!.name)
        assertEquals(BigDecimal("8000.50"), repo.scenario(copy)!!.expectedMonthlyRevenue)
        val copied = repo.expenses(copy).single()
        repo.saveExpense(copied.copy(amount = BigDecimal("1500")))
        assertEquals(BigDecimal("1000"), repo.expenses(id).single().amount)
    }

    @Test
    fun `deleting a scenario deletes its expenses`() {
        val id = scenario()
        repo.saveExpense(Expense(scenarioId = id, name = "Rent", amount = BigDecimal("1000")))
        repo.deleteScenario(id)
        assertNull(repo.scenario(id))
        assertTrue(repo.expenses(id).isEmpty())
    }

    @Test
    fun `category names are unique and deleting one uncategorizes its expenses`() {
        val premises = repo.saveCategory("Premises", 0)
        assertFailsWith<DuplicateNameException> { repo.saveCategory("premises", 1) }
        assertEquals(premises, repo.categoryByName("PREMISES"))
        val id = scenario()
        repo.saveExpense(Expense(scenarioId = id, name = "Rent", amount = BigDecimal.TEN, categoryId = premises))
        assertEquals(mapOf(premises to 1), repo.categoryUsage())
        repo.deleteCategory(premises)
        assertNull(repo.expenses(id).single().categoryId)
    }

    @Test
    fun `saves settings`() {
        assertEquals(AppSettings.DEFAULT_VAT_RATES, repo.settings().vatRates)
        repo.saveSettings(AppSettings(Language.FI, ThemeMode.DARK, "Kahvila Lehmus Oy", listOf(BigDecimal("24"), BigDecimal("0"))))
        val s = repo.settings()
        assertEquals(Language.FI, s.language)
        assertEquals(ThemeMode.DARK, s.theme)
        assertEquals("Kahvila Lehmus Oy", s.companyName)
        assertEquals(listOf(BigDecimal("24"), BigDecimal("0")), s.vatRates)
    }

    @Test
    fun `migrations run once and the file survives reopening`() {
        val dir = Files.createTempDirectory("expense-calculator-test")
        val file = dir.resolve("data").resolve("test.db")
        Database.open(file).use { Repository(it).saveScenario(Scenario(name = "Kept")) }
        Database.open(file).use { reopened ->
            assertEquals(listOf("Kept"), Repository(reopened).scenarios().map { it.name })
            val migrations = reopened.connection.createStatement().use { s ->
                s.executeQuery("SELECT COUNT(*) FROM schema_migrations").use { it.next(); it.getInt(1) }
            }
            assertEquals(Database.MIGRATIONS.size, migrations)
        }
        dir.toFile().deleteRecursively()
    }

    @Test
    fun `sample data loads in both languages with sensible results`() {
        for (lang in Language.entries) {
            val r = Repository(Database.inMemory())
            val first = SampleData.load(r, lang)
            assertEquals(3, r.scenarios().size)
            assertEquals(6, r.categories().size)
            val result = Calculator.calculate(r.scenario(first)!!, r.expenses(first))
            assertNotNull(result.breakEvenMonthly)
            assertTrue(result.profitMonthly.signum() > 0, "the current café makes a profit")
            assertTrue(result.byCategory.size >= 5)
            assertEquals(BigDecimal("0.347"), result.variableRatio.stripTrailingZeros())
        }
        // Loading twice reuses the categories.
        val r = Repository(Database.inMemory())
        SampleData.load(r, Language.EN)
        SampleData.load(r, Language.EN)
        assertEquals(6, r.categories().size)
        assertEquals(6, r.scenarios().size)
    }

    @Test
    fun `the café needs this revenue to break even`() {
        val r = Repository(Database.inMemory())
        val first = SampleData.load(r, Language.EN)
        val result = Calculator.calculate(r.scenario(first)!!, r.expenses(first))
        // Fixed costs: 2400 + 380 + 320 + 3200 + 640 + 1900 + 390 + 420 + 89 + 65 + 450/3 + 1450/12 + 900/12 + 35
        assertEquals(BigDecimal("10184.83"), result.fixedMonthly.round())
        // 10184.83 / (1 - 0.347) = 15597.0...
        assertEquals(BigDecimal("15597.0"), result.breakEvenMonthly!!.setScale(1, java.math.RoundingMode.HALF_UP))
    }

    @Test
    fun `data folder follows the operating system and can be overridden`() {
        val props = { os: String -> { key: String -> mapOf("os.name" to os, "user.home" to "/home/a")[key] } }
        assertEquals(Path.of("C:/Users/a/AppData/Roaming/JSP-IT/ExpenseCalculator"),
            AppPaths.dataDir(mapOf("APPDATA" to "C:/Users/a/AppData/Roaming"), props("Windows 11")))
        assertEquals(Path.of("/home/a/Library/Application Support/ExpenseCalculator"), AppPaths.dataDir(emptyMap(), props("Mac OS X")))
        assertEquals(Path.of("/home/a/.local/share/expense-calculator"), AppPaths.dataDir(emptyMap(), props("Linux")))
        assertEquals(Path.of("/data/x/expense-calculator"), AppPaths.dataDir(mapOf("XDG_DATA_HOME" to "/data/x"), props("Linux")))
        assertEquals(Path.of("/secure"), AppPaths.dataDir(mapOf("EXPENSE_CALCULATOR_DATA_DIR" to "/secure"), props("Linux")))
    }
}
