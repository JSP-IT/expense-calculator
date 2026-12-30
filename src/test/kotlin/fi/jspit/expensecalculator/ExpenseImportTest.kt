package fi.jspit.expensecalculator

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.io.Csv
import fi.jspit.expensecalculator.io.ExistingRows
import fi.jspit.expensecalculator.io.ExpenseImport
import fi.jspit.expensecalculator.ui.App
import fi.jspit.expensecalculator.ui.AppState
import fi.jspit.expensecalculator.ui.FileDialogs
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The preview of a CSV import, and the files that Cashflow Planner has as its samples. */
@OptIn(ExperimentalTestApi::class)
class ExpenseImportTest {
    /** The same files as in `samples/` of Cashflow Planner, whose tests read the first two and write the third. */
    private fun sample(name: String) = javaClass.getResource("/cashflow-planner/$name")!!.readBytes().toString(Charsets.UTF_8)

    private fun read(text: String) = Csv.import(text, Language.EN).also { assertTrue(it.ok, it.problems.toString()) }

    private fun plan(text: String, expenses: List<Expense>, categories: List<Category> = emptyList()) =
        ExpenseImport.plan(read(text), expenses, categories)

    @Test
    fun `writes exactly the files that Cashflow Planner tests its import with`() {
        for ((language, name) in listOf(Language.EN to "expense-calculator-en.csv", Language.FI to "expense-calculator-fi.csv")) {
            val rows = read(sample(name)).rows
            assertEquals(8, rows.size)
            val categories = rows.mapNotNull { it.categoryName }.distinct().mapIndexed { i, n -> Category(i + 1L, n, 0) }
            val expenses = rows.map { r -> r.expense.copy(categoryId = categories.first { it.name == r.categoryName }.id) }
            assertEquals(sample(name).replace("\r\n", "\n"), Csv.export(expenses, categories, language).replace("\r\n", "\n"))
        }
    }

    @Test
    fun `reads the file that Cashflow Planner writes`() {
        val rows = read(sample("to-expense-calculator-en.csv")).rows.map { it.expense }
        assertEquals(10, rows.size)
        // The amounts are as paid: VAT 0 %, included.
        assertTrue(rows.all { it.type == CostType.FIXED && it.vatRate.signum() == 0 && it.includesVat && it.included })
        val loan = rows.single { it.name == "Bank loan repayment" }
        assertEquals(Triple(0, Period.QUARTERLY, 1), Triple(loan.amount.compareTo(BigDecimal(2400)), loan.period, loan.paymentMonth))
        assertEquals(Period.ANNUAL, rows.single { it.name == "Business insurance" }.period)
    }

    @Test
    fun `an import of the same file finds every expense`() {
        val text = sample("expense-calculator-en.csv")
        val first = read(text)
        val categories = first.rows.map { it.categoryName!! }.distinct().mapIndexed { i, n -> Category(i + 1L, n, 0) }
        val expenses = first.rows.mapIndexed { i, r -> r.expense.copy(id = i + 1L, categoryId = categories.first { it.name == r.categoryName }.id) }
        val again = ExpenseImport.plan(first, expenses, categories)
        assertEquals(Triple(0, 8, 0), Triple(again.new.size, again.existing.size, again.changed.size))
        assertTrue(again.toSave(ExistingRows.KEEP).isEmpty())
        assertTrue(again.toSave(ExistingRows.UPDATE).isEmpty())
        assertEquals(8, again.toSave(ExistingRows.ADD).size)
    }

    @Test
    fun `tells what differs and keeps what the file does not have`() {
        val rent = Expense(
            id = 7, scenarioId = 3, categoryId = 1, name = "Rent", amount = BigDecimal("2150"), period = Period.QUARTERLY, paymentMonth = 5,
            vatRate = BigDecimal("25.5"), includesVat = true, included = false, notes = "Until 2030", position = 4,
        )
        // Without the other columns, only the amount is known to differ.
        val short = plan("Name,Type,Amount\n RENT ,fixed,2200\n", listOf(rent)).rows.single()
        assertEquals(listOf(Csv.Column.NAME, Csv.Column.AMOUNT), short.changes)
        assertEquals(rent.copy(name = "RENT", amount = BigDecimal("2200")), short.merged)

        // Quarterly payments in February and May are the same; empty notes and category keep the expense's own.
        val same = "Name,Category,Type,Amount,Period,Payment month,VAT %,Amount includes VAT,Included,Notes\nRent,,fixed,2150.00,quarterly,2,25.50,yes,no,\n"
        assertTrue(plan(same, listOf(rent)).rows.single().changes.isEmpty())

        val other = "Name,Category,Type,Amount,Period,Payment month,VAT %,Amount includes VAT,Included,Notes\nRent,Premises,fixed,2150,monthly,1,0,no,yes,New\n"
        assertEquals(
            listOf(Csv.Column.CATEGORY, Csv.Column.PERIOD, Csv.Column.PAYMENT_MONTH, Csv.Column.VAT_RATE, Csv.Column.INCLUDES_VAT, Csv.Column.INCLUDED, Csv.Column.NOTES),
            plan(other, listOf(rent), listOf(Category(1, "Office", 0))).rows.single().changes,
        )
    }

