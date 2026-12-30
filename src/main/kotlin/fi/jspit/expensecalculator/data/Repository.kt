package fi.jspit.expensecalculator.data

import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.CostUnitKind
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCost
import fi.jspit.expensecalculator.i18n.Language
import java.math.BigDecimal
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException
import java.sql.Types
import java.time.Clock
import java.time.Instant
import java.util.UUID

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val language: Language,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val companyName: String = "",
    /** VAT rates offered in the expense editor, in percent. */
    val vatRates: List<BigDecimal> = DEFAULT_VAT_RATES,
) {
    companion object {
        /** Finnish VAT rates in 2026: general 25.5 %, reduced 13.5 % and 10 %, and 0 %. Configurable. */
        val DEFAULT_VAT_RATES = listOf("25.5", "13.5", "10", "0").map(::BigDecimal)
    }
}

class DuplicateNameException(message: String) : RuntimeException(message)

/** All reads and writes. Every statement uses bound parameters. */
class Repository(private val db: Database, private val clock: Clock = Clock.systemUTC()) {
    private val c get() = db.connection

    private fun now() = Instant.now(clock).toString()

    private inline fun <T> query(sql: String, bind: PreparedStatement.() -> Unit = {}, map: (ResultSet) -> T): List<T> =
        c.prepareStatement(sql).use { ps ->
            ps.bind()
            ps.executeQuery().use { rs -> buildList { while (rs.next()) add(map(rs)) } }
        }

    private inline fun update(sql: String, bind: PreparedStatement.() -> Unit): Int =
        c.prepareStatement(sql).use { ps ->
            ps.bind()
            ps.executeUpdate()
        }

