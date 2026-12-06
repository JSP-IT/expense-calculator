package fi.jspit.expensecalculator.io

import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.Comparison
import fi.jspit.expensecalculator.domain.ComparedFigure
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.ScenarioResult
import fi.jspit.expensecalculator.i18n.Formats
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.i18n.stringsFor
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import java.awt.Color
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate

/** Chart colours for categories, in the same order as the app palette. */
internal val REPORT_PALETTE = listOf(
    Color(0x0F, 0x76, 0x6E), Color(0x25, 0x63, 0xEB), Color(0x7C, 0x3A, 0xED), Color(0xE1, 0x1D, 0x48),
    Color(0xEA, 0x58, 0x0C), Color(0xD9, 0x77, 0x06), Color(0x16, 0xA3, 0x4A), Color(0x47, 0x55, 0x69),
)

/**
 * A4 PDF reports drawn with the 14 standard PDF fonts (Helvetica). They use WinAnsi encoding, which covers Finnish
 * letters and the euro sign; other characters are replaced by [safe].
 */
class PdfReport(private val language: Language, private val companyName: String, private val version: String) {
    private val t = stringsFor(language)
    private val f = Formats(language)

    fun scenario(result: ScenarioResult, expenses: List<Expense>, categories: List<Category>, today: LocalDate = LocalDate.now()): ByteArray =
        render { w ->
            val s = result.scenario
            w.header(t.reportTitle, s.name, today)
            if (s.description.isNotBlank()) w.paragraph(s.description, size = 10f)
            w.note(t.disclaimerShort)

            w.heading(t.keyFigures)
            val rows = buildList {
                add(t.kpiMonthlyCosts to f.money(result.totalMonthly))
                add(t.kpiAnnualCosts to f.money(result.totalAnnual))
                add(t.fixedCosts + " " + t.perMonth to f.money(result.fixedMonthly))
                add(
                    t.variableCosts + " " + t.perMonth to
                        f.money(result.variableMonthly) + " (" + t.variableShare(f.percentOfRatio(result.variableRatio)) + ")",
                )
                add(t.contributionMargin to f.percentOfRatio(result.contributionMarginRatio))
                add(
                    t.kpiBreakEven to (
                        result.breakEvenMonthly?.let { be ->
                            f.money(be) + (result.breakEvenSalesPerMonth?.let { " (" + t.breakEvenSales(f.count(it)) + ")" } ?: "")
                        } ?: t.noBreakEven(f.percentOfRatio(result.variableRatio))
                        ),
                )
                add(
                    t.kpiRequiredRevenue to (
                        result.requiredMonthlyRevenue?.let { req ->
                            f.money(req) + if (s.vatRegistered) " (" + t.withVat(f.money(result.requiredMonthlyRevenueWithVat!!)) + ")" else ""
                        } ?: t.notReachable
                        ),
                )
                add(t.kpiProfit to f.money(result.profitMonthly))
                add(t.figure(ComparedFigure.PROFIT_ANNUAL) to f.money(result.profitAnnual))
                result.profitMargin?.let { add(t.profitMargin to f.percentOfRatio(it)) }
                result.safetyMargin?.let { add(t.safetyMargin to f.percentOfRatio(it)) }
            }
            w.table(listOf(0.62f, 0.38f), rows.map { listOf(it.first, it.second) }, alignRight = setOf(1))

            w.heading(t.revenueAssumptions)
            w.table(
                listOf(0.62f, 0.38f),
                listOfNotNull(
                    listOf(t.fieldExpectedRevenue, f.money(s.expectedMonthlyRevenue)),
                    listOf(t.fieldVatRegistered, if (s.vatRegistered) t.yes else t.no),
                    if (s.vatRegistered) listOf(t.fieldSalesVat, f.percent(s.salesVatRate)) else null,
                    listOf(t.fieldTargetProfit, f.money(s.targetMonthlyProfit)),
                    s.averageSalePrice?.let { listOf(t.fieldAveragePrice, f.money(it)) },
                ),
                alignRight = setOf(1),
            )

            if (result.byCategory.isNotEmpty()) {
                w.heading(t.costsByCategory)
                val names = categories.associateBy { it.id }
                val max = result.byCategory.maxOf { it.monthly }
                for (share in result.byCategory) {
                    val category = share.categoryId?.let(names::get)
                    val color = category?.let { REPORT_PALETTE[it.color.mod(REPORT_PALETTE.size)] } ?: Color.GRAY
                    w.barRow(category?.name ?: t.uncategorized, share.monthly.divide(max, MathContext.DECIMAL64).toFloat(), color,
                        f.money(share.monthly) + " " + t.perMonth, f.percentOfRatio(share.share))
                }
            }

            w.heading(t.paymentsByMonth)
            w.paragraph(t.paymentsByMonthHint + " " + t.average + ": " + f.money(result.profile.average) + ", " +
                t.highest.lowercase() + ": " + f.money(result.profile.highest) + ", " + t.lowest.lowercase() + ": " +
                f.money(result.profile.lowest) + ".", size = 9f)
            w.monthChart((1..12).map { f.monthName(it, short = true) }, result.profile.months)

            w.heading(t.expensesHeading)
            val names = categories.associate { it.id to it.name }
            val registered = s.vatRegistered
            w.table(
                listOf(0.34f, 0.2f, 0.26f, 0.2f),
                listOf(listOf(t.colName, t.colCategory, t.colAmount, t.colMonthly)) +
                    expenses.map { e ->
                        val amount = when (e.type) {
                            CostType.FIXED -> f.money(e.amount) + " " + t.periodAdverb(e.period) +
                                if (e.vatRate.signum() != 0) (if (e.includesVat) " (" + t.withVat("").trim() + ")" else "") else ""
                            CostType.VARIABLE -> t.percentOfRevenue(f.percent(e.percentOfRevenue))
                        }
                        val monthly = Calculator.monthlyCost(e, registered, s.expectedMonthlyRevenue)
                        listOf(
                            e.name + if (!e.included) " (" + t.excluded.lowercase() + ")" else "",
                            e.categoryId?.let(names::get) ?: t.uncategorized,
                            amount,
                            if (e.included) f.money(monthly) else "-",
                        )
                    },
                alignRight = setOf(2, 3),
                headerRow = true,
            )

            w.heading(t.calculationNotes)
            w.paragraph(t.calculationNotesText, size = 9f)
            w.heading(t.disclaimerTitle)
            w.paragraph(t.disclaimer, size = 9f)
        }

