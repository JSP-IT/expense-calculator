package fi.jspit.expensecalculator

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.ui.App
import fi.jspit.expensecalculator.ui.AppState
import fi.jspit.expensecalculator.ui.FileDialogs
import java.math.BigDecimal
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

object NoFiles : FileDialogs {
    override fun save(title: String, suggestedName: String): Path? = null
    override fun open(title: String): Path? = null
}

@OptIn(ExperimentalTestApi::class)
class UiTest {
    private fun newState(language: Language = Language.EN): AppState {
        val repo = Repository(Database.inMemory())
        repo.saveSettings(AppSettings(language))
        return AppState(repo, null, "0.1.0")
    }

    @Test
    fun `welcome page loads the example data and shows the key figures`() = runComposeUiTest {
        val state = newState()
        setContent { App(state, NoFiles) }
        onNodeWithText("Welcome to Expense Calculator").assertIsDisplayed()
        onNodeWithText("Load example data").performClick()
        waitForIdle()
        onAllNodesWithText("Café Linden: current")[0].assertIsDisplayed()
        onNodeWithText("Break-even revenue per month").assertIsDisplayed()
        onNodeWithText("€15,596.99").assertIsDisplayed()
        onNodeWithText("Costs by category").assertIsDisplayed()
    }

    @Test
    fun `the expense editor validates numbers and saves a valid expense`() = runComposeUiTest {
        val state = newState()
        state.saveScenario(fi.jspit.expensecalculator.domain.Scenario(name = "Studio", expectedMonthlyRevenue = BigDecimal("5000")))
        setContent { App(state, NoFiles) }
        onNodeWithText("Expenses").performClick()
        onNodeWithText("Add expense").performClick()
        onNodeWithText("Save").performClick()
        assertTrue(onAllNodesWithText("Required").fetchSemanticsNodes().size >= 2)

        onNode(hasSetTextAction() and hasText("Name")).performTextInput("Rent")
        onNode(hasSetTextAction() and hasText("Amount")).performTextInput("12,5x")
        onNodeWithText("Enter a number, for example 1250.50").assertIsDisplayed()
        state.repo.expenses(state.selectedId!!).let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun `saving through the editor stores the parsed amount`() = runComposeUiTest {
        val state = newState()
        state.saveScenario(fi.jspit.expensecalculator.domain.Scenario(name = "Studio", expectedMonthlyRevenue = BigDecimal("5000")))
        setContent { App(state, NoFiles) }
        onNodeWithText("Expenses").performClick()
        onNodeWithText("Add expense").performClick()
        onNode(hasSetTextAction() and hasText("Name")).performTextInput("Rent")
        onNode(hasSetTextAction() and hasText("Amount")).performTextInput("1,250.50")
        onNodeWithText("€1,250.50 per month in calculations").assertIsDisplayed()
        onNodeWithText("Save").performClick()
        waitForIdle()
        val saved = state.repo.expenses(state.selectedId!!).single()
        assertEquals("Rent", saved.name)
        assertEquals(0, BigDecimal("1250.50").compareTo(saved.amount))
        onNodeWithText("Rent").assertIsDisplayed()
    }

    @Test
    fun `the interface switches to Finnish`() = runComposeUiTest {
        val state = newState()
        setContent { App(state, NoFiles) }
        onNodeWithText("Settings").performClick()
        onNodeWithText("Suomi").performClick()
        waitForIdle()
        onNodeWithText("Yleiskuva").assertIsDisplayed()
        onNodeWithText("Kieli").assertIsDisplayed()
        assertEquals(Language.FI, state.repo.settings().language)
    }
}
