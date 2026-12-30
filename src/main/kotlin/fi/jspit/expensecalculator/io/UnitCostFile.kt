package fi.jspit.expensecalculator.io

import fi.jspit.expensecalculator.domain.CostUnitKind
import fi.jspit.expensecalculator.domain.Limits
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCostResult
import fi.jspit.expensecalculator.domain.round
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Unit and hourly costs as the JSON file that Quotation Calculator imports into a draft quotation. The format and its
 * limits are defined in Quotation Calculator: https://github.com/JSP-IT/quotation-calculator/blob/main/docs/unit-cost-file.md
 * `src/test/resources/unit-costs-v1.json` is the same example file as there. Amounts are decimal strings, never JSON
 * numbers, so that no amount passes through floating point.
 */
object UnitCostFile {
    const val FORMAT = "expense-calculator-unit-costs"
    const val FORMAT_VERSION = 1
    private const val CURRENCY = "EUR"

    fun write(scenario: Scenario, costs: List<UnitCostResult>, appVersion: String, exportedAt: Instant): String {
        require(costs.isNotEmpty() && costs.size <= Limits.MAX_UNIT_COSTS) { "1 to ${Limits.MAX_UNIT_COSTS} costs" }
        require(costs.all { it.exportable }) { "A cost cannot be exported" }
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"format\": ${text(FORMAT)},\n")
        out.append("  \"formatVersion\": $FORMAT_VERSION,\n")
        out.append("  \"exportedAt\": ${text(exportedAt.truncatedTo(ChronoUnit.SECONDS).toString())},\n")
        out.append("  \"source\": {\n")
        out.append("    \"app\": \"expense-calculator\",\n")
        out.append("    \"appVersion\": ${text(appVersion)},\n")
        out.append("    \"scenario\": ${text(scenario.name)}\n")
        out.append("  },\n")
        out.append("  \"currency\": ${text(CURRENCY)},\n")
        out.append("  \"costs\": [\n")
        out.append(costs.joinToString(",\n") { cost(it, scenario) })
        out.append("\n  ]\n}\n")
        return out.toString()
    }

    private fun cost(r: UnitCostResult, scenario: Scenario): String {
        val u = r.unitCost
        val revenue = if (r.dependsOnRevenue) text(scenario.expectedMonthlyRevenue.round().toPlainString()) else "null"
        return """
            |    {
            |      "id": ${text(u.uid)},
            |      "name": ${text(u.name)},
            |      "kind": ${text(if (u.kind == CostUnitKind.HOUR) "hour" else "unit")},
            |      "unit": ${text(u.unit)},
            |      "unitCost": ${decimal(r.rounded)},
            |      "tax": {
            |        "vatIncluded": ${r.vatIncluded},
            |        "vatRatePercent": ${r.vatRate?.let(::decimal) ?: "null"}
            |      },
            |      "calculation": {
            |        "method": "monthlyCostPerUnit",
            |        "monthlyCost": ${text(r.monthlyCost.round().toPlainString())},
            |        "unitsPerMonth": ${decimal(u.unitsPerMonth)},
            |        "expectedMonthlyRevenue": $revenue,
            |        "expenses": [
            |${r.expenses.joinToString(",\n") { "          " + text(it.name) }}
            |        ]
            |      }
            |    }
        """.trimMargin()
    }

    /** A decimal string without trailing zeros: 33.3571, 140. */
    private fun decimal(value: BigDecimal): String =
        text(value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString())

    /** A JSON string. The format has no control characters: a line break of an imported name becomes a space. */
    private fun text(value: String): String {
        val clean = value.map { if (it.isISOControl()) ' ' else it }.joinToString("").trim().ifEmpty { "-" }
        return "\"" + clean.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
}
