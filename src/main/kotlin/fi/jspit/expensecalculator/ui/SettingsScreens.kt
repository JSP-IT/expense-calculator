package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import fi.jspit.expensecalculator.data.DuplicateNameException
import fi.jspit.expensecalculator.data.ThemeMode
import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.i18n.Numbers
import fi.jspit.expensecalculator.i18n.Parsed

@Composable
fun CategoriesScreen(state: AppState) {
    val t = state.strings
    val dark = LocalExtraColors.current.dark
    var editing by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Category?>(null) }

    PageTitle(t.categoriesTitle, t.categoriesIntro) {
        Button(onClick = { editing = Category(0, "", state.categories.size % CategoryPalette.size) }) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(6.dp))
            Text(t.addCategory)
        }
    }
    Section(null, Modifier.fillMaxWidth()) {
        if (state.categories.isEmpty()) Text(t.uncategorized)
        state.categories.forEach { c ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ColorDot(categoryColor(c.color, dark), 14)
                Spacer(Modifier.width(14.dp))
                Text(c.name, Modifier.weight(1f))
                Text(t.expenseCount(state.categoryUsage[c.id] ?: 0), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(16.dp))
                IconButton(onClick = { editing = c }) { Icon(Icons.Filled.Edit, t.edit + ": " + c.name) }
                IconButton(onClick = { deleting = c }) { Icon(Icons.Filled.Delete, t.delete + ": " + c.name) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }

    editing?.let { c -> CategoryDialog(state, c) { editing = null } }
    deleting?.let { c ->
        ConfirmDialog(t.confirmDeleteCategory(c.name), t.delete, t, onConfirm = {
            state.change(t.deleted) { state.repo.deleteCategory(c.id) }
        }, onDismiss = { deleting = null })
    }
}

@Composable
private fun CategoryDialog(state: AppState, original: Category, onDismiss: () -> Unit) {
    val t = state.strings
    val dark = LocalExtraColors.current.dark
    var name by remember { mutableStateOf(original.name) }
    var color by remember { mutableStateOf(original.color) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original.id == 0L) t.addCategory else t.edit) },
        text = {
            Column(Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    name, { name = it; error = null }, label = { Text(t.categoryName) }, singleLine = true,
                    isError = error != null, supportingText = error?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth(),
                )
                Select(
                    t.categoryColor, color, CategoryPalette.indices.toList(), t::colorName, { color = it }, Modifier.fillMaxWidth(),
                    leading = { ColorDot(categoryColor(it, dark)) },
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    name.isBlank() -> error = t.errorRequired
                    name.trim().length > Limits.MAX_NAME -> error = t.errorTooLong(Limits.MAX_NAME)
                    else -> try {
                        state.repo.saveCategory(name, color, original.id.takeIf { it != 0L })
                        state.reload()
                        state.message = t.saved
                        onDismiss()
                    } catch (_: DuplicateNameException) {
                        error = t.errorNameTaken
                    }
                }
            }) { Text(t.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t.cancel) } },
    )
}

@Composable
fun SettingsScreen(state: AppState) {
    val t = state.strings
    val f = state.formats
    val settings = state.settings
    PageTitle(t.settingsTitle)

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Section(t.language, Modifier.fillMaxWidth()) {
                Column(Modifier.selectableGroup()) {
                    Language.entries.forEach { lang ->
                        RadioRow(if (lang == Language.FI) "Suomi" else "English", settings.language == lang) {
                            state.saveSettings(settings.copy(language = lang))
                        }
                    }
                }
            }
            Section(t.theme, Modifier.fillMaxWidth()) {
                Column(Modifier.selectableGroup()) {
                    ThemeMode.entries.forEach { mode ->
                        val label = when (mode) {
                            ThemeMode.SYSTEM -> t.themeSystem
                            ThemeMode.LIGHT -> t.themeLight
                            ThemeMode.DARK -> t.themeDark
                        }
                        RadioRow(label, settings.theme == mode) { state.saveSettings(settings.copy(theme = mode)) }
                    }
                }
            }
            Section(t.aboutTitle, Modifier.fillMaxWidth()) {
                Text(t.appName, style = MaterialTheme.typography.titleSmall)
                Text(t.version(state.version), style = MaterialTheme.typography.bodyMedium)
                Text("JSP-IT Solutions Oy · " + t.license, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Text(t.disclaimerTitle, style = MaterialTheme.typography.titleSmall)
                Text(t.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Section(t.companyName, Modifier.fillMaxWidth(), hint = t.companyNameHint) {
                var name by remember(settings.companyName) { mutableStateOf(settings.companyName) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(name, { name = it.take(Limits.MAX_NAME) }, singleLine = true, modifier = Modifier.weight(1f), label = { Text(t.companyName) })
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = {
                        state.saveSettings(settings.copy(companyName = name))
                        state.message = t.saved
                    }, enabled = name != settings.companyName) { Text(t.save) }
                }
            }
            Section(t.vatRates, Modifier.fillMaxWidth(), hint = t.vatRatesHint) {
                var text by remember(settings.vatRates, settings.language) {
                    mutableStateOf(settings.vatRates.joinToString("; ") { f.percentInput(it) })
                }
                val parsed = text.split(';').map { it.trim() }.filter { it.isNotEmpty() }
                    .map { Numbers.parse(it, settings.language, Limits.MAX_PERCENT_DECIMALS, Limits.MAX_PERCENT) }
                val valid = parsed.isNotEmpty() && parsed.all { it is Parsed.Ok }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        text, { text = it.take(200) }, singleLine = true, modifier = Modifier.weight(1f), label = { Text(t.vatRates) },
                        isError = !valid, supportingText = if (!valid) ({ Text(t.vatRatesInvalid) }) else null,
                    )
                    Spacer(Modifier.width(12.dp))
                    OutlinedButton(onClick = {
                        val rates = parsed.map { (it as Parsed.Ok).value }.distinctBy { it.stripTrailingZeros() }.sortedDescending()
                        state.saveSettings(settings.copy(vatRates = rates))
                        state.message = t.saved
                    }, enabled = valid) { Text(t.save) }
                }
            }
            Section(t.dataTitle, Modifier.fillMaxWidth(), hint = t.dataHint) {
                Text(t.dataFolder, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SelectionContainer { Text(state.dataFile?.toString() ?: "-", style = MaterialTheme.typography.bodyMedium) }
                Spacer(Modifier.height(16.dp))
                Text(t.sampleDataHint, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { state.loadSampleData() }) { Text(t.loadSampleData) }
            }
        }
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, onClick = onClick, role = Role.RadioButton).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}
