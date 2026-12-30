package fi.jspit.expensecalculator.io

import fi.jspit.expensecalculator.domain.Category
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period

/** What to do with the rows whose name the scenario already has. New rows are always added. */
enum class ExistingRows { KEEP, UPDATE, ADD }

/**
 * An expense of the file next to the one of the scenario that has the same name, or null for a new one. [merged] is the
 * expense as it would be after an update, and [changes] the columns that would change.
 */
data class ImportRow(val row: Csv.Row, val existing: Expense?, val merged: Expense, val changes: List<Csv.Column>) {
    val isNew get() = existing == null
}

/**
 * What an import would do to a scenario, for the preview. Expenses are matched by name in any case, as Cashflow Planner
 * does with the same file. When a name is there several times, the first ones are matched to each other, and so on.
 */
data class ExpenseImport(val rows: List<ImportRow>) {
    val new = rows.filter { it.isNew }
    val existing = rows.filterNot { it.isNew }
    val changed = existing.filter { it.changes.isNotEmpty() }

    /** The expenses to save with their category names: id 0 is a new one, and a missing category name keeps the category. */
    fun toSave(choice: ExistingRows): List<Pair<Expense, String?>> = when (choice) {
        ExistingRows.KEEP -> new.map { it.row.expense to it.row.categoryName }
        ExistingRows.UPDATE -> rows.filter { it.isNew || it.changes.isNotEmpty() }.map { it.merged to it.row.categoryName }
        ExistingRows.ADD -> rows.map { it.row.expense to it.row.categoryName }
    }

    companion object {
        fun plan(file: Csv.ImportResult, expenses: List<Expense>, categories: List<Category>): ExpenseImport {
            val waiting = expenses.groupByTo(mutableMapOf()) { key(it.name) }
            val names = categories.associate { it.id to it.name }
            return ExpenseImport(
                file.rows.map { row ->
                    when (val existing = waiting[key(row.expense.name)]?.removeFirstOrNull()) {
                        null -> ImportRow(row, null, row.expense, emptyList())
                        else -> {
                            val merged = merge(existing, row, file.columns)
                            ImportRow(row, existing, merged, changes(existing, merged, existing.categoryId?.let(names::get), row.categoryName))
                        }
                    }
                },
            )
        }

        private fun key(name: String) = name.trim().lowercase()

        /** The file decides what it has; a column that it does not have, and empty notes, keep the expense's own. */
        private fun merge(old: Expense, row: Csv.Row, columns: Set<Csv.Column>): Expense {
            val new = row.expense
            return new.copy(
                id = old.id,
                scenarioId = old.scenarioId,
                categoryId = old.categoryId,
                position = old.position,
                period = if (Csv.Column.PERIOD in columns) new.period else old.period,
                paymentMonth = if (Csv.Column.PAYMENT_MONTH in columns) new.paymentMonth else old.paymentMonth,
                vatRate = if (Csv.Column.VAT_RATE in columns) new.vatRate else old.vatRate,
                includesVat = if (Csv.Column.INCLUDES_VAT in columns) new.includesVat else old.includesVat,
                included = if (Csv.Column.INCLUDED in columns) new.included else old.included,
                notes = new.notes.ifEmpty { old.notes },
            )
        }

        private fun changes(old: Expense, new: Expense, oldCategory: String?, newCategory: String?) = buildList {
            if (old.name.trim() != new.name) add(Csv.Column.NAME)
            if (newCategory != null && !newCategory.equals(oldCategory, ignoreCase = true)) add(Csv.Column.CATEGORY)
            if (old.type != new.type) add(Csv.Column.TYPE)
            if (new.type == CostType.FIXED) {
                if (old.amount.compareTo(new.amount) != 0) add(Csv.Column.AMOUNT)
                if (old.period != new.period) add(Csv.Column.PERIOD)
                if (paymentMonths(old) != paymentMonths(new)) add(Csv.Column.PAYMENT_MONTH)
            } else if (old.percentOfRevenue.compareTo(new.percentOfRevenue) != 0) {
                add(Csv.Column.PERCENT)
            }
            if (old.vatRate.compareTo(new.vatRate) != 0) add(Csv.Column.VAT_RATE)
            if (old.includesVat != new.includesVat) add(Csv.Column.INCLUDES_VAT)
            if (old.included != new.included) add(Csv.Column.INCLUDED)
            if (old.notes.trim() != new.notes) add(Csv.Column.NOTES)
        }

        /** Quarterly payments in February and May are the same; the month of a monthly payment means nothing. */
        private fun paymentMonths(e: Expense) = if (e.period == Period.MONTHLY) 0 else (e.paymentMonth - 1) % e.period.months
    }
}
