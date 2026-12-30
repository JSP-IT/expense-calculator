package fi.jspit.expensecalculator.io

import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.i18n.NumberError
import fi.jspit.expensecalculator.i18n.Numbers
import fi.jspit.expensecalculator.i18n.Parsed
import java.math.BigDecimal

/**
 * Expenses as CSV. Finnish files use a semicolon and a decimal comma, English files a comma and a decimal point.
 * Files start with a UTF-8 byte order mark so that Excel detects the encoding. The importer accepts both
 * languages, both delimiters and both decimal separators.
 */
object Csv {
    private const val BOM = '\uFEFF'

    enum class Column { NAME, CATEGORY, TYPE, AMOUNT, PERIOD, PAYMENT_MONTH, VAT_RATE, INCLUDES_VAT, PERCENT, INCLUDED, NOTES }

    private val headers = mapOf(
        Language.EN to listOf(
            "Name", "Category", "Type", "Amount", "Period", "Payment month", "VAT %", "Amount includes VAT",
            "Percent of revenue", "Included", "Notes",
        ),
        Language.FI to listOf(
            "Nimi", "Kategoria", "Tyyppi", "Summa", "Jakso", "Maksukuukausi", "Alv %", "Summa sisältää alv:n",
            "Prosenttia myynnistä", "Mukana", "Muistiinpanot",
        ),
    )

    private val typeWords: Map<CostType, Map<Language, String>> = mapOf(
        CostType.FIXED to mapOf(Language.EN to "fixed", Language.FI to "kiinteä"),
        CostType.VARIABLE to mapOf(Language.EN to "variable", Language.FI to "muuttuva"),
    )
    private val periodWords = mapOf(
        Period.MONTHLY to listOf("monthly", "kuukausittain", "month", "kuukausi"),
        Period.QUARTERLY to listOf("quarterly", "neljännesvuosittain", "quarter", "neljännesvuosi"),
        Period.ANNUAL to listOf("annual", "vuosittain", "yearly", "year", "vuosi"),
    )
    private val yesWords = setOf("yes", "kyllä", "true", "1", "x", "y", "k")
    private val noWords = setOf("no", "ei", "false", "0", "", "n", "e")

    private fun delimiter(language: Language) = if (language == Language.FI) ';' else ','

