package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fi.jspit.expensecalculator.domain.Comparison
import fi.jspit.expensecalculator.domain.ComparedFigure
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Scenario
import java.math.BigDecimal

@Composable
fun ScenariosScreen(state: AppState, files: FileDialogs) {
    val t = state.strings
    val f = state.formats
    var editing by remember { mutableStateOf<Scenario?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Scenario?>(null) }

    PageTitle(t.scenariosTitle, t.scenariosIntro) {
        if (state.scenarios.isEmpty()) OutlinedButton(onClick = { state.loadSampleData() }) { Text(t.loadSampleData) }
        Button(onClick = { creating = true }) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(t.newScenario)
        }
    }

    val results = state.results(state.scenarios.map { it.id })
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        results.forEach { r ->
            val s = r.scenario
            val selected = s.id == state.selectedId
            Section(null, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            if (selected) {
                                Spacer(Modifier.width(10.dp))
                                Tag(t.selectedTag, MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (s.description.isNotBlank()) {
                            Text(s.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            Figure(t.expectedRevenue, f.money(s.expectedMonthlyRevenue) + " " + t.perMonth)
                            Figure(t.kpiMonthlyCosts, f.money(r.totalMonthly))
                            Figure(t.kpiBreakEven, r.breakEvenMonthly?.let(f::money) ?: t.notReachable)
                            Figure(t.kpiProfit, f.money(r.profitMonthly))
                            Figure(t.navExpenses, t.expenseCount(r.expenseCount))
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            state.select(s.id)
                            state.screen = Screen.OVERVIEW
                        }) { Text(t.open) }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editing = s }) { Text(t.edit) }
                            TextButton(onClick = { state.duplicateScenario(s) }) { Text(t.duplicate) }
                            TextButton(onClick = { exportScenarioPdf(state, files, s) }) { Text(t.exportPdf) }
                            TextButton(onClick = { deleting = s }) { Text(t.delete, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }

    if (creating) ScenarioDialog(state, null) { creating = false }
    editing?.let { s -> ScenarioDialog(state, s) { editing = null } }
    deleting?.let { s ->
        ConfirmDialog(t.confirmDeleteScenario(s.name), t.delete, t, onConfirm = { state.deleteScenario(s) }, onDismiss = { deleting = null })
    }
}

@Composable
private fun Figure(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.merge(NumberStyle))
    }
}

/** Creates ([original] null) or edits a scenario and its revenue assumptions. */
@Composable
fun ScenarioDialog(state: AppState, original: Scenario?, onDismiss: () -> Unit) {
    val t = state.strings
    val f = state.formats
    val lang = state.settings.language
    val base = original ?: Scenario(name = "")
    var name by remember { mutableStateOf(base.name) }
    var description by remember { mutableStateOf(base.description) }
    var revenue by remember { mutableStateOf(if (original == null) "" else f.input(base.expectedMonthlyRevenue)) }
    var salesVat by remember { mutableStateOf(base.salesVatRate) }
    var registered by remember { mutableStateOf(base.vatRegistered) }
    var profit by remember { mutableStateOf(if (original == null) "0" else f.input(base.targetMonthlyProfit)) }
    var price by remember { mutableStateOf(base.averageSalePrice?.let(f::input) ?: "") }
    var touched by remember { mutableStateOf(false) }

    val nameError = when {
        name.isBlank() -> t.errorRequired
        name.trim().length > Limits.MAX_NAME -> t.errorTooLong(Limits.MAX_NAME)
        else -> null
    }
    val descriptionError = if (description.length > Limits.MAX_DESCRIPTION) t.errorTooLong(Limits.MAX_DESCRIPTION) else null
    val (revenueValue, revenueError) = numberError(revenue, t, lang, Limits.MAX_MONEY_DECIMALS, Limits.MAX_AMOUNT)
    val (profitValue, profitError) = numberError(profit, t, lang, Limits.MAX_MONEY_DECIMALS, Limits.MAX_AMOUNT)
    val (priceValue, priceError) = numberError(price, t, lang, Limits.MAX_MONEY_DECIMALS, Limits.MAX_AMOUNT, required = false)
    val valid = listOf(nameError, descriptionError, revenueError, profitError, priceError).all { it == null }
    val show = { e: String? -> if (touched) e else null }
    val vatRates = (state.settings.vatRates + base.salesVatRate).distinctBy { it.stripTrailingZeros() }.sortedDescending()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original == null) t.newScenario else t.editScenario) },
        text = {
            Column(Modifier.width(520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    name, { name = it }, label = { Text(t.fieldScenarioName) }, singleLine = true,
                    isError = show(nameError) != null, supportingText = show(nameError)?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    description, { description = it }, label = { Text(t.fieldDescription + " (" + t.optional + ")") },
                    isError = descriptionError != null, supportingText = descriptionError?.let { { Text(it) } },
                    minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth(),
                )
                NumberField(t.fieldExpectedRevenue, revenue, { revenue = it }, show(revenueError), Modifier.fillMaxWidth(), "€", t.fieldExpectedRevenueHint)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = registered, onCheckedChange = { registered = it })
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.fieldVatRegistered)
                        Text(t.fieldVatRegisteredHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (registered) Select(t.fieldSalesVat, salesVat, vatRates, { f.percent(it) }, { salesVat = it }, Modifier.fillMaxWidth())
                NumberField(t.fieldTargetProfit, profit, { profit = it }, show(profitError), Modifier.fillMaxWidth(), "€", t.fieldTargetProfitHint)
                NumberField(
                    t.fieldAveragePrice + " (" + t.optional + ")", price, { price = it }, show(priceError), Modifier.fillMaxWidth(), "€",
                    t.fieldAveragePriceHint,
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                touched = true
                if (valid) {
                    state.saveScenario(
                        base.copy(
                            name = name.trim(),
                            description = description.trim(),
                            expectedMonthlyRevenue = revenueValue!!,
                            salesVatRate = salesVat,
                            vatRegistered = registered,
                            targetMonthlyProfit = profitValue!!,
                            averageSalePrice = priceValue?.takeIf { it.signum() > 0 },
                        ),
                    )
                    onDismiss()
                }
            }) { Text(t.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t.cancel) } },
    )
}

