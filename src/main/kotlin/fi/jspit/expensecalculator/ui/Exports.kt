package fi.jspit.expensecalculator.ui

import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCostResult
import fi.jspit.expensecalculator.i18n.Strings
import fi.jspit.expensecalculator.io.Csv
import fi.jspit.expensecalculator.io.ExistingRows
import fi.jspit.expensecalculator.io.ExpenseImport
import fi.jspit.expensecalculator.io.PdfReport
import fi.jspit.expensecalculator.io.UnitCostFile
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

/** A file name made of letters, digits and dashes. */
fun safeFileName(name: String): String =
    name.lowercase()
        .replace(Regex("[åä]"), "a").replace("ö", "o")
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(60)
        .ifEmpty { "export" }

private fun withExtension(path: Path, extension: String): Path =
    if (path.fileName.toString().lowercase().endsWith(".$extension")) path else path.resolveSibling("${path.fileName}.$extension")

fun exportScenarioPdf(state: AppState, files: FileDialogs, scenario: Scenario) {
    val t = state.strings
    val target = files.save(t.exportPdf, safeFileName(scenario.name) + ".pdf") ?: return
    state.change {
        val expenses = state.repo.expenses(scenario.id)
        val result = Calculator.calculate(scenario, expenses)
        val bytes = PdfReport(state.settings.language, state.settings.companyName, state.version)
            .scenario(result, expenses, state.categories)
        val path = withExtension(target, "pdf")
        Files.write(path, bytes)
        state.message = t.savedTo(path.toString())
    }
}

fun exportComparisonPdf(state: AppState, files: FileDialogs, ids: List<Long>) {
    val t = state.strings
    val target = files.save(t.exportPdf, safeFileName(t.comparisonReportTitle) + ".pdf") ?: return
    state.change {
        val bytes = PdfReport(state.settings.language, state.settings.companyName, state.version).comparison(state.results(ids))
        val path = withExtension(target, "pdf")
        Files.write(path, bytes)
        state.message = t.savedTo(path.toString())
    }
}

fun exportExpensesCsv(state: AppState, files: FileDialogs, scenario: Scenario) {
    val t = state.strings
    val target = files.save(t.exportCsv, safeFileName(scenario.name) + ".csv") ?: return
    state.change {
        val text = Csv.export(state.repo.expenses(scenario.id), state.categories, state.settings.language)
        val path = withExtension(target, "csv")
        Files.writeString(path, text, StandardCharsets.UTF_8)
        state.message = t.savedTo(path.toString())
    }
}

/** Saves [costs] of [scenario] in the file that Quotation Calculator imports into a draft quotation. */
fun exportUnitCosts(state: AppState, files: FileDialogs, scenario: Scenario, costs: List<UnitCostResult>) {
    val t = state.strings
    val target = files.save(t.exportUnitCosts, safeFileName(t.unitCostsTitle + " " + scenario.name) + ".json") ?: return
    state.change {
        val text = UnitCostFile.write(scenario, costs, state.version, Instant.now())
        val path = withExtension(target, "json")
        Files.writeString(path, text, StandardCharsets.UTF_8)
        state.message = t.savedTo(path.toString())
    }
}

/** What was read from a CSV file: the import to preview, or the problems to show. */
class CsvReading(val import: ExpenseImport?, val problems: List<String>)

/** Reads a CSV file for the preview of an import into [scenario]. Nothing is saved. Null when no file was chosen. */
fun readExpensesCsv(state: AppState, files: FileDialogs, scenario: Scenario): CsvReading? {
    val t = state.strings
    val source = files.open(t.importCsv) ?: return null
    if (Files.size(source) > 5 * 1024 * 1024) return CsvReading(null, listOf(t.errorTooLarge))
    val text = runCatching { Files.readString(source, StandardCharsets.UTF_8) }
        .getOrElse { Files.readString(source, StandardCharsets.ISO_8859_1) }
    val result = Csv.import(text, state.settings.language)
    if (!result.ok) return CsvReading(null, result.problems.take(50).map { describeProblem(it, state) })
    return CsvReading(ExpenseImport.plan(result, state.repo.expenses(scenario.id), state.categories), emptyList())
}

/** Saves a previewed import, all of it or none of it. */
fun saveImport(state: AppState, scenario: Scenario, import: ExpenseImport, choice: ExistingRows) {
    val rows = import.toSave(choice)
    val added = rows.count { (e, _) -> e.id == 0L }
    state.change(state.strings.imported(added, rows.size - added)) { state.repo.importExpenses(scenario.id, rows) }
}

/** The name of a CSV column as the editor calls it. */
fun columnName(column: Csv.Column, t: Strings): String = when (column) {
    Csv.Column.NAME -> t.colName
    Csv.Column.CATEGORY -> t.colCategory
    Csv.Column.TYPE -> t.colType
    Csv.Column.AMOUNT -> t.colAmount
    Csv.Column.PERIOD -> t.fieldPeriod
    Csv.Column.PAYMENT_MONTH -> t.fieldPaymentMonth
    Csv.Column.VAT_RATE -> t.fieldVatRate
    Csv.Column.INCLUDES_VAT -> t.fieldAmountIncludesVat
    Csv.Column.PERCENT -> t.fieldPercent
    Csv.Column.INCLUDED -> t.fieldIncluded
    Csv.Column.NOTES -> t.fieldNotes
}

fun describeProblem(p: Csv.Problem, state: AppState): String {
    val t = state.strings
    val column = p.column?.let { columnName(it, t) }
    val reason = when (p.kind) {
        Csv.Problem.Kind.NO_HEADER -> t.errorNoHeader
        Csv.Problem.Kind.MISSING_COLUMN -> t.errorMissingColumn
        Csv.Problem.Kind.OPEN_QUOTE -> t.errorOpenQuote
        Csv.Problem.Kind.REQUIRED -> t.errorRequired
        Csv.Problem.Kind.INVALID_NUMBER -> t.errorNumber
        Csv.Problem.Kind.NEGATIVE -> t.errorNegative
        Csv.Problem.Kind.TOO_LARGE -> t.errorTooLarge
        Csv.Problem.Kind.TOO_MANY_DECIMALS -> t.errorDecimals(if (p.column == Csv.Column.AMOUNT) 2 else 4)
        Csv.Problem.Kind.OUT_OF_RANGE -> if (p.column == Csv.Column.PAYMENT_MONTH) t.errorMonthRange else t.errorPercentRange
        Csv.Problem.Kind.UNKNOWN_VALUE -> t.errorUnknownValue(p.detail)
        Csv.Problem.Kind.TOO_LONG -> t.errorTooLong(p.detail.toIntOrNull() ?: 0)
        Csv.Problem.Kind.TOO_MANY_ROWS -> t.errorTooManyRows(p.detail.toIntOrNull() ?: Csv.MAX_ROWS)
    }
    return t.importLine(p.line, listOfNotNull(column, reason).joinToString(": "))
}
