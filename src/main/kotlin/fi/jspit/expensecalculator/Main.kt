package fi.jspit.expensecalculator

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import fi.jspit.expensecalculator.data.AppPaths
import fi.jspit.expensecalculator.data.Database
import fi.jspit.expensecalculator.data.Repository
import fi.jspit.expensecalculator.ui.App
import fi.jspit.expensecalculator.ui.AppState
import fi.jspit.expensecalculator.ui.FileDialogs
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Path

const val VERSION = "0.1.0"

/** Native file dialogs of the operating system. */
class AwtFileDialogs(private val owner: () -> Frame?) : FileDialogs {
    override fun save(title: String, suggestedName: String): Path? {
        val dialog = FileDialog(owner(), title, FileDialog.SAVE).apply { file = suggestedName }
        dialog.isVisible = true
        return dialog.file?.let { Path.of(dialog.directory, it) }
    }

    override fun open(title: String): Path? {
        val dialog = FileDialog(owner(), title, FileDialog.LOAD).apply { setFilenameFilter { _, name -> name.lowercase().endsWith(".csv") } }
        dialog.isVisible = true
        return dialog.file?.let { Path.of(dialog.directory, it) }
    }
}

fun main() {
    val file = AppPaths.databaseFile()
    val db = Database.open(file)
    Runtime.getRuntime().addShutdownHook(
        Thread {
            try {
                db.close()
            } catch (_: Exception) {
                // Closing is best effort while the JVM exits.
            }
        },
    )
    val state = AppState(Repository(db), file, VERSION)

    application {
        val windowState = rememberWindowState(size = DpSize(1360.dp, 880.dp), position = WindowPosition.PlatformDefault)
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = state.strings.appName,
        ) {
            window.minimumSize = Dimension(1024, 680)
            val dialogs = remember { AwtFileDialogs { window } }
            App(state, dialogs)
        }
    }
}