    /** Quotes a field; values a spreadsheet would run as a formula get a leading apostrophe. */
    fun field(value: String, delimiter: Char): String {
        var s = value
        if (s.isNotEmpty() && s[0] in "=+-@\t\r") s = "'$s"
        return if (s.any { it == delimiter || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    private fun number(value: BigDecimal, language: Language): String {
        val plain = value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString()
        return if (language == Language.FI) plain.replace('.', ',') else plain
    }

    fun export(expenses: List<Expense>, categories: List<Category>, language: Language): String {
        val d = delimiter(language)
        val names = categories.associate { it.id to it.name }
        val yes = if (language == Language.FI) "kyllä" else "yes"
        val no = if (language == Language.FI) "ei" else "no"
        val lines = mutableListOf(headers.getValue(language).joinToString(d.toString()) { field(it, d) })
        for (e in expenses) {
            val type = typeWords.getValue(e.type).getValue(language)
            val period = periodWords.getValue(e.period)[if (language == Language.FI) 1 else 0]
            lines += listOf(
                e.name,
                e.categoryId?.let(names::get) ?: "",
                type,
                if (e.type == CostType.FIXED) number(e.amount, language) else "",
                if (e.type == CostType.FIXED) period else "",
                if (e.type == CostType.FIXED) e.paymentMonth.toString() else "",
                number(e.vatRate, language),
                if (e.includesVat) yes else no,
                if (e.type == CostType.VARIABLE) number(e.percentOfRevenue, language) else "",
                if (e.included) yes else no,
                e.notes,
            ).joinToString(d.toString()) { field(it, d) }
        }
        return BOM + lines.joinToString("\r\n") + "\r\n"
    }

    /** One problem in an imported file; [line] is the line number in the file (the header is line 1). */
    data class Problem(val line: Int, val column: Column?, val kind: Kind, val detail: String = "") {
        enum class Kind { NO_HEADER, MISSING_COLUMN, OPEN_QUOTE, REQUIRED, INVALID_NUMBER, NEGATIVE, TOO_LARGE, TOO_MANY_DECIMALS, OUT_OF_RANGE, UNKNOWN_VALUE, TOO_LONG, TOO_MANY_ROWS }
    }

    /** An imported expense row; the category is a name that may not exist yet. */
    data class Row(val expense: Expense, val categoryName: String?)

    /** [columns] are the ones that the file has. */
    data class ImportResult(val rows: List<Row>, val problems: List<Problem>, val columns: Set<Column> = emptySet()) {
        val ok get() = problems.isEmpty()
    }

    const val MAX_ROWS = 2000

    /**
     * Reads expenses. Unknown columns are ignored; Name and Type are required, the rest have defaults. Problems
     * are collected for every row so that the user can fix the whole file at once.
     */
    fun import(text: String, language: Language): ImportResult {
        val content = text.removePrefix(BOM.toString())
        val firstLine = content.lineSequence().firstOrNull().orEmpty()
        val d = if (firstLine.count { it == ';' } >= firstLine.count { it == ',' } && firstLine.contains(';')) ';' else ','
        val (records, openQuote) = parseRecords(content, d)
        // Without its closing quote, a field swallows the rest of the file, and the rows in it would be lost.
        if (openQuote != null) return ImportResult(emptyList(), listOf(Problem(openQuote, null, Problem.Kind.OPEN_QUOTE)))
        // A semicolon-separated file comes from a decimal-comma locale: "1,500" is one and a half, not 1500.
        val numberLanguage = if (d == ';') Language.FI else language
        if (records.isEmpty()) return ImportResult(emptyList(), listOf(Problem(1, null, Problem.Kind.NO_HEADER)))

        val header = records.first().fields.map { normalize(it) }
        val index = Column.entries.associateWith { col ->
            val names = headers.values.map { normalize(it[col.ordinal]) }.toSet()
            header.indexOfFirst { it in names }
        }
        val problems = mutableListOf<Problem>()
        if (index.getValue(Column.NAME) < 0) problems += Problem(1, Column.NAME, Problem.Kind.MISSING_COLUMN)
        if (index.getValue(Column.TYPE) < 0) problems += Problem(1, Column.TYPE, Problem.Kind.MISSING_COLUMN)
        if (problems.isNotEmpty()) return ImportResult(emptyList(), problems)

        val dataRecords = records.drop(1).filterNot { r -> r.fields.all { it.isBlank() } }
        if (dataRecords.size > MAX_ROWS) {
            return ImportResult(emptyList(), listOf(Problem(dataRecords[MAX_ROWS].line, null, Problem.Kind.TOO_MANY_ROWS, MAX_ROWS.toString())))
        }

        val rows = mutableListOf<Row>()
        for (record in dataRecords) {
            val line = record.line
            fun get(col: Column): String = index.getValue(col).let { i -> if (i >= 0) record.fields.getOrNull(i)?.let(::unescape).orEmpty().trim() else "" }
            val rowProblems = mutableListOf<Problem>()

            fun num(col: Column, maxDecimals: Int, max: BigDecimal, default: BigDecimal): BigDecimal {
                val raw = get(col)
                if (raw.isEmpty()) return default
                return when (val p = Numbers.parse(raw, numberLanguage, maxDecimals, max)) {
                    is Parsed.Ok -> p.value
                    is Parsed.Error -> {
                        val kind = when (p.reason) {
                            NumberError.NEGATIVE -> Problem.Kind.NEGATIVE
                            NumberError.TOO_LARGE -> if (max == Limits.MAX_PERCENT) Problem.Kind.OUT_OF_RANGE else Problem.Kind.TOO_LARGE
                            NumberError.TOO_MANY_DECIMALS -> Problem.Kind.TOO_MANY_DECIMALS
                            else -> Problem.Kind.INVALID_NUMBER
                        }
                        rowProblems += Problem(line, col, kind, raw)
                        default
                    }
                }
            }

            fun flag(col: Column, default: Boolean): Boolean {
                val raw = get(col).lowercase()
                return when {
                    index.getValue(col) < 0 || raw.isEmpty() -> default
                    raw in yesWords -> true
                    raw in noWords -> false
                    else -> default.also { rowProblems += Problem(line, col, Problem.Kind.UNKNOWN_VALUE, raw) }
                }
            }

            val name = get(Column.NAME)
            if (name.isEmpty()) rowProblems += Problem(line, Column.NAME, Problem.Kind.REQUIRED)
            if (name.length > Limits.MAX_NAME) rowProblems += Problem(line, Column.NAME, Problem.Kind.TOO_LONG, Limits.MAX_NAME.toString())

            val typeRaw = get(Column.TYPE).lowercase()
            val type = typeWords.entries.firstOrNull { (_, words) -> typeRaw in words.values }?.key
            if (type == null) {
                rowProblems += if (typeRaw.isEmpty()) {
                    Problem(line, Column.TYPE, Problem.Kind.REQUIRED)
                } else {
                    Problem(line, Column.TYPE, Problem.Kind.UNKNOWN_VALUE, typeRaw)
                }
            }

            val periodRaw = get(Column.PERIOD).lowercase()
            val period = if (periodRaw.isEmpty()) {
                Period.MONTHLY
            } else {
                periodWords.entries.firstOrNull { periodRaw in it.value }?.key
                    ?: Period.MONTHLY.also { rowProblems += Problem(line, Column.PERIOD, Problem.Kind.UNKNOWN_VALUE, periodRaw) }
            }

            val amount = num(Column.AMOUNT, Limits.MAX_MONEY_DECIMALS, Limits.MAX_AMOUNT, BigDecimal.ZERO)
            if (type == CostType.FIXED && get(Column.AMOUNT).isEmpty()) rowProblems += Problem(line, Column.AMOUNT, Problem.Kind.REQUIRED)
            val percent = num(Column.PERCENT, Limits.MAX_PERCENT_DECIMALS, Limits.MAX_PERCENT, BigDecimal.ZERO)
            if (type == CostType.VARIABLE && get(Column.PERCENT).isEmpty()) rowProblems += Problem(line, Column.PERCENT, Problem.Kind.REQUIRED)
            val vat = num(Column.VAT_RATE, Limits.MAX_PERCENT_DECIMALS, Limits.MAX_PERCENT, BigDecimal.ZERO)

            val monthRaw = get(Column.PAYMENT_MONTH)
            val month = if (monthRaw.isEmpty()) 1 else monthRaw.toIntOrNull()?.takeIf { it in 1..12 }
                ?: 1.also { rowProblems += Problem(line, Column.PAYMENT_MONTH, Problem.Kind.OUT_OF_RANGE, monthRaw) }

            val notes = get(Column.NOTES)
            if (notes.length > Limits.MAX_NOTES) rowProblems += Problem(line, Column.NOTES, Problem.Kind.TOO_LONG, Limits.MAX_NOTES.toString())
            val category = get(Column.CATEGORY).takeIf { it.isNotEmpty() }
            if ((category?.length ?: 0) > Limits.MAX_NAME) rowProblems += Problem(line, Column.CATEGORY, Problem.Kind.TOO_LONG, Limits.MAX_NAME.toString())

            val includesVat = flag(Column.INCLUDES_VAT, false)
            val included = flag(Column.INCLUDED, true)

            if (rowProblems.isEmpty() && type != null) {
                rows += Row(
                    Expense(
                        name = name,
                        type = type,
                        amount = if (type == CostType.FIXED) amount else BigDecimal.ZERO,
                        period = period,
                        paymentMonth = month,
                        vatRate = vat,
                        includesVat = includesVat,
                        percentOfRevenue = if (type == CostType.VARIABLE) percent else BigDecimal.ZERO,
                        included = included,
                        notes = notes,
                    ),
                    category,
                )
            }
            problems += rowProblems
        }
        return ImportResult(if (problems.isEmpty()) rows else emptyList(), problems, Column.entries.filterTo(mutableSetOf()) { index.getValue(it) >= 0 })
    }

    private fun normalize(s: String) = s.trim().removePrefix(BOM.toString()).lowercase()

    /** Removes the apostrophe the exporter adds in front of formula-like values. */
    private fun unescape(s: String) = if (s.length > 1 && s[0] == '\'' && s[1] in "=+-@\t\r") s.substring(1) else s

    private data class Record(val line: Int, val fields: List<String>)

    /**
     * RFC 4180 parsing: quoted fields may contain delimiters, doubled quotes and line breaks. The second value is the line
     * of a quote that is never closed, or null.
     */
    private fun parseRecords(text: String, d: Char): Pair<List<Record>, Int?> {
        val records = mutableListOf<Record>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var line = 1
        var recordStart = 1
        var quoteLine = 1
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (quoted) {
                when {
                    ch == '"' && text.getOrNull(i + 1) == '"' -> { field.append('"'); i++ }
                    ch == '"' -> quoted = false
                    else -> { if (ch == '\n') line++; field.append(ch) }
                }
            } else {
                when (ch) {
                    '"' -> { quoted = true; quoteLine = line }
                    d -> { fields.add(field.toString()); field.clear() }
                    '\r' -> {}
                    '\n' -> {
                        fields.add(field.toString()); field.clear()
                        records += Record(recordStart, fields)
                        fields = mutableListOf()
                        line++
                        recordStart = line
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) {
            fields.add(field.toString())
            records += Record(recordStart, fields)
        }
        return records to quoteLine.takeIf { quoted }
    }
}
