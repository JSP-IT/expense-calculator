package fi.jspit.expensecalculator.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.data.SampleData
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.ScenarioResult
import fi.jspit.expensecalculator.domain.UnitCost
import fi.jspit.expensecalculator.domain.UnitCostResult
import fi.jspit.expensecalculator.i18n.Formats
import fi.jspit.expensecalculator.i18n.Strings
import fi.jspit.expensecalculator.i18n.stringsFor
import java.nio.file.Path

enum class Screen { OVERVIEW, EXPENSES, UNIT_COSTS, SCENARIOS, COMPARE, CATEGORIES, SETTINGS }

/**
 * The state of the whole app. Every change goes through the repository first and then reloads what is shown, so
 * the screen always reflects the database.
 */
class AppState(val repo: Repository, val dataFile: Path?, val version: String) {
    var settings by mutableStateOf(repo.settings())
        private set
    var screen by mutableStateOf(Screen.OVERVIEW)
    var scenarios by mutableStateOf(emptyList<Scenario>())
        private set
    var categories by mutableStateOf(emptyList<Category>())
        private set
    var categoryUsage by mutableStateOf(emptyMap<Long, Int>())
        private set
    var selectedId by mutableStateOf<Long?>(null)
        private set
    var expenses by mutableStateOf(emptyList<Expense>())
        private set
    var result by mutableStateOf<ScenarioResult?>(null)
        private set
    var unitCosts by mutableStateOf(emptyList<UnitCostResult>())
        private set
    var message by mutableStateOf<String?>(null)
    var compareIds by mutableStateOf(emptyList<Long>())

    val strings: Strings get() = stringsFor(settings.language)
    val formats: Formats get() = Formats(settings.language)
    val selected: Scenario? get() = scenarios.firstOrNull { it.id == selectedId }

    init {
        reload()
        selectedId = scenarios.firstOrNull()?.id
        reloadScenario()
        compareIds = scenarios.take(3).map { it.id }
    }

    fun reload() {
        scenarios = repo.scenarios()
        categories = repo.categories()
        categoryUsage = repo.categoryUsage()
        if (selectedId != null && scenarios.none { it.id == selectedId }) selectedId = scenarios.firstOrNull()?.id
        compareIds = compareIds.filter { id -> scenarios.any { it.id == id } }
        reloadScenario()
    }

    private fun reloadScenario() {
        val s = selected
        expenses = if (s != null) repo.expenses(s.id) else emptyList()
        result = s?.let { Calculator.calculate(it, expenses) }
        unitCosts = if (s != null) repo.unitCosts(s.id).map { Calculator.unitCost(s, expenses, it) } else emptyList()
    }

    fun select(id: Long) {
        selectedId = id
        reloadScenario()
    }

    fun results(ids: List<Long>): List<ScenarioResult> =
        ids.mapNotNull { id -> scenarios.firstOrNull { it.id == id } }.map { Calculator.calculate(it, repo.expenses(it.id)) }

    /** Runs a change and shows [done] (or the error) as a message. */
    fun change(done: String? = null, block: () -> Unit) {
        try {
            block()
            reload()
            if (done != null) message = done
        } catch (e: Exception) {
            reload()
            message = strings.failed(e.message ?: e.javaClass.simpleName)
        }
    }

    fun saveSettings(new: AppSettings) {
        repo.saveSettings(new)
        settings = repo.settings()
    }

    fun saveScenario(s: Scenario): Long {
        val id = repo.saveScenario(s)
        reload()
        select(id)
        message = strings.saved
        return id
    }

    fun duplicateScenario(s: Scenario) = change(strings.saved) {
        val id = repo.duplicateScenario(s.id, strings.copyOf(s.name).take(120))
        selectedId = id
    }

    fun deleteScenario(s: Scenario) = change(strings.deleted) { repo.deleteScenario(s.id) }

    fun saveExpense(e: Expense) = change(strings.saved) { repo.saveExpense(e) }

    fun deleteExpense(e: Expense) = change(strings.deleted) { repo.deleteExpense(e.id) }

    fun setIncluded(e: Expense, included: Boolean) = change { repo.setIncluded(e.id, included) }

    fun saveUnitCost(u: UnitCost) = change(strings.saved) { repo.saveUnitCost(u) }

    fun deleteUnitCost(u: UnitCost) = change(strings.deleted) { repo.deleteUnitCost(u.id) }

    fun loadSampleData() = change(strings.sampleLoaded) {
        val first = SampleData.load(repo, settings.language)
        selectedId = first
        compareIds = repo.scenarios().filter { it.id >= first }.take(3).map { it.id }
    }
}