    private inline fun insert(sql: String, bind: PreparedStatement.() -> Unit): Long =
        c.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS).use { ps ->
            ps.bind()
            ps.executeUpdate()
            ps.generatedKeys.use { rs -> rs.next(); rs.getLong(1) }
        }

    // ---- Settings ---------------------------------------------------------------------------------------------

    fun settings(): AppSettings {
        val map = query("SELECT key, value FROM settings") { it.getString(1) to it.getString(2) }.toMap()
        return AppSettings(
            language = map["language"]?.let(Language::of) ?: Language.system(),
            theme = map["theme"]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } } ?: ThemeMode.SYSTEM,
            companyName = map["companyName"] ?: "",
            vatRates = map["vatRates"]?.split(';')?.mapNotNull { it.trim().toBigDecimalOrNull() }?.takeIf { it.isNotEmpty() }
                ?: AppSettings.DEFAULT_VAT_RATES,
        )
    }

    fun saveSettings(settings: AppSettings) = db.transaction {
        fun put(key: String, value: String) = update("INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)") {
            setString(1, key)
            setString(2, value)
        }
        put("language", settings.language.code)
        put("theme", settings.theme.name)
        put("companyName", settings.companyName.trim().take(Limits.MAX_NAME))
        put("vatRates", settings.vatRates.joinToString(";") { it.stripTrailingZeros().toPlainString() })
    }

    // ---- Categories -------------------------------------------------------------------------------------------

    fun categories(): List<Category> =
        query("SELECT id, name, color FROM categories ORDER BY name COLLATE NOCASE") {
            Category(it.getLong(1), it.getString(2), it.getInt(3))
        }

    /** Creates or renames a category. Names are unique regardless of case. */
    fun saveCategory(name: String, color: Int, id: Long? = null): Long {
        val clean = name.trim().take(Limits.MAX_NAME)
        require(clean.isNotEmpty()) { "Category name is required" }
        try {
            return if (id == null) {
                insert("INSERT INTO categories (name, color) VALUES (?, ?)") {
                    setString(1, clean)
                    setInt(2, color)
                }
            } else {
                update("UPDATE categories SET name = ?, color = ? WHERE id = ?") {
                    setString(1, clean)
                    setInt(2, color)
                    setLong(3, id)
                }
                id
            }
        } catch (e: SQLException) {
            if (e.message?.contains("UNIQUE") == true) throw DuplicateNameException(clean)
            throw e
        }
    }

    /** Finds a category by name (case-insensitive) or creates it. */
    fun categoryByName(name: String, color: Int = 0): Long =
        query("SELECT id FROM categories WHERE name = ? COLLATE NOCASE", { setString(1, name.trim()) }) { it.getLong(1) }
            .firstOrNull() ?: saveCategory(name, color)

    /** Deletes a category; its expenses become uncategorized. */
    fun deleteCategory(id: Long) {
        update("DELETE FROM categories WHERE id = ?") { setLong(1, id) }
    }

    fun categoryUsage(): Map<Long, Int> =
        query("SELECT category_id, COUNT(*) FROM expenses WHERE category_id IS NOT NULL GROUP BY category_id") {
            it.getLong(1) to it.getInt(2)
        }.toMap()

    // ---- Scenarios --------------------------------------------------------------------------------------------

    private fun scenario(rs: ResultSet) = Scenario(
        id = rs.getLong("id"),
        name = rs.getString("name"),
        description = rs.getString("description"),
        expectedMonthlyRevenue = BigDecimal(rs.getString("expected_monthly_revenue")),
        salesVatRate = BigDecimal(rs.getString("sales_vat_rate")),
        vatRegistered = rs.getInt("vat_registered") == 1,
        targetMonthlyProfit = BigDecimal(rs.getString("target_monthly_profit")),
        averageSalePrice = rs.getString("average_sale_price")?.let(::BigDecimal),
        createdAt = rs.getString("created_at"),
        updatedAt = rs.getString("updated_at"),
    )

    fun scenarios(): List<Scenario> = query("SELECT * FROM scenarios ORDER BY created_at, id", map = ::scenario)

    fun scenario(id: Long): Scenario? = query("SELECT * FROM scenarios WHERE id = ?", { setLong(1, id) }, ::scenario).firstOrNull()

    /** Creates a scenario (id 0) or updates an existing one; returns its id. */
    fun saveScenario(s: Scenario): Long {
        val ts = now()
        fun PreparedStatement.bindFields() {
            setString(1, s.name.trim().take(Limits.MAX_NAME))
            setString(2, s.description.trim().take(Limits.MAX_DESCRIPTION))
            setString(3, s.expectedMonthlyRevenue.toPlainString())
            setString(4, s.salesVatRate.toPlainString())
            setInt(5, if (s.vatRegistered) 1 else 0)
            setString(6, s.targetMonthlyProfit.toPlainString())
            if (s.averageSalePrice == null) setNull(7, Types.VARCHAR) else setString(7, s.averageSalePrice.toPlainString())
            setString(8, ts)
        }
        return if (s.id == 0L) {
            insert(
                """INSERT INTO scenarios (name, description, expected_monthly_revenue, sales_vat_rate, vat_registered,
                   target_monthly_profit, average_sale_price, updated_at, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            ) {
                bindFields()
                setString(9, ts)
            }
        } else {
            update(
                """UPDATE scenarios SET name = ?, description = ?, expected_monthly_revenue = ?, sales_vat_rate = ?,
                   vat_registered = ?, target_monthly_profit = ?, average_sale_price = ?, updated_at = ? WHERE id = ?""",
            ) {
                bindFields()
                setLong(9, s.id)
            }
            s.id
        }
    }

    /** Copies a scenario with all its expenses and unit costs under a new name. The copied costs get ids of their own. */
    fun duplicateScenario(id: Long, newName: String): Long = db.transaction {
        val original = scenario(id) ?: error("Scenario $id not found")
        val copy = saveScenario(original.copy(id = 0, name = newName))
        val copies = expenses(id).associate { it.id to saveExpense(it.copy(id = 0, scenarioId = copy)) }
        unitCosts(id).forEach { cost ->
            writeUnitCost(cost.copy(id = 0, uid = "", scenarioId = copy, expenseIds = cost.expenseIds.map(copies::getValue).toSet()))
        }
        copy
    }

    fun deleteScenario(id: Long) {
        update("DELETE FROM scenarios WHERE id = ?") { setLong(1, id) }
    }

    private fun touch(scenarioId: Long) = update("UPDATE scenarios SET updated_at = ? WHERE id = ?") {
        setString(1, now())
        setLong(2, scenarioId)
    }

    // ---- Expenses ---------------------------------------------------------------------------------------------

    private fun expense(rs: ResultSet) = Expense(
        id = rs.getLong("id"),
        scenarioId = rs.getLong("scenario_id"),
        categoryId = rs.getLong("category_id").takeUnless { rs.wasNull() },
        name = rs.getString("name"),
        type = CostType.valueOf(rs.getString("type")),
        amount = BigDecimal(rs.getString("amount")),
        period = Period.valueOf(rs.getString("period")),
        paymentMonth = rs.getInt("payment_month"),
        vatRate = BigDecimal(rs.getString("vat_rate")),
        includesVat = rs.getInt("includes_vat") == 1,
        percentOfRevenue = BigDecimal(rs.getString("percent_of_revenue")),
        included = rs.getInt("included") == 1,
        notes = rs.getString("notes"),
        position = rs.getInt("position"),
    )

    fun expenses(scenarioId: Long): List<Expense> =
        query("SELECT * FROM expenses WHERE scenario_id = ? ORDER BY position, id", { setLong(1, scenarioId) }, ::expense)

    /** Creates (id 0, added last) or updates an expense; returns its id. */
    fun saveExpense(e: Expense): Long {
        validate(e)
        fun PreparedStatement.bindFields() {
            if (e.categoryId == null) setNull(1, Types.INTEGER) else setLong(1, e.categoryId)
            setString(2, e.name.trim())
            setString(3, e.type.name)
            setString(4, e.amount.toPlainString())
            setString(5, e.period.name)
            setInt(6, e.paymentMonth)
            setString(7, e.vatRate.toPlainString())
            setInt(8, if (e.includesVat) 1 else 0)
            setString(9, e.percentOfRevenue.toPlainString())
            setInt(10, if (e.included) 1 else 0)
            setString(11, e.notes.trim())
        }
        val id = if (e.id == 0L) {
            val position = query("SELECT COALESCE(MAX(position) + 1, 0) FROM expenses WHERE scenario_id = ?", { setLong(1, e.scenarioId) }) {
                it.getInt(1)
            }.first()
            insert(
                """INSERT INTO expenses (category_id, name, type, amount, period, payment_month, vat_rate, includes_vat,
                   percent_of_revenue, included, notes, scenario_id, position) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            ) {
                bindFields()
                setLong(12, e.scenarioId)
                setInt(13, position)
            }
        } else {
            update(
                """UPDATE expenses SET category_id = ?, name = ?, type = ?, amount = ?, period = ?, payment_month = ?,
                   vat_rate = ?, includes_vat = ?, percent_of_revenue = ?, included = ?, notes = ? WHERE id = ?""",
            ) {
                bindFields()
                setLong(12, e.id)
            }
            e.id
        }
        touch(e.scenarioId)
        return id
    }

    /** Adds several expenses at once; nothing is saved if one of them is invalid. */
    fun addExpenses(scenarioId: Long, expenses: List<Expense>) = db.transaction {
        expenses.forEach { saveExpense(it.copy(id = 0, scenarioId = scenarioId)) }
    }

    /** Saves imported expenses with their category names: id 0 is new, and a missing category keeps the expense's own. */
    fun importExpenses(scenarioId: Long, rows: List<Pair<Expense, String?>>) = db.transaction {
        rows.forEachIndexed { i, (expense, category) ->
            val categoryId = category?.let { categoryByName(it, i % 8) } ?: expense.categoryId
            saveExpense(expense.copy(scenarioId = scenarioId, categoryId = categoryId))
        }
    }

    fun setIncluded(id: Long, included: Boolean) {
        update("UPDATE expenses SET included = ? WHERE id = ?") {
            setInt(1, if (included) 1 else 0)
            setLong(2, id)
        }
    }

    fun deleteExpense(id: Long) {
        update("DELETE FROM expenses WHERE id = ?") { setLong(1, id) }
    }

    // ---- Unit costs -------------------------------------------------------------------------------------------

    fun unitCosts(scenarioId: Long): List<UnitCost> {
        val expenses = query(
            """SELECT e.unit_cost_id, e.expense_id FROM unit_cost_expenses e JOIN unit_costs u ON u.id = e.unit_cost_id
               WHERE u.scenario_id = ?""",
            { setLong(1, scenarioId) },
        ) { it.getLong(1) to it.getLong(2) }.groupBy({ it.first }, { it.second })
        return query("SELECT * FROM unit_costs WHERE scenario_id = ? ORDER BY id", { setLong(1, scenarioId) }) { rs ->
            val id = rs.getLong("id")
            UnitCost(
                id = id,
                uid = rs.getString("uid"),
                scenarioId = scenarioId,
                name = rs.getString("name"),
                kind = CostUnitKind.valueOf(rs.getString("kind")),
                unit = rs.getString("unit"),
                unitsPerMonth = BigDecimal(rs.getString("units_per_month")),
                expenseIds = expenses[id].orEmpty().toSet(),
            )
        }
    }

    /** Creates (id 0) or updates a unit cost; returns its id. The uid of a saved cost never changes. */
    fun saveUnitCost(u: UnitCost): Long = db.transaction { writeUnitCost(u) }

    /** [saveUnitCost] inside the caller's transaction. */
    private fun writeUnitCost(u: UnitCost): Long {
        val name = u.name.trim()
        val unit = if (u.kind == CostUnitKind.HOUR) UnitCost.HOUR_UNIT else u.unit.trim()
        require(name.isNotEmpty() && name.length <= Limits.MAX_NAME) { "Invalid name" }
        require(unit.isNotEmpty() && unit.length <= Limits.MAX_UNIT) { "Invalid unit" }
        require(u.unitsPerMonth.signum() > 0 && u.unitsPerMonth <= Limits.MAX_UNITS) { "Invalid number of units" }
        require(u.expenseIds.size <= Limits.MAX_UNIT_COST_EXPENSES) { "Too many expenses" }
        fun PreparedStatement.bindFields() {
            setString(1, name)
            setString(2, u.kind.name)
            setString(3, unit)
            setString(4, u.unitsPerMonth.toPlainString())
        }
        val id = if (u.id == 0L) {
            insert("INSERT INTO unit_costs (name, kind, unit, units_per_month, uid, scenario_id) VALUES (?, ?, ?, ?, ?, ?)") {
                bindFields()
                setString(5, u.uid.ifEmpty { UUID.randomUUID().toString() })
                setLong(6, u.scenarioId)
            }
        } else {
            update("UPDATE unit_costs SET name = ?, kind = ?, unit = ?, units_per_month = ? WHERE id = ?") {
                bindFields()
                setLong(5, u.id)
            }
            update("DELETE FROM unit_cost_expenses WHERE unit_cost_id = ?") { setLong(1, u.id) }
            u.id
        }
        for (expense in u.expenseIds) {
            // Only expenses of the same scenario.
            update("INSERT INTO unit_cost_expenses (unit_cost_id, expense_id) SELECT ?, id FROM expenses WHERE id = ? AND scenario_id = ?") {
                setLong(1, id)
                setLong(2, expense)
                setLong(3, u.scenarioId)
            }
        }
        return id
    }

    fun deleteUnitCost(id: Long) {
        update("DELETE FROM unit_costs WHERE id = ?") { setLong(1, id) }
    }

    /** Last line of defence; the editor and the CSV import validate first and report errors to the user. */
    private fun validate(e: Expense) {
        require(e.name.isNotBlank() && e.name.trim().length <= Limits.MAX_NAME) { "Invalid name" }
        require(e.notes.length <= Limits.MAX_NOTES) { "Notes too long" }
        require(e.amount.signum() >= 0 && e.amount <= Limits.MAX_AMOUNT) { "Invalid amount" }
        require(e.vatRate.signum() >= 0 && e.vatRate <= Limits.MAX_PERCENT) { "Invalid VAT rate" }
        require(e.percentOfRevenue.signum() >= 0 && e.percentOfRevenue <= Limits.MAX_PERCENT) { "Invalid percentage" }
        require(e.paymentMonth in 1..12) { "Invalid payment month" }
    }
}