@Composable
fun CompareScreen(state: AppState, files: FileDialogs) {
    val t = state.strings
    val f = state.formats
    val dark = LocalExtraColors.current.dark
    PageTitle(t.compareTitle, t.compareIntro) {
        OutlinedButton(onClick = { exportComparisonPdf(state, files, state.compareIds) }, enabled = state.compareIds.size >= 2) { Text(t.exportPdf) }
    }
    Section(t.compareSelect, Modifier.fillMaxWidth()) {
        state.scenarios.forEach { s ->
            val checked = s.id in state.compareIds
            val canAdd = state.compareIds.size < 4
            Row(
                Modifier.fillMaxWidth().clickable(enabled = checked || canAdd) {
                    state.compareIds = if (checked) state.compareIds - s.id else state.compareIds + s.id
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checked,
                    enabled = checked || canAdd,
                    onCheckedChange = { state.compareIds = if (it) state.compareIds + s.id else state.compareIds - s.id },
                    modifier = Modifier.semantics { contentDescription = s.name },
                )
                Text(s.name, Modifier.weight(1f))
                val index = state.compareIds.indexOf(s.id)
                if (index == 0) Tag(t.baseline, MaterialTheme.colorScheme.primary)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    if (state.compareIds.size < 2) {
        Text(t.compareNeedTwo, style = MaterialTheme.typography.bodyLarge)
        return
    }
    val results = state.results(state.compareIds)
    val barColors = results.indices.map { categoryColor(listOf(0, 1, 4, 2)[it], dark) }

    Section(null, Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(t.figure, Modifier.weight(1.4f), style = MaterialTheme.typography.labelMedium)
            results.forEachIndexed { i, r ->
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(barColors[i], 10)
                    Spacer(Modifier.width(6.dp))
                    Text(r.scenario.name + if (i == 0) " (" + t.baseline.lowercase() + ")" else "", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ComparedFigure.entries.forEach { figure ->
            val row = Comparison.row(results, figure)
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
                Text(t.figure(figure), Modifier.weight(1.4f))
                row.values.forEachIndexed { i, v ->
                    Column(Modifier.weight(1f)) {
                        Text(v?.let(f::money) ?: t.notReachable, style = NumberStyle)
                        row.differences[i]?.let { d ->
                            val good = when (figure) {
                                ComparedFigure.PROFIT_MONTHLY, ComparedFigure.PROFIT_ANNUAL, ComparedFigure.EXPECTED_REVENUE -> d.signum() > 0
                                else -> d.signum() < 0
                            }
                            val colors = LocalExtraColors.current
                            Text(
                                f.moneyDifference(d),
                                style = MaterialTheme.typography.bodySmall.merge(NumberStyle),
                                color = if (d.signum() == 0) MaterialTheme.colorScheme.onSurfaceVariant else if (good) colors.positive else colors.negative,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(12.dp))
        Comparison.mostProfitable(results)?.let { Text(t.mostProfitable(it.scenario.name), style = MaterialTheme.typography.titleSmall) }
        Comparison.lowestBreakEven(results)?.let { Text(t.lowestBreakEven(it.scenario.name), style = MaterialTheme.typography.titleSmall) }
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(ComparedFigure.TOTAL_MONTHLY, ComparedFigure.BREAK_EVEN_MONTHLY, ComparedFigure.PROFIT_MONTHLY).forEach { figure ->
            Section(t.figure(figure), Modifier.weight(1f)) {
                val values = results.map { it.scenario.name to figure.pick(it) }
                CompareBars(
                    values,
                    barColors,
                    f::moneyShort,
                    t.notReachable,
                    t.figure(figure) + ": " + values.joinToString("; ") { (n, v) -> n + " " + (v?.let(f::money) ?: t.notReachable) },
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Disclaimer(t.disclaimerShort)
}