    fun comparison(results: List<ScenarioResult>, today: LocalDate = LocalDate.now()): ByteArray = render { w ->
        w.header(t.comparisonReportTitle, results.joinToString(" / ") { it.scenario.name }, today)
        w.note(t.disclaimerShort)
        val widths = listOf(0.34f) + List(results.size) { 0.66f / results.size }
        val header = listOf(t.figure) + results.mapIndexed { i, r -> r.scenario.name + if (i == 0) " (" + t.baseline.lowercase() + ")" else "" }
        val rows = ComparedFigure.entries.flatMap { figure ->
            val row = Comparison.row(results, figure)
            val values = listOf(t.figure(figure)) + row.values.map { it?.let(f::money) ?: t.notReachable }
            val diffs = listOf("   " + t.difference.lowercase()) + row.differences.map { it?.let(f::moneyDifference) ?: "" }
            listOf(values, diffs)
        }
        w.table(widths, listOf(header) + rows, alignRight = (1..results.size).toSet(), headerRow = true, zebraPairs = true)
        Comparison.mostProfitable(results)?.let { w.paragraph(t.mostProfitable(it.scenario.name), size = 10f) }
        Comparison.lowestBreakEven(results)?.let { w.paragraph(t.lowestBreakEven(it.scenario.name), size = 10f) }
        w.heading(t.calculationNotes)
        w.paragraph(t.calculationNotesText, size = 9f)
        w.heading(t.disclaimerTitle)
        w.paragraph(t.disclaimer, size = 9f)
    }

