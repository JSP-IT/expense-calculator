package fi.jspit.expensecalculator

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import fi.jspit.expensecalculator.data.AppSettings
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.data.ThemeMode
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.i18n.Language
import fi.jspit.expensecalculator.io.Csv
import fi.jspit.expensecalculator.io.ExpenseImport
import fi.jspit.expensecalculator.ui.App
import fi.jspit.expensecalculator.ui.AppMark
import fi.jspit.expensecalculator.ui.AppState
import fi.jspit.expensecalculator.ui.AppTheme
import fi.jspit.expensecalculator.ui.ExpenseDialog
import fi.jspit.expensecalculator.ui.ImportDialog
import fi.jspit.expensecalculator.ui.Screen
import org.jetbrains.skia.EncodedImageFormat
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.math.BigDecimal
import java.nio.file.Files
import java.nio.file.Path

/**
 * Renders the README screenshots with the example data, without opening a window:
 * `./gradlew screenshots`. The English screenshots also get Finnish versions with the same example data in
 * Finnish, written into `fi/` under the same file names. Also writes the application icons into `packaging/`.
 */
fun main(args: Array<String>) {
    val out = Path.of(args.firstOrNull() ?: "docs/screenshots")
    Files.createDirectories(out)

    fun state(language: Language, theme: ThemeMode, company: String = "Kahvila Lehmus Oy"): AppState {
        val repo = Repository(Database.inMemory())
        repo.saveSettings(AppSettings(language, theme, company))
        val s = AppState(repo, Path.of(if (language == Language.FI) "C:/Users/demo/AppData/Roaming/JSP-IT/ExpenseCalculator/expense-calculator.db" else "/home/demo/.local/share/expense-calculator/expense-calculator.db"), VERSION)
        return s
    }

    fun shot(name: String, width: Int, height: Int, dir: Path = out, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width, height, Density(1f)) { content() }
        try {
            // A few frames let layout, effects and charts settle.
            var image = scene.render(0)
            for (frame in 1..6) image = scene.render(frame * 100_000_000L)
            val bytes = image.encodeToData(EncodedImageFormat.PNG)!!.bytes
            Files.write(dir.resolve("$name.png"), bytes)
            println("saved ${out.relativize(dir.resolve("$name.png"))}")
        } finally {
            scene.close()
        }
    }

    // The light-theme set, in English into docs/screenshots and in Finnish into docs/screenshots/fi.
    fun lightSet(language: Language, dir: Path) {
        Files.createDirectories(dir)
        // Welcome page of an empty installation
        val empty = state(language, ThemeMode.LIGHT)
        shot("welcome", 1440, 760, dir) { App(empty, NoFiles) }

        val s = state(language, ThemeMode.LIGHT)
        s.loadSampleData()
        s.message = null
        shot("overview", 1440, 1310, dir) { App(s, NoFiles) }
        s.screen = Screen.EXPENSES
        shot("expenses", 1440, 1060, dir) { App(s, NoFiles) }
        val insurance = s.expenses.first { it.name == if (language == Language.FI) "Yritysvakuutus" else "Business insurance" }
        shot("expense-editor", 1440, 1000, dir) {
            Box {
                App(s, NoFiles)
                AppTheme(ThemeMode.LIGHT) { ExpenseDialog(s, insurance) {} }
            }
        }
        // The preview of a CSV file with a higher rent and a new expense.
        val fi = language == Language.FI
        val file = s.expenses.take(3).mapIndexed { i, e -> if (i == 0) e.copy(amount = e.amount + BigDecimal(100)) else e } +
            Expense(name = if (fi) "Terassin vuokra" else "Terrace rent", amount = BigDecimal(180), categoryId = s.expenses[0].categoryId)
        val import = ExpenseImport.plan(Csv.import(Csv.export(file, s.categories, language), language), s.expenses, s.categories)
        shot("import-preview", 1440, 860, dir) {
            Box {
                App(s, NoFiles)
                AppTheme(ThemeMode.LIGHT) { ImportDialog(s, s.selected!!, import) {} }
            }
        }
        s.screen = Screen.UNIT_COSTS
        shot("unit-costs", 1440, 800, dir) { App(s, NoFiles) }
        s.screen = Screen.SCENARIOS
        shot("scenarios", 1440, 860, dir) { App(s, NoFiles) }
        s.screen = Screen.COMPARE
        shot("compare", 1440, 1260, dir) { App(s, NoFiles) }
    }
    lightSet(Language.EN, out)
    lightSet(Language.FI, out.resolve("fi"))

    // Finnish, dark theme
    val fi = state(Language.FI, ThemeMode.DARK)
    fi.loadSampleData()
    fi.message = null
    shot("overview-dark-fi", 1440, 1310) { App(fi, NoFiles) }
    fi.screen = Screen.EXPENSES
    shot("expenses-dark-fi", 1440, 1060) { App(fi, NoFiles) }
    fi.screen = Screen.SETTINGS
    shot("settings-dark-fi", 1440, 860) { App(fi, NoFiles) }

    writeIcons(out.parent.parent.resolve("packaging"))
}

/** Renders the app mark and writes PNG, Windows ICO and macOS ICNS icons. */
private fun writeIcons(dir: Path) {
    Files.createDirectories(dir)
    fun png(size: Int): ByteArray {
        val scene = ImageComposeScene(size, size, Density(1f)) { AppTheme(ThemeMode.LIGHT) { AppMark(size = size) } }
        try {
            scene.render(0)
            return scene.render(100_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
        } finally {
            scene.close()
        }
    }
    val p256 = png(256)
    val p512 = png(512)
    val p1024 = png(1024)
    Files.write(dir.resolve("icon.png"), p512)

    // ICO with one 256 x 256 PNG image.
    val ico = ByteArrayOutputStream()
    fun le16(v: Int) { ico.write(v and 0xFF); ico.write(v shr 8 and 0xFF) }
    fun le32(v: Int) { le16(v and 0xFFFF); le16(v ushr 16) }
    le16(0); le16(1); le16(1)
    ico.write(0); ico.write(0); ico.write(0); ico.write(0)
    le16(1); le16(32); le32(p256.size); le32(22)
    ico.write(p256)
    Files.write(dir.resolve("icon.ico"), ico.toByteArray())

    // ICNS with 256, 512 and 1024 PNG images.
    val body = ByteArrayOutputStream()
    DataOutputStream(body).use { o ->
        for ((type, data) in listOf("ic08" to p256, "ic09" to p512, "ic10" to p1024)) {
            o.writeBytes(type)
            o.writeInt(data.size + 8)
            o.write(data)
        }
    }
    val icns = ByteArrayOutputStream()
    DataOutputStream(icns).use { o ->
        o.writeBytes("icns")
        o.writeInt(body.size() + 8)
        o.write(body.toByteArray())
    }
    Files.write(dir.resolve("icon.icns"), icns.toByteArray())
    println("saved icons to $dir")
}
