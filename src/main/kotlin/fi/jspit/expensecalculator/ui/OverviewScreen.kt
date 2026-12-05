package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fi.jspit.expensecalculator.domain.Calculator
import fi.jspit.expensecalculator.domain.CostType

@Composable
fun OverviewScreen(state: AppState) {
    val t = state.strings
    val f = state.formats
    val scenario = state.selected
    val result = state.result
    var creating by remember { mutableStateOf(false) }

    if (scenario == null || result == null) {
        Welcome(state, onCreate = { creating = true })
        if (creating) ScenarioDialog(state, null) { creating = false }
        return
    }

    PageTitle(scenario.name, scenario.description.ifBlank { null })

    if (state.expenses.isEmpty()) {
        Section(null, Modifier.fillMaxWidth()) {
            Text(t.noExpensesYet, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { state.screen = Screen.EXPENSES }) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(t.addFirstExpense)
            }
        }
        return
    }

    val colors = LocalExtraColors.current
    val dark = colors.dark

    // Key figures
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        KpiCard(t.kpiMonthlyCosts, f.money(result.totalMonthly), t.kpiAnnualCosts + ": " + f.money(result.totalAnnual), Modifier.weight(1f))
        KpiCard(
            t.kpiBreakEven,
            result.breakEvenMonthly?.let(f::money) ?: t.notReachable,
            result.breakEvenMonthly?.let { be ->
                result.breakEvenSalesPerMonth?.let { t.breakEvenSales(f.count(it)) } ?: (f.money(be.multiply(java.math.BigDecimal(12))) + " " + t.perYear)
            } ?: t.noBreakEven(f.percentOfRatio(result.variableRatio)),
            Modifier.weight(1f),
        )
        KpiCard(
            t.kpiProfit,
            f.money(result.profitMonthly),
            listOfNotNull(
                t.expectedRevenue + ": " + f.money(scenario.expectedMonthlyRevenue),
                result.profitMargin?.let { t.profitMargin + " " + f.percentOfRatio(it) },
            ).joinToString(" · "),
            Modifier.weight(1f),
            valueColor = if (result.profitMonthly.signum() < 0) colors.negative else colors.positive,
        )
        KpiCard(
            t.kpiRequiredRevenue,
            result.requiredMonthlyRevenue?.let(f::money) ?: t.notReachable,
            result.requiredMonthlyRevenue?.let {
                t.kpiRequiredRevenueHint(f.money(scenario.targetMonthlyProfit)) +
                    if (scenario.vatRegistered) "\n" + t.withVat(f.money(result.requiredMonthlyRevenueWithVat!!)) else ""
            },
            Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(16.dp))

    // Break-even chart and cost distribution
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(t.breakEvenChart, Modifier.weight(1.35f), hint = t.breakEvenChartHint) {
            BreakEvenChart(
                fixedMonthly = result.fixedMonthly,
                variableRatio = result.variableRatio,
                breakEven = result.breakEvenMonthly,
                expected = scenario.expectedMonthlyRevenue,
                revenueLabel = t.revenueLine,
                costLabel = t.costLine,
                breakEvenLabel = result.breakEvenMonthly?.let(f::moneyShort),
                expectedLabel = t.expectedRevenue,
                axisMaxLabel = { f.moneyShort(it) + " " + t.perMonth },
                description = listOfNotNull(
                    t.breakEvenChart,
                    result.breakEvenMonthly?.let { t.kpiBreakEven + " " + f.money(it) },
                    t.expectedRevenue + " " + f.money(scenario.expectedMonthlyRevenue),
                ).joinToString(". "),
            )
        }
        Section(t.costsByCategory, Modifier.weight(1f)) {
            val byId = state.categories.associateBy { it.id }
            val slices = result.byCategory.map { share ->
                val category = share.categoryId?.let(byId::get)
                Slice(category?.name ?: t.uncategorized, share.monthly, categoryColor(category?.color, dark))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    slices,
                    description = t.costsByCategory + ": " + slices.joinToString("; ") { it.label + " " + f.money(it.value) },
                    centerText = f.moneyShort(result.totalMonthly),
                    centerLabel = t.perMonth,
                    size = 168.dp,
                )
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    result.byCategory.zip(slices).forEach { (share, slice) ->
                        ValueRow(slice.label, f.percentOfRatio(share.share), leading = { ColorDot(slice.color) })
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Section(t.paymentsByMonth, Modifier.weight(1.35f), hint = t.paymentsByMonthHint) {
            val profile = result.profile
            MonthBars(
                values = profile.months,
                labels = (1..12).map { f.monthName(it, short = true) },
                average = profile.average,
                averageText = t.average + " " + f.moneyShort(profile.average),
                maxText = f.moneyShort(profile.highest),
                description = t.paymentsByMonth + ": " + (1..12).joinToString("; ") { f.monthName(it) + " " + f.money(profile.months[it - 1]) },
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Text(t.lowest + ": " + f.money(profile.lowest), style = MaterialTheme.typography.bodySmall.merge(NumberStyle))
                Text(t.average + ": " + f.money(profile.average), style = MaterialTheme.typography.bodySmall.merge(NumberStyle))
                Text(t.highest + ": " + f.money(profile.highest), style = MaterialTheme.typography.bodySmall.merge(NumberStyle))
            }
        }
        Section(t.keyFigures, Modifier.weight(1f)) {
            ValueRow(t.expectedRevenue + " " + t.perMonth, f.money(scenario.expectedMonthlyRevenue))
            ValueRow(t.fixedCosts + " " + t.perMonth, f.money(result.fixedMonthly))
            ValueRow(t.variableCosts + " " + t.perMonth, f.money(result.variableMonthly))
            ValueRow(t.variableCosts, t.variableShare(f.percentOfRatio(result.variableRatio)))
            ValueRow(t.contributionMargin, f.percentOfRatio(result.contributionMarginRatio))
            result.safetyMargin?.let { ValueRow(t.safetyMargin, f.percentOfRatio(it)) }
            ValueRow(t.kpiProfit, f.money(result.profitMonthly), strong = true)
            ValueRow(t.figure(fi.jspit.expensecalculator.domain.ComparedFigure.PROFIT_ANNUAL), f.money(result.profitAnnual), strong = true)
            if (!scenario.vatRegistered) {
                Spacer(Modifier.height(6.dp))
                Tag(t.notVatRegistered, MaterialTheme.colorScheme.secondary)
            }
        }
    }
    Spacer(Modifier.height(16.dp))

    Section(t.largestExpenses, Modifier.fillMaxWidth()) {
        val byId = state.categories.associateBy { it.id }
        state.expenses.filter { it.included }
            .map { it to Calculator.monthlyCost(it, scenario.vatRegistered, scenario.expectedMonthlyRevenue) }
            .sortedByDescending { it.second }
            .take(6)
            .forEach { (e, monthly) ->
                val category = e.categoryId?.let(byId::get)
                ValueRow(
                    e.name + "  ·  " + (if (e.type == CostType.VARIABLE) t.percentOfRevenue(f.percent(e.percentOfRevenue)) else t.costType(e.type)),
                    f.money(monthly) + " " + t.perMonth,
                    leading = { ColorDot(categoryColor(category?.color, dark)) },
                )
            }
    }
    Spacer(Modifier.height(16.dp))
    Disclaimer(t.disclaimerShort)
}

@Composable
fun Disclaimer(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Welcome(state: AppState, onCreate: () -> Unit) {
    val t = state.strings
    Section(null, Modifier.fillMaxWidth().padding(top = 40.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppMark(size = 64)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(t.welcomeTitle, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text(t.welcomeText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onCreate) { Text(t.createScenario) }
            OutlinedButton(onClick = { state.loadSampleData() }) { Text(t.loadSampleData) }
        }
        Spacer(Modifier.height(16.dp))
        Disclaimer(t.disclaimerShort)
    }
}
