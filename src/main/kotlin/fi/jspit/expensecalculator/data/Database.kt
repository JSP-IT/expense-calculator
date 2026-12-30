package fi.jspit.expensecalculator.data

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.sql.Connection
import java.sql.DriverManager

/**
 * One SQLite file holds all data. Schema changes are numbered SQL files in `resources/db`, applied in order at
 * start-up, each in its own transaction, and recorded in `schema_migrations`.
 */
class Database private constructor(val connection: Connection, val path: Path?) : AutoCloseable {
    companion object {
        val MIGRATIONS = listOf("001_initial.sql", "002_unit_costs.sql")

        /** Opens (and creates) the database file. The file is readable only by the current user where supported. */
        fun open(path: Path): Database {
            Files.createDirectories(path.toAbsolutePath().parent)
            val isNew = !Files.exists(path)
            val db = Database(DriverManager.getConnection("jdbc:sqlite:${path.toAbsolutePath()}"), path)
            if (isNew) restrictPermissions(path)
            db.configure(wal = true)
            db.migrate()
            return db
        }

        /** An in-memory database for tests. */
        fun inMemory(): Database {
            val db = Database(DriverManager.getConnection("jdbc:sqlite::memory:"), null)
            db.configure(wal = false)
            db.migrate()
            return db
        }

        private fun restrictPermissions(path: Path) {
            try {
                Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"))
            } catch (_: UnsupportedOperationException) {
                // Windows has no POSIX permissions; the file is in the user's own profile folder.
            }
        }
    }

    private fun configure(wal: Boolean) {
        connection.createStatement().use { s ->
            s.execute("PRAGMA foreign_keys = ON")
            s.execute("PRAGMA busy_timeout = 5000")
            if (wal) s.execute("PRAGMA journal_mode = WAL")
        }
    }

    private fun migrate() {
        connection.createStatement().use {
            it.execute("CREATE TABLE IF NOT EXISTS schema_migrations (version TEXT PRIMARY KEY, applied_at TEXT NOT NULL)")
        }
        val applied = connection.createStatement().use { s ->
            s.executeQuery("SELECT version FROM schema_migrations").use { rs ->
                buildSet { while (rs.next()) add(rs.getString(1)) }
            }
        }
        for (name in MIGRATIONS.filterNot { it in applied }) {
            val sql = Database::class.java.getResource("/db/$name")?.readText()
                ?: error("Migration $name is missing")
            transaction {
                connection.createStatement().use { s ->
                    for (statement in splitStatements(sql)) s.executeUpdate(statement)
                }
                connection.prepareStatement("INSERT INTO schema_migrations (version, applied_at) VALUES (?, datetime('now'))").use {
                    it.setString(1, name)
                    it.executeUpdate()
                }
            }
        }
    }

    /** Runs [block] in a transaction; rolls back if it throws. */
    fun <T> transaction(block: () -> T): T {
        val previous = connection.autoCommit
        connection.autoCommit = false
        try {
            val result = block()
            connection.commit()
            return result
        } catch (e: Throwable) {
            connection.rollback()
            throw e
        } finally {
            connection.autoCommit = previous
        }
    }

    override fun close() = connection.close()
}

/** Splits a migration into statements, ignoring `--` comments. Migrations contain no semicolons inside strings. */
internal fun splitStatements(sql: String): List<String> =
    sql.lineSequence()
        .map { line -> line.substringBefore("--") }
        .joinToString("\n")
        .split(';')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