    private fun render(draw: (Writer) -> Unit): ByteArray = PDDocument().use { doc ->
        doc.documentInformation.apply {
            title = t.reportTitle
            creator = "${t.appName} $version"
            producer = "${t.appName} $version"
            author = companyName.ifBlank { null }
        }
        val writer = Writer(doc)
        draw(writer)
        writer.finish()
        ByteArrayOutputStream().also { doc.save(it) }.toByteArray()
    }

    private inner class Writer(private val doc: PDDocument) {
        private val regular = PDType1Font(Standard14Fonts.FontName.HELVETICA)
        private val bold = PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD)
        private val pageSize = PDRectangle.A4
        private val margin = 50f
        private val width = pageSize.width - 2 * margin
        private val bottom = 60f
        private val text = Color(0x1F, 0x29, 0x37)
        private val muted = Color(0x6B, 0x72, 0x80)
        private val accent = Color(0x0F, 0x76, 0x6E)
        private val rule = Color(0xE5, 0xE7, 0xEB)
        private lateinit var cs: PDPageContentStream
        private var y = 0f

        init {
            newPage()
        }

        private fun newPage() {
            if (::cs.isInitialized) cs.close()
            val page = PDPage(pageSize)
            doc.addPage(page)
            cs = PDPageContentStream(doc, page)
            y = pageSize.height - margin
        }

        private fun ensure(height: Float) {
            if (y - height < bottom) newPage()
        }

        private fun widthOf(s: String, font: PDType1Font, size: Float) = font.getStringWidth(safe(s)) / 1000f * size

        private fun draw(s: String, x: Float, yy: Float, font: PDType1Font = regular, size: Float = 10f, color: Color = text) {
            cs.beginText()
            cs.setFont(font, size)
            cs.setNonStrokingColor(color)
            cs.newLineAtOffset(x, yy)
            cs.showText(safe(s))
            cs.endText()
        }

