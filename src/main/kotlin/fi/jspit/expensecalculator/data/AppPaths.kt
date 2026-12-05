package fi.jspit.expensecalculator.data

import java.nio.file.Path

/**
 * Where the database file lives. Override with the `EXPENSE_CALCULATOR_DATA_DIR` environment variable or the
 * `expensecalculator.dataDir` system property (for example to keep the data on an encrypted or synced drive).
 *
 * - Windows: `%APPDATA%\JSP-IT\ExpenseCalculator`
 * - macOS: `~/Library/Application Support/ExpenseCalculator`
 * - Linux: `$XDG_DATA_HOME/expense-calculator` (default `~/.local/share/expense-calculator`)
 */
object AppPaths {
    const val DATABASE_FILE = "expense-calculator.db"

    fun dataDir(
        env: Map<String, String> = System.getenv(),
        props: (String) -> String? = System::getProperty,
    ): Path {
        props("expensecalculator.dataDir")?.takeIf { it.isNotBlank() }?.let { return Path.of(it) }
        env["EXPENSE_CALCULATOR_DATA_DIR"]?.takeIf { it.isNotBlank() }?.let { return Path.of(it) }
        val home = Path.of(props("user.home") ?: ".")
        val os = (props("os.name") ?: "").lowercase()
        return when {
            os.startsWith("windows") ->
                (env["APPDATA"]?.let(Path::of) ?: home.resolve("AppData").resolve("Roaming")).resolve("JSP-IT").resolve("ExpenseCalculator")
            os.startsWith("mac") -> home.resolve("Library").resolve("Application Support").resolve("ExpenseCalculator")
            else -> (env["XDG_DATA_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of) ?: home.resolve(".local").resolve("share"))
                .resolve("expense-calculator")
        }
    }

    fun databaseFile(): Path = dataDir().resolve(DATABASE_FILE)
}
