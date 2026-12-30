package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.io.ExistingRows
import fi.jspit.expensecalculator.io.ExpenseImport
import java.math.BigDecimal

@Composable
fun ExpensesScreen(state: AppState, files: FileDialogs) {
    val t = state.strings
    val f = state.formats
    val scenario = state.selected
    if (scenario == null) {
        PageTitle(t.expensesTitle)
        Text(t.welcomeText)
        return
    }
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<CostType?>(null) }
    var categoryFilter by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Expense?>(null) }
    var deleting by remember { mutableStateOf<Expense?>(null) }
    var reading by remember { mutableStateOf<CsvReading?>(null) }
    val dark = LocalExtraColors.current.dark
    val categories = state.categories.associateBy { it.id }

    PageTitle(t.expensesTitle, scenario.name + " · " + t.expenseCount(state.expenses.size)) {
        OutlinedButton(onClick = { reading = readExpensesCsv(state, files, scenario) }) { Text(t.importCsv) }
        OutlinedButton(onClick = { exportExpensesCsv(state, files, scenario) }, enabled = state.expenses.isNotEmpty()) { Text(t.exportCsv) }
        Button(onClick = { editing = Expense(name = "", scenarioId = scenario.id, vatRate = state.settings.vatRates.firstOrNull() ?: BigDecimal.ZERO) }) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(t.addExpense)
        }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(100) },
            label = { Text(t.searchExpenses) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            modifier = Modifier.widthIn(min = 280.dp),
        )
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf<CostType?>(null, CostType.FIXED, CostType.VARIABLE).forEach { type ->
                FilterChip(
                    selected = typeFilter == type,
                    onClick = { typeFilter = type },
                    label = { Text(type?.let(t::costType) ?: t.allTypes) },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Select(
            label = t.colCategory,
            selected = categoryFilter,
            options = listOf<Long?>(null) + state.categories.map { it.id },
            display = { id -> id?.let { categories[it]?.name } ?: t.allTypes },
            onSelect = { categoryFilter = it },
            modifier = Modifier.width(220.dp),
        )
    }
    Spacer(Modifier.height(16.dp))

    val shown = state.expenses.filter { e ->
        (typeFilter == null || e.type == typeFilter) &&
            (categoryFilter == null || e.categoryId == categoryFilter) &&
            (query.isBlank() || e.name.contains(query.trim(), ignoreCase = true) || e.notes.contains(query.trim(), ignoreCase = true))
    }

    Section(null, Modifier.fillMaxWidth()) {
        if (state.expenses.isEmpty()) {
            Text(t.noExpensesYet, style = MaterialTheme.typography.bodyLarge)
            return@Section
        }
        // Header
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t.colIncluded, Modifier.width(72.dp), style = MaterialTheme.typography.labelMedium)
            Text(t.colName, Modifier.weight(2.2f), style = MaterialTheme.typography.labelMedium)
            Text(t.colCategory, Modifier.weight(1.3f), style = MaterialTheme.typography.labelMedium)
            Text(t.colType, Modifier.weight(0.9f), style = MaterialTheme.typography.labelMedium)
            Text(t.colAmount, Modifier.weight(1.6f), style = MaterialTheme.typography.labelMedium)
            Text(t.colMonthly, Modifier.weight(1.1f), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(96.dp))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (shown.isEmpty()) {
            Text(t.noMatches, Modifier.padding(vertical = 16.dp))
        }
        shown.forEach { e ->
            val category = e.categoryId?.let(categories::get)
            val monthly = Calculator.monthlyCost(e, scenario.vatRegistered, scenario.expectedMonthlyRevenue)
            val muted = if (e.included) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                Modifier.fillMaxWidth().clickable { editing = e }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(72.dp)) {
                    Checkbox(
                        checked = e.included,
                        onCheckedChange = { state.setIncluded(e, it) },
                        modifier = Modifier.semantics { contentDescription = t.fieldIncluded + ": " + e.name },
                    )
                }
                Column(Modifier.weight(2.2f)) {
                    Text(e.name, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (e.notes.isNotBlank()) {
                        Text(e.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(Modifier.weight(1.3f), verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(categoryColor(category?.color, dark), 10)
                    Spacer(Modifier.width(8.dp))
                    Text(category?.name ?: t.uncategorized, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(Modifier.weight(0.9f)) {
                    Tag(t.costType(e.type), if (e.type == CostType.FIXED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                }
                Text(
                    when (e.type) {
                        CostType.FIXED -> f.money(e.amount) + " " + t.periodAdverb(e.period)
                        CostType.VARIABLE -> t.percentOfRevenue(f.percent(e.percentOfRevenue))
                    },
                    Modifier.weight(1.6f),
                    color = muted,
                    style = NumberStyle,
                )
                Text(if (e.included) f.money(monthly) else "–", Modifier.weight(1.1f), color = muted, style = NumberStyle)
                Row(Modifier.width(96.dp), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { editing = e }) { Icon(Icons.Filled.Edit, t.edit + ": " + e.name) }
                    IconButton(onClick = { deleting = e }) { Icon(Icons.Filled.Delete, t.delete + ": " + e.name) }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        state.result?.let { r ->
            Spacer(Modifier.height(12.dp))
            ValueRow(t.kpiMonthlyCosts, f.money(r.totalMonthly), strong = true)
        }
    }

    editing?.let { e -> ExpenseDialog(state, e, onDismiss = { editing = null }) }
    deleting?.let { e ->
        ConfirmDialog(t.confirmDeleteExpense(e.name), t.delete, t, onConfirm = { state.deleteExpense(e) }, onDismiss = { deleting = null })
    }
    reading?.import?.let { ImportDialog(state, scenario, it) { reading = null } }
    reading?.problems?.takeIf { it.isNotEmpty() }?.let { problems ->
        AlertDialog(
            onDismissRequest = { reading = null },
            title = { Text(t.importCsv) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(t.importFailed)
                    Spacer(Modifier.height(8.dp))
                    problems.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { reading = null }) { Text(t.close) } },
        )
    }
}

/** What a CSV file would do to the scenario. Nothing is saved before the button is pressed. */
@Composable
fun ImportDialog(state: AppState, scenario: Scenario, import: ExpenseImport, onDismiss: () -> Unit) {
    val t = state.strings
    val f = state.formats
    var choice by remember { mutableStateOf(ExistingRows.KEEP) }
    val count = import.toSave(choice).size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t.importCsv) },
        text = {
            Column {
                Text(t.importPreview)
                Text(t.importCounts(import.new.size, import.existing.size - import.changed.size, import.changed.size), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    items(import.rows) { r ->
                        val e = r.row.expense
                        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Row {
                                Text(e.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (e.type == CostType.FIXED) f.money(e.amount) + " " + t.periodAdverb(e.period) else t.percentOfRevenue(f.percent(e.percentOfRevenue)))
                            }
                            Text(
                                when {
                                    r.isNew -> t.importNew
                                    r.changes.isEmpty() -> t.importSame
                                    else -> t.importChanged(r.changes.joinToString(", ") { columnName(it, t) })
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (import.existing.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(t.importExisting, style = MaterialTheme.typography.titleSmall)
                    Column(Modifier.selectableGroup()) {
                        listOf(ExistingRows.KEEP to t.importKeep, ExistingRows.UPDATE to t.importUpdate, ExistingRows.ADD to t.importAdd).forEach { (value, label) ->
                            Row(
                                Modifier.fillMaxWidth().selectable(choice == value, role = Role.RadioButton) { choice = value }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = choice == value, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(label)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { saveImport(state, scenario, import, choice); onDismiss() }, enabled = count > 0) { Text(t.importConfirm(count)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t.cancel) } },
    )
}

/** Adds or edits an expense. Numbers are validated as the user types; Save is enabled only when all are valid. */
@Composable
fun ExpenseDialog(state: AppState, original: Expense, onDismiss: () -> Unit) {
    val t = state.strings
    val f = state.formats
    val lang = state.settings.language
    var name by remember { mutableStateOf(original.name) }
    var categoryId by remember { mutableStateOf(original.categoryId) }
    var type by remember { mutableStateOf(original.type) }
    var amount by remember { mutableStateOf(if (original.id == 0L) "" else f.input(original.amount)) }
    var includesVat by remember { mutableStateOf(original.includesVat) }
    var vatRate by remember { mutableStateOf(original.vatRate) }
    var period by remember { mutableStateOf(original.period) }
    var paymentMonth by remember { mutableStateOf(original.paymentMonth) }
    var percent by remember { mutableStateOf(if (original.id == 0L) "" else f.percentInput(original.percentOfRevenue)) }
    var included by remember { mutableStateOf(original.included) }
    var notes by remember { mutableStateOf(original.notes) }
    var touched by remember { mutableStateOf(false) }

    val nameError = when {
        name.isBlank() -> t.errorRequired
        name.trim().length > Limits.MAX_NAME -> t.errorTooLong(Limits.MAX_NAME)
        else -> null
    }
    val (amountValue, amountError) = numberError(amount, t, lang, Limits.MAX_MONEY_DECIMALS, Limits.MAX_AMOUNT)
    val (percentValue, percentError) = numberError(percent, t, lang, Limits.MAX_PERCENT_DECIMALS, Limits.MAX_PERCENT, percent = true)
    val notesError = if (notes.length > Limits.MAX_NOTES) t.errorTooLong(Limits.MAX_NOTES) else null
    val valid = nameError == null && notesError == null &&
        (if (type == CostType.FIXED) amountError == null else percentError == null)

    val draft = Expense(
        id = original.id,
        scenarioId = original.scenarioId,
        categoryId = categoryId,
        name = name.trim(),
        type = type,
        amount = if (type == CostType.FIXED) amountValue ?: BigDecimal.ZERO else BigDecimal.ZERO,
        period = period,
        paymentMonth = paymentMonth,
        vatRate = vatRate,
        includesVat = includesVat,
        percentOfRevenue = if (type == CostType.VARIABLE) percentValue ?: BigDecimal.ZERO else BigDecimal.ZERO,
        included = included,
        notes = notes.trim(),
        position = original.position,
    )
    val vatRates = (state.settings.vatRates + original.vatRate).distinctBy { it.stripTrailingZeros() }.sortedDescending()
    val show = { error: String? -> if (touched) error else null }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original.id == 0L) t.addExpense else t.editExpense) },
        text = {
            Column(Modifier.width(560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t.fieldName) },
                    singleLine = true,
                    isError = show(nameError) != null,
                    supportingText = show(nameError)?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Select(
                        label = t.fieldCategory,
                        selected = categoryId,
                        options = listOf<Long?>(null) + state.categories.map { it.id },
                        display = { id -> state.categories.firstOrNull { it.id == id }?.name ?: t.uncategorized },
                        onSelect = { categoryId = it },
                        leading = { id -> ColorDot(categoryColor(state.categories.firstOrNull { it.id == id }?.color, LocalExtraColors.current.dark)) },
                        modifier = Modifier.weight(1f),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(t.fieldType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.selectableGroup()) {
                            CostType.entries.forEach { option ->
                                Row(
                                    Modifier.selectable(type == option, onClick = { type = option }, role = Role.RadioButton).padding(end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = type == option, onClick = null)
                                    Text(t.costType(option))
                                }
                            }
                        }
                    }
                }
                Text(
                    if (type == CostType.FIXED) t.fixedHint else t.variableHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (type == CostType.FIXED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        NumberField(t.fieldAmount, amount, { amount = it }, show(amountError), Modifier.weight(1f), suffix = "€")
                        Select(t.fieldPeriod, period, Period.entries, t::period, { period = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Select(t.fieldVatRate, vatRate, vatRates, { f.percent(it) }, { vatRate = it }, Modifier.weight(1f))
                        Row(Modifier.weight(1f).padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = includesVat, onCheckedChange = { includesVat = it })
                            Text(t.fieldAmountIncludesVat, Modifier.clickable { includesVat = !includesVat })
                        }
                    }
                    if (period != Period.MONTHLY) {
                        Select(
                            t.fieldPaymentMonth,
                            paymentMonth,
                            (1..12).toList(),
                            { f.monthName(it) },
                            { paymentMonth = it },
                            Modifier.fillMaxWidth(),
                        )
                        Text(t.fieldPaymentMonthHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (amountValue != null) {
                        val scenario = state.selected
                        val monthly = Calculator.monthlyEquivalent(draft, scenario?.vatRegistered ?: true)
                        Text(t.monthlyEquivalent(f.money(monthly)), style = MaterialTheme.typography.bodyMedium.merge(NumberStyle), color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    NumberField(t.fieldPercent, percent, { percent = it }, show(percentError), Modifier.fillMaxWidth(), suffix = "%", hint = t.fieldPercentHint)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = included, onCheckedChange = { included = it })
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(t.fieldIncluded)
                        Text(t.fieldIncludedHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(t.fieldNotes + " (" + t.optional + ")") },
                    isError = notesError != null,
                    supportingText = notesError?.let { { Text(it) } },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                touched = true
                if (valid) {
                    state.saveExpense(draft)
                    onDismiss()
                }
            }) { Text(t.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t.cancel) } },
    )
}