        private fun wrap(s: String, font: PDType1Font, size: Float, maxWidth: Float): List<String> {
            val lines = mutableListOf<String>()
            for (para in s.split('\n')) {
                var line = ""
                for (word in para.split(' ')) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (widthOf(candidate, font, size) <= maxWidth || line.isEmpty()) {
                        line = candidate
                    } else {
                        lines += line
                        line = word
                    }
                }
                lines += line
            }
            return lines
        }

        fun header(title: String, subtitle: String, today: LocalDate) {
            if (companyName.isNotBlank()) {
                draw(companyName, margin, y - 9f, size = 9f, color = muted)
                y -= 16f
            }
            draw(title, margin, y - 20f, bold, 20f, accent)
            y -= 30f
            for (line in wrap(subtitle, bold, 13f, width)) {
                draw(line, margin, y - 13f, bold, 13f)
                y -= 17f
            }
            draw(t.generatedOn(f.date(today)), margin, y - 9f, size = 9f, color = muted)
            y -= 20f
        }

        fun heading(s: String) {
            ensure(44f)
            y -= 12f
            draw(s, margin, y - 12f, bold, 12f, accent)
            y -= 16f
            cs.setStrokingColor(rule)
            cs.moveTo(margin, y)
            cs.lineTo(margin + width, y)
            cs.stroke()
            y -= 6f
        }

        fun paragraph(s: String, size: Float = 10f) {
            for (line in wrap(s, regular, size, width)) {
                ensure(size + 4f)
                draw(line, margin, y - size, size = size)
                y -= size + 4f
            }
            y -= 4f
        }

        fun note(s: String) {
            val lines = wrap(s, regular, 9f, width - 16f)
            val h = lines.size * 13f + 10f
            ensure(h)
            cs.setNonStrokingColor(Color(0xF0, 0xFD, 0xFA))
            cs.addRect(margin, y - h, width, h)
            cs.fill()
            var yy = y - 15f
            for (line in lines) {
                draw(line, margin + 8f, yy, size = 9f, color = accent)
                yy -= 13f
            }
            y -= h + 6f
        }

        fun table(
            widths: List<Float>,
            rows: List<List<String>>,
            alignRight: Set<Int> = emptySet(),
            headerRow: Boolean = false,
            zebraPairs: Boolean = false,
        ) {
            val size = 9.5f
            val pad = 4f
            rows.forEachIndexed { r, cells ->
                val isHeader = headerRow && r == 0
                val font = if (isHeader) bold else regular
                val wrapped = cells.mapIndexed { i, c -> wrap(c, font, size, widths[i] * width - 2 * pad) }
                val h = wrapped.maxOf { it.size } * (size + 3f) + 2 * pad
                ensure(h)
                val shaded = if (zebraPairs) !isHeader && ((r - 1) / 2) % 2 == 1 else !isHeader && r % 2 == 1
                if (isHeader || shaded) {
                    cs.setNonStrokingColor(if (isHeader) Color(0xF3, 0xF4, 0xF6) else Color(0xF9, 0xFA, 0xFB))
                    cs.addRect(margin, y - h, width, h)
                    cs.fill()
                }
                var x = margin
                wrapped.forEachIndexed { i, lines ->
                    val colWidth = widths[i] * width
                    var yy = y - pad - size
                    for (line in lines) {
                        val lx = if (i in alignRight) x + colWidth - pad - widthOf(line, font, size) else x + pad
                        draw(line, lx, yy, font, size, if (zebraPairs && r % 2 == 0 && r > 0) muted else text)
                        yy -= size + 3f
                    }
                    x += colWidth
                }
                y -= h
            }
            y -= 6f
        }

        fun barRow(label: String, fraction: Float, color: Color, value: String, share: String) {
            val h = 18f
            ensure(h)
            val labelWidth = width * 0.3f
            val barMax = width * 0.38f
            draw(label, margin, y - 12f, size = 9.5f)
            cs.setNonStrokingColor(color)
            cs.addRect(margin + labelWidth, y - 13f, maxOf(barMax * fraction, 1f), 10f)
            cs.fill()
            val valueText = "$value  $share"
            draw(valueText, margin + width - widthOf(valueText, regular, 9.5f), y - 12f, size = 9.5f)
            y -= h
        }

        fun monthChart(labels: List<String>, values: List<BigDecimal>) {
            val h = 120f
            ensure(h + 20f)
            val max = values.maxOrNull()?.takeIf { it.signum() > 0 } ?: BigDecimal.ONE
            val slot = width / labels.size
            val chartTop = y - 14f
            val chartBottom = y - h
            draw(f.moneyShort(max), margin, chartTop + 2f, size = 7.5f, color = muted)
            labels.forEachIndexed { i, label ->
                val ratio = values[i].divide(max, MathContext.DECIMAL64).toFloat()
                val barH = (chartTop - chartBottom - 6f) * ratio
                cs.setNonStrokingColor(accent)
                cs.addRect(margin + i * slot + slot * 0.2f, chartBottom, slot * 0.6f, barH)
                cs.fill()
                val lw = widthOf(label, regular, 8f)
                draw(label, margin + i * slot + (slot - lw) / 2, chartBottom - 11f, size = 8f, color = muted)
            }
            y = chartBottom - 22f
        }

        fun finish() {
            cs.close()
            val pages = doc.numberOfPages
            for (i in 0 until pages) {
                PDPageContentStream(doc, doc.getPage(i), PDPageContentStream.AppendMode.APPEND, true).use { footer ->
                    cs = footer
                    draw("${t.appName} $version", margin, 30f, size = 8f, color = muted)
                    val label = t.pageOf(i + 1, pages)
                    draw(label, margin + width - widthOf(label, regular, 8f), 30f, size = 8f, color = muted)
                }
            }
        }
    }

    companion object {
        /** Replaces characters that WinAnsi (and therefore the standard fonts) cannot encode. */
        fun safe(s: String): String = buildString {
            for (ch in s) {
                when {
                    ch == '\u00A0' || ch == '\u202F' || ch == '\u2009' -> append(' ')
                    ch == '\u2212' -> append('-')
                    ch == '\t' || ch == '\r' || ch == '\n' -> append(' ')
                    ch.code < 32 -> {}
                    ch.code < 256 || ch in "€–—‘’‚“”„…•™Šš ŽžŒœŸƒˆ˜†‡‰‹›" -> append(ch)
                    else -> append('?')
                }
            }
        }
    }
}
