package fi.jspit.expensecalculator

import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.data.SampleData
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.io.PdfReport
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PdfReportTest {
    private val repo = Repository(Database.inMemory())
    private val first = SampleData.load(repo, Language.FI)
    private val day = LocalDate.of(2026, 12, 5)

    private fun text(bytes: ByteArray): Pair<String, Int> = Loader.loadPDF(bytes).use { PDFTextStripper().getText(it) to it.numberOfPages }

    @Test
    fun `scenario summary contains the key figures, expenses and disclaimer in Finnish`() {
        val scenario = repo.scenario(first)!!
        val expenses = repo.expenses(first)
        val result = Calculator.calculate(scenario, expenses)
        val bytes = PdfReport(Language.FI, "Kahvila Lehmus Oy", "0.1.0").scenario(result, expenses, repo.categories(), day)
        assertTrue(String(bytes.copyOf(5)) == "%PDF-")
        val (content, pages) = text(bytes)
        val normalized = content.replace('\u00A0', ' ')
        assertTrue("Talouden yhteenveto" in normalized)
        assertTrue("Kahvila Lehmus Oy" in normalized)
        assertTrue("Kahvila Lehmus: nykytila" in normalized)
        assertTrue("Luotu 5.12.2026" in normalized)
        assertTrue("Kannattavuusraja kuukaudessa" in normalized)
        assertTrue("15 596,99 €" in normalized, normalized)
        assertTrue("Yrittäjän eläkevakuutus (YEL)" in normalized)
        assertTrue("ei ole" in normalized || "eivät ole" in normalized)
        assertTrue("Sivu 1 / $pages" in normalized)
    }

    @Test
    fun `comparison report lists every scenario with differences in English`() {
        val r = Repository(Database.inMemory())
        SampleData.load(r, Language.EN)
        val results = r.scenarios().map { Calculator.calculate(it, r.expenses(it.id)) }
        val (content, _) = text(PdfReport(Language.EN, "", "0.1.0").comparison(results, day))
        assertTrue("Scenario comparison" in content)
        results.forEach { assertTrue(it.scenario.name in content, it.scenario.name) }
        assertTrue("Break-even revenue / month" in content)
        assertTrue("difference" in content)
        assertTrue("Highest profit: Café Linden: bigger premises" in content)
    }

    @Test
    fun `long expense lists continue on new pages and unsupported characters do not break the file`() {
        val scenario = repo.scenario(first)!!
        val many = (1..120).map { Expense(name = "Kulu $it ☕ ✓", amount = BigDecimal(it), scenarioId = first) }
        val result = Calculator.calculate(scenario, many)
        val (content, pages) = text(PdfReport(Language.FI, "", "0.1.0").scenario(result, many, repo.categories(), day))
        assertTrue(pages >= 3, "pages: $pages")
        assertTrue("Kulu 120 ? ?" in content)
    }

    @Test
    fun `safe text keeps Finnish letters and the euro sign`() {
        assertEquals("Äö å € - 1 000", PdfReport.safe("Äö å € − 1\u00A0000"))
        assertEquals("a b ?", PdfReport.safe("a\tb ☃"))
    }
}
