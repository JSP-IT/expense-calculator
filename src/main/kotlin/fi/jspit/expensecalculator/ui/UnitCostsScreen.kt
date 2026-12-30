package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.CostUnitKind
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCost
import java.math.BigDecimal

/** What one hour or one unit costs, and the export of those costs for a quotation. */
@Composable
fun UnitCostsScreen(state: AppState, files: FileDialogs) {
    val t = state.strings
    val f = state.formats
    val scenario = state.selected
    if (scenario == null) {
        PageTitle(t.unitCostsTitle)
        Text(t.welcomeText)
        return
    }
    var editing by remember { mutableStateOf<UnitCost?>(null) }
    var deleting by remember { mutableStateOf<UnitCost?>(null) }
    // The costs left out of the export; new costs are ticked.
    var unticked by remember { mutableStateOf(emptySet<String>()) }
    val exported = state.unitCosts.filter { it.exportable && it.unitCost.uid !in unticked }

    PageTitle(t.unitCostsTitle, scenario.name) {
        OutlinedButton(
            onClick = { exportUnitCosts(state, files, scenario, exported) },
            enabled = exported.isNotEmpty() && exported.size <= Limits.MAX_UNIT_COSTS,
        ) { Text(t.exportUnitCosts) }
        Button(
            onClick = { editing = UnitCost(scenarioId = scenario.id, name = "", unitsPerMonth = BigDecimal.ZERO) },
            enabled = state.expenses.isNotEmpty(),
        ) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(t.addUnitCost)
        }
    }
    Text(t.unitCostsIntro)
    Spacer(Modifier.height(16.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.unitCosts.isEmpty()) {
            Section(null, Modifier.fillMaxWidth()) {
                Text(if (state.expenses.isEmpty()) t.unitCostsNeedExpenses else t.noUnitCosts, style = MaterialTheme.typography.bodyLarge)
            }
        }
        state.unitCosts.forEach { r ->
            val u = r.unitCost
            Section(null, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = r.exportable && u.uid !in unticked,
                        enabled = r.exportable,
                        onCheckedChange = { unticked = if (it) unticked - u.uid else unticked + u.uid },
                        modifier = Modifier.semantics { contentDescription = t.exportThis + ": " + u.name },
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(u.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            t.unitCostFormula(f.money(r.monthlyCost), f.number(u.unitsPerMonth), u.unit),
                            style = MaterialTheme.typography.bodyMedium.merge(NumberStyle),
                        )
                        Note(r.expenses.joinToString(", ") { it.name })
                        Note(if (r.vatIncluded) t.unitCostWithVat else t.unitCostWithoutVat)
                        if (r.dependsOnRevenue) Note(t.unitCostDependsOnRevenue(f.money(scenario.expectedMonthlyRevenue)))
                        if (r.excluded > 0) Note(t.unitCostExcluded(r.excluded))
                        if (!r.exportable) Note(t.unitCostNothing)
                    }
                    Text(t.perUnit(f.unitCost(r.perUnit), u.unit), style = MaterialTheme.typography.titleMedium.merge(NumberStyle))
                    Spacer(Modifier.width(12.dp))
                    IconButton(onClick = { editing = u }) { Icon(Icons.Filled.Edit, t.edit + ": " + u.name) }
                    IconButton(onClick = { deleting = u }) { Icon(Icons.Filled.Delete, t.delete + ": " + u.name) }
                }
            }
        }
        if (state.unitCosts.isNotEmpty()) Note(t.exportUnitCostsHint)
    }

    editing?.let { u -> UnitCostDialog(state, scenario, u) { editing = null } }
    deleting?.let { u ->
        ConfirmDialog(t.confirmDeleteUnitCost(u.name), t.delete, t, onConfirm = { state.deleteUnitCost(u) }, onDismiss = { deleting = null })
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Adds (id 0) or edits a unit cost. The result is shown while the values are typed. */
@Composable
fun UnitCostDialog(state: AppState, scenario: Scenario, original: UnitCost, onDismiss: () -> Unit) {
    val t = state.strings
    val f = state.formats
    val lang = state.settings.language
    var name by remember { mutableStateOf(original.name) }
    var kind by remember { mutableStateOf(original.kind) }
    var unit by remember { mutableStateOf(if (original.kind == CostUnitKind.UNIT) original.unit else "") }
    var units by remember { mutableStateOf(if (original.id == 0L) "" else f.percentInput(original.unitsPerMonth)) }
    var chosen by remember { mutableStateOf(original.expenseIds) }
    var touched by remember { mutableStateOf(false) }

    val nameError = when {
        name.isBlank() -> t.errorRequired
        name.trim().length > Limits.MAX_NAME -> t.errorTooLong(Limits.MAX_NAME)
        else -> null
    }
    val unitError = when {
        kind == CostUnitKind.HOUR -> null
        unit.isBlank() -> t.errorRequired
        unit.trim().length > Limits.MAX_UNIT -> t.errorTooLong(Limits.MAX_UNIT)
        else -> null
    }
    val (unitsValue, parseError) = numberError(units, t, lang, Limits.MAX_UNITS_DECIMALS, Limits.MAX_UNITS)
    val unitsError = parseError ?: if (unitsValue?.signum() == 0) t.errorPositive else null
    val expensesError = when {
        chosen.isEmpty() -> t.unitCostChooseExpenses
        chosen.size > Limits.MAX_UNIT_COST_EXPENSES -> t.unitCostTooManyExpenses(Limits.MAX_UNIT_COST_EXPENSES)
        else -> null
    }
    val valid = listOf(nameError, unitError, unitsError, expensesError).all { it == null }
    val show = { error: String? -> if (touched) error else null }
    val unitText = if (kind == CostUnitKind.HOUR) UnitCost.HOUR_UNIT else unit.trim()
    val draft = original.copy(name = name.trim(), kind = kind, unit = unitText, unitsPerMonth = unitsValue ?: BigDecimal.ZERO, expenseIds = chosen)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original.id == 0L) t.addUnitCost else t.editUnitCost) },
        text = {
            Column(Modifier.width(560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    name, { name = it }, label = { Text(t.fieldName) }, singleLine = true,
                    isError = show(nameError) != null, supportingText = show(nameError)?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    Text(t.unitKind, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.selectableGroup()) {
                        CostUnitKind.entries.forEach { option ->
                            Row(
                                Modifier.selectable(kind == option, onClick = { kind = option }, role = Role.RadioButton).padding(end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = kind == option, onClick = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (option == CostUnitKind.HOUR) t.unitKindHour else t.unitKindUnit)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    if (kind == CostUnitKind.UNIT) {
                        OutlinedTextField(
                            unit, { unit = it }, label = { Text(t.fieldUnit) }, singleLine = true,
                            isError = show(unitError) != null, supportingText = { Text(show(unitError) ?: t.fieldUnitHint) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    NumberField(
                        if (kind == CostUnitKind.HOUR) t.fieldHoursPerMonth else t.fieldUnitsPerMonth,
                        units, { units = it }, show(unitsError), Modifier.weight(1f),
                        hint = if (kind == CostUnitKind.HOUR) t.fieldHoursPerMonthHint else t.fieldUnitsPerMonthHint,
                    )
                }
                Column {
                    Text(t.unitCostExpenses, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    show(expensesError)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                    state.expenses.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(e.id in chosen, role = Role.Checkbox, onValueChange = { chosen = if (it) chosen + e.id else chosen - e.id })
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = e.id in chosen, onCheckedChange = null)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (e.included) e.name else e.name + " (" + t.excludedNow + ")",
                                Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                f.money(Calculator.monthlyCost(e, scenario.vatRegistered, scenario.expectedMonthlyRevenue)) + " " + t.perMonth,
                                style = NumberStyle,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (unitsError == null && chosen.isNotEmpty()) {
                    val result = Calculator.unitCost(scenario, state.expenses, draft)
                    Text(
                        t.perUnit(f.unitCost(result.perUnit), unitText.ifEmpty { "–" }),
                        style = MaterialTheme.typography.titleMedium.merge(NumberStyle),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                TextButton(onClick = onDismiss) { Text(t.cancel) }
                Button(onClick = {
                    touched = true
                    if (valid) {
                        state.saveUnitCost(draft)
                        onDismiss()
                    }
                }) { Text(t.save) }
            }
        },
    )
}
