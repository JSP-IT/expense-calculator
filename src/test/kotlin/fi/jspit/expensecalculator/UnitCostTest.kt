package fi.jspit.expensecalculator

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.CostUnitKind
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCost
import fi.jspit.expensecalculator.domain.UnitCostResult
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.io.UnitCostFile
import fi.jspit.expensecalculator.ui.App
import fi.jspit.expensecalculator.ui.AppState
import fi.jspit.expensecalculator.ui.FileDialogs
import fi.jspit.expensecalculator.ui.Screen
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.sql.DriverManager
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UnitCostTest {
    private val db = Database.inMemory()
    private val repo = Repository(db)

    private fun d(value: String) = BigDecimal(value)

    private fun assertDecimal(expected: String, actual: BigDecimal?) =
        assertEquals(0, d(expected).compareTo(actual), "expected $expected, was $actual")

    private val salary = Expense(name = "Fitter's salary", amount = d("3200"))
    private val contributions = Expense(name = "Employer contributions", amount = d("640"))
    private val van = Expense(name = "Van leasing", amount = d("890"), vatRate = d("25.5"), includesVat = true)
    private val insurance = Expense(name = "Business insurance", amount = d("1450"), period = Period.ANNUAL)
    private val rent = Expense(name = "Workshop rent", amount = d("2150"), vatRate = d("25.5"), includesVat = true)
    private val packaging = Expense(name = "Packaging supplies", amount = d("189"), vatRate = d("25.5"))
    private val fees = Expense(name = "Card payment fees", type = CostType.VARIABLE, percentOfRevenue = d("1.2"))

    /** The invented workshop of the shared example file. */
    private fun workshop(vatRegistered: Boolean = true): Long {
        val id = repo.saveScenario(Scenario(name = "Workshop: current", expectedMonthlyRevenue = d("24000"), vatRegistered = vatRegistered))
        repo.addExpenses(id, listOf(salary, contributions, van, insurance, rent, packaging, fees))
        val ids = repo.expenses(id).associate { it.name to it.id }
        fun cost(uid: String, name: String, units: String, kind: CostUnitKind, unit: String, vararg expenses: Expense) = repo.saveUnitCost(
            UnitCost(uid = uid, scenarioId = id, name = name, kind = kind, unit = unit, unitsPerMonth = d(units), expenseIds = expenses.map { ids.getValue(it.name) }.toSet()),
        )
        cost("6b0f6f0e-3c1d-4a53-9a55-0d6f3c0a7b11", "Installation hour", "140", CostUnitKind.HOUR, "h", salary, contributions, van, insurance)
        cost("c2a4a1de-7f0b-4b0e-8f43-5b7c1f6f2e22", "Workshop hour", "160.0", CostUnitKind.HOUR, "h", rent)
        cost("0e9d3b7a-52c6-4d1f-b7a8-91c4e2d5a333", "Packing a 40\" parcel – small", "420", CostUnitKind.UNIT, "pcs", packaging, fees)
        return id
    }

    private fun results(scenarioId: Long): List<UnitCostResult> =
        repo.unitCosts(scenarioId).map { Calculator.unitCost(repo.scenario(scenarioId)!!, repo.expenses(scenarioId), it) }

    @Test
    fun `divides the monthly cost of the chosen expenses by the units of a month`() {
        val (installation, workshop, packing) = results(workshop())
        // 3200 + 640 + 890 / 1.255 + 1450 / 12 = 4669.9967 per month; / 140 h = 33.35712
        assertDecimal("33.3571", installation.rounded)
        assertNull(installation.vatRate, "salaries have 0 % and the van 25.5 %")
        assertFalse(installation.vatIncluded)
        // 2150 / 1.255 = 1713.1474; / 160 h = 10.70717
        assertDecimal("10.7072", workshop.rounded)
        assertDecimal("25.5", workshop.vatRate)
        // 189 + 1.2 % of 24 000 = 477; / 420 = 1.135714
        assertDecimal("1.1357", packing.rounded)
        assertTrue(packing.dependsOnRevenue)
        assertNull(packing.vatRate)
    }

    @Test
    fun `a business that is not VAT registered has the VAT in its costs`() {
        val (_, workshop, _) = results(workshop(vatRegistered = false))
        assertTrue(workshop.vatIncluded)
        assertDecimal("13.4375", workshop.rounded) // 2150 / 160
        assertDecimal("25.5", workshop.vatRate)
    }

    @Test
    fun `excluded and deleted expenses are not counted`() {
        val id = workshop()
        repo.setIncluded(repo.expenses(id).first { it.name == "Van leasing" }.id, false)
        repo.deleteExpense(repo.expenses(id).first { it.name == "Business insurance" }.id)
        val installation = results(id).first()
        assertEquals(listOf("Fitter's salary", "Employer contributions"), installation.expenses.map { it.name })
        assertEquals(1, installation.excluded)
        assertDecimal("27.4286", installation.rounded) // 3840 / 140
        repo.setIncluded(repo.expenses(id).first { it.name == "Workshop rent" }.id, false)
        assertFalse(results(id)[1].exportable, "a cost of zero is not exported")
    }

    @Test
    fun `the exported file is the example file shared with Quotation Calculator`() {
        val id = workshop()
        val expected = javaClass.getResource("/unit-costs-v1.json")!!.readBytes()
        val text = UnitCostFile.write(repo.scenario(id)!!, results(id), "0.2.0", Instant.parse("2026-12-30T09:15:00.987Z"))
        assertEquals(expected.toString(Charsets.UTF_8), text)
        // Quotation Calculator tests its import against a file with the same checksum. Change both, or neither.
        assertEquals(
            "14a8607e14df7a43ef76e5b1943f4b3b2e52bfad202c14c97e2f00f4f68f6cfe",
            MessageDigest.getInstance("SHA-256").digest(expected).joinToString("") { "%02x".format(it) },
        )
    }

    @Test
    fun `texts cannot break the file`() {
        val id = repo.saveScenario(Scenario(name = "A \\ \"B\"\nC"))
        repo.saveExpense(Expense(scenarioId = id, name = "Rent\tand\u0007 more", amount = BigDecimal.TEN))
        repo.saveUnitCost(UnitCost(scenarioId = id, name = "</script>|x", unitsPerMonth = BigDecimal.ONE, expenseIds = setOf(repo.expenses(id).single().id)))
        val text = UnitCostFile.write(repo.scenario(id)!!, results(id), "1", Instant.EPOCH)
        assertTrue("\"scenario\": \"A \\\\ \\\"B\\\" C\"" in text, text)
        assertTrue("\"Rent and  more\"" in text, text)
        assertTrue("\"name\": \"</script>|x\"" in text, text)
        assertTrue("\"unitCost\": \"10\"" in text, text)
        assertFailsWith<IllegalArgumentException> { UnitCostFile.write(repo.scenario(id)!!, emptyList(), "1", Instant.EPOCH) }
    }

    @Test
    fun `the identifier stays when a cost is edited, and a copied scenario gets its own`() {
        val id = workshop()
        val first = repo.unitCosts(id).first()
        repo.saveUnitCost(first.copy(name = "Fitter's hour", unitsPerMonth = d("120"), expenseIds = first.expenseIds.take(1).toSet()))
        val edited = repo.unitCosts(id).first()
        assertEquals(first.uid, edited.uid)
        assertEquals("Fitter's hour", edited.name)
        assertEquals(1, edited.expenseIds.size)

        val copy = repo.duplicateScenario(id, "Copy")
        val copied = repo.unitCosts(copy)
        assertEquals(3, copied.size)
        assertNotEquals(first.uid, copied.first().uid)
        assertEquals(results(id).map { it.rounded }, results(copy).map { it.rounded })
        assertTrue(copied.flatMap { it.expenseIds }.all { e -> repo.expenses(copy).any { it.id == e } })
        repo.deleteScenario(copy)
        assertEquals(3, repo.unitCosts(id).size)
    }

    @Test
    fun `refuses invalid costs and expenses of another scenario`() {
        val id = workshop()
        val other = repo.saveScenario(Scenario(name = "Other"))
        val foreign = repo.saveUnitCost(UnitCost(scenarioId = other, name = "Hour", unitsPerMonth = BigDecimal.ONE, expenseIds = repo.expenses(id).map { it.id }.toSet()))
        assertEquals(emptySet(), repo.unitCosts(other).single { it.id == foreign }.expenseIds)
        for (bad in listOf(
            UnitCost(scenarioId = id, name = " ", unitsPerMonth = BigDecimal.ONE),
            UnitCost(scenarioId = id, name = "A", unitsPerMonth = BigDecimal.ZERO),
            UnitCost(scenarioId = id, name = "A", kind = CostUnitKind.UNIT, unit = " ", unitsPerMonth = BigDecimal.ONE),
            UnitCost(scenarioId = id, name = "A", unitsPerMonth = d("10000001")),
        )) assertFailsWith<IllegalArgumentException> { repo.saveUnitCost(bad) }
        assertEquals(3, repo.unitCosts(id).size)
    }

    @Test
    fun `a database of version 0_1_1 is migrated with its data`() {
        val dir = Files.createTempDirectory("ec-migration")
        val file = dir.resolve("expense-calculator.db")
        DriverManager.getConnection("jdbc:sqlite:$file").use { c ->
            c.createStatement().use { s ->
                s.execute("CREATE TABLE schema_migrations (version TEXT PRIMARY KEY, applied_at TEXT NOT NULL)")
                s.execute("INSERT INTO schema_migrations VALUES ('001_initial.sql', '2026-12-05')")
                javaClass.getResource("/db/001_initial.sql")!!.readText().lineSequence().map { it.substringBefore("--") }.joinToString("\n")
                    .split(';').filter { it.isNotBlank() }.forEach { s.execute(it) }
                s.execute("INSERT INTO scenarios (id, name, created_at, updated_at) VALUES (4, 'Old plan', '2026-12-05', '2026-12-05')")
                s.execute("INSERT INTO expenses (scenario_id, name, type, amount, period) VALUES (4, 'Rent', 'FIXED', '1000.50', 'MONTHLY')")
            }
        }
        Database.open(file).use { migrated ->
            val old = Repository(migrated)
            assertEquals("Old plan", old.scenarios().single().name)
            assertDecimal("1000.50", old.expenses(4).single().amount)
            assertTrue(old.unitCosts(4).isEmpty())
            old.saveUnitCost(UnitCost(scenarioId = 4, name = "Hour", unitsPerMonth = BigDecimal.TEN, expenseIds = setOf(old.expenses(4).single().id)))
            assertEquals(1, old.unitCosts(4).single().expenseIds.size)
        }
        dir.toFile().deleteRecursively()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `a cost is added on the screen and the ticked costs are saved to a file`() = runComposeUiTest {
        repo.saveSettings(AppSettings(Language.EN))
        val state = AppState(repo, null, "0.1.1")
        val id = state.saveScenario(Scenario(name = "Workshop", expectedMonthlyRevenue = d("5000")))
        state.saveExpense(Expense(scenarioId = id, name = "Rent", amount = d("800")))
        repo.saveUnitCost(UnitCost(scenarioId = id, name = "Empty", unitsPerMonth = BigDecimal.ONE))
        state.reload()
        val target = Files.createTempDirectory("ec-export").resolve("costs")
        val files = object : FileDialogs {
            override fun save(title: String, suggestedName: String): Path? = target
            override fun open(title: String): Path? = null
        }
        state.screen = Screen.UNIT_COSTS
        setContent { App(state, files) }
        onNodeWithText("Export for a quotation").assertIsNotEnabled()

        onNodeWithText("Add unit cost").performClick()
        onNodeWithText("Save").performClick()
        onNodeWithText("Choose at least one expense").performScrollTo().assertIsDisplayed()
        onNode(hasSetTextAction() and hasText("Name")).performTextInput("Working hour")
        onNode(hasSetTextAction() and hasText("Hours per month")).performTextInput("150")
        onNodeWithText("Rent").performScrollTo().performClick()
        onNodeWithText("€5.3333 / h").assertIsDisplayed()
        onNodeWithText("Save").performClick()
        waitForIdle()
        onNodeWithText("€800.00 per month ÷ 150 h").assertIsDisplayed()

        onNodeWithText("Export for a quotation").performClick()
        waitForIdle()
        val text = Files.readString(target.resolveSibling("costs.json"))
        assertTrue("\"name\": \"Working hour\"" in text)
        assertFalse("Empty" in text, "a cost of zero is not in the file")
        onNodeWithContentDescription("Export: Working hour").performClick()
        onNodeWithText("Export for a quotation").assertIsNotEnabled()
        target.parent.toFile().deleteRecursively()
    }
}