    @Test
    fun `names that are there several times are matched one to one`() {
        val old = listOf(Expense(id = 1, name = "Insurance", amount = BigDecimal(100)), Expense(id = 2, name = "Insurance", amount = BigDecimal(200)))
        val rows = plan("Name,Type,Amount\nInsurance,fixed,100\nInsurance,fixed,250\nInsurance,fixed,300\n", old).rows
        assertEquals(listOf(1L, 2L, null), rows.map { it.existing?.id })
        assertEquals(listOf(0, 1, 0), rows.map { it.changes.size })
    }

    @Test
    fun `an update keeps the other expenses and a failed import changes nothing`() {
        Database.inMemory().use { db ->
            val repo = Repository(db)
            val id = repo.saveScenario(Scenario(name = "Workshop"))
            val category = repo.saveCategory("Premises", 0)
            repo.addExpenses(id, listOf(Expense(name = "Rent", categoryId = category, amount = BigDecimal(2150)), Expense(name = "Phone", amount = BigDecimal(30))))
            val import = plan("Name,Category,Type,Amount\nRent,,fixed,2300\nCleaning,Services,fixed,240\n", repo.expenses(id), repo.categories())
            repo.importExpenses(id, import.toSave(ExistingRows.UPDATE))
            val saved = repo.expenses(id)
            assertEquals(listOf("Rent" to 2300, "Phone" to 30, "Cleaning" to 240), saved.map { it.name to it.amount.toInt() })
            assertEquals(category, saved[0].categoryId)

            val broken = listOf(saved[0].copy(amount = BigDecimal.ONE) to "New category", Expense(name = "") to null)
            assertTrue(runCatching { repo.importExpenses(id, broken) }.isFailure)
            assertEquals(saved, repo.expenses(id))
            assertFalse(repo.categories().any { it.name == "New category" })
        }
    }

    @Test
    fun `a quote that is never closed is a problem, not a lost row`() {
        val result = Csv.import("Name,Type,Amount\nPhone,fixed,30\n\"Rent,fixed,1200\nCar,fixed,300\n", Language.EN)
        assertEquals(Csv.Problem(3, null, Csv.Problem.Kind.OPEN_QUOTE), result.problems.single())
        assertTrue(result.rows.isEmpty())
    }

    private class OneFile(val path: Path) : FileDialogs {
        override fun save(title: String, suggestedName: String): Path? = null
        override fun open(title: String): Path = path
    }

    private fun withFile(text: String, block: (AppState, FileDialogs) -> Unit) {
        val file = Files.createTempFile("expenses", ".csv")
        try {
            Files.writeString(file, text)
            val repo = Repository(Database.inMemory())
            repo.saveSettings(AppSettings(Language.EN))
            val state = AppState(repo, null, "0.1.0")
            state.saveScenario(Scenario(name = "Workshop", expectedMonthlyRevenue = BigDecimal("5000")))
            block(state, OneFile(file))
        } finally {
            Files.delete(file)
        }
    }

    @Test
    fun `the import shows a preview and does not add the same file twice`() = withFile("Name,Type,Amount\nRent,fixed,1200\nPhone,fixed,30\n") { state, files ->
        runComposeUiTest {
            setContent { App(state, files) }
            onNodeWithText("Expenses").performClick()
            onNodeWithText("Import CSV").performClick()
            onNodeWithText("New: 2 · already here: 0 · here with other values: 0").assertIsDisplayed()
            assertTrue(state.expenses.isEmpty())
            onNodeWithText("Import (2)").performClick()
            waitForIdle()
            assertEquals(listOf("Rent", "Phone"), state.expenses.map { it.name })

            onNodeWithText("Import CSV").performClick()
            onNodeWithText("New: 0 · already here: 2 · here with other values: 0").assertIsDisplayed()
            onNodeWithText("Import (0)").assertIsNotEnabled()
            onNodeWithText("Add them once more").performClick()
            onNodeWithText("Import (2)").assertIsEnabled()
            onNodeWithText("Cancel").performClick()
            waitForIdle()
            assertEquals(2, state.expenses.size)
            assertTrue(onAllNodesWithText("Import (2)").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun `a payment month out of range is explained as a month`() = withFile("Name,Type,Amount,Payment month\nRent,fixed,1200,13\n") { state, files ->
        runComposeUiTest {
            setContent { App(state, files) }
            onNodeWithText("Expenses").performClick()
            onNodeWithText("Import CSV").performClick()
            onNodeWithText("Must be a month from 1 to 12", substring = true).assertIsDisplayed()
        }
    }
}
