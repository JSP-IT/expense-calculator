package fi.jspit.expensecalculator.data

import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.CostUnitKind
import fi.jspit.expensecalculator.domain.Expense
import fi.jspit.expensecalculator.domain.Period
import fi.jspit.expensecalculator.domain.Scenario
import fi.jspit.expensecalculator.domain.UnitCost
import fi.jspit.expensecalculator.i18n.Language
import java.math.BigDecimal

/**
 * Example data: a small café with three scenarios (the current year, a second employee and bigger premises).
 * The figures are invented for demonstration.
 */
object SampleData {
    private class Line(
        val en: String,
        val fi: String,
        val category: Int,
        val amount: String = "0",
        val period: Period = Period.MONTHLY,
        val month: Int = 1,
        val vat: String = "25.5",
        val percent: String? = null,
        val notesEn: String = "",
        val notesFi: String = "",
    )

    private val categoryNames = listOf(
        "Premises" to "Toimitilat",
        "Personnel" to "Henkilöstö",
        "Materials" to "Raaka-aineet",
        "Services" to "Palvelut",
        "Marketing" to "Markkinointi",
        "Insurance and fees" to "Vakuutukset ja maksut",
    )

    private val base = listOf(
        Line("Rent", "Vuokra", 0, "2400"),
        Line("Electricity and water", "Sähkö ja vesi", 0, "380"),
        Line("Cleaning", "Siivous", 3, "320"),
        Line("Entrepreneur's salary", "Yrittäjän palkka", 1, "3200", vat = "0", notesEn = "Gross salary paid to the owner.", notesFi = "Yrittäjälle maksettava bruttopalkka."),
        Line("Entrepreneur's pension (YEL)", "Yrittäjän eläkevakuutus (YEL)", 1, "640", vat = "0"),
        Line("Part-time employee", "Osa-aikainen työntekijä", 1, "1900", vat = "0"),
        Line("Employer contributions", "Työnantajamaksut", 1, "390", vat = "0", notesEn = "About 20 % of the employee's salary.", notesFi = "Noin 20 % työntekijän palkasta."),
        Line("Accounting", "Kirjanpito", 3, "420"),
        Line("Cash register and payment terminal", "Kassajärjestelmä ja maksupääte", 3, "89"),
        Line("Phone and internet", "Puhelin ja internet", 3, "65"),
        Line("Social media advertising", "Somemainonta", 4, "450", Period.QUARTERLY, month = 2),
        Line("Business insurance", "Yritysvakuutus", 5, "1450", Period.ANNUAL, month = 1, vat = "0"),
        Line("Equipment maintenance", "Laitteiden huolto", 3, "900", Period.ANNUAL, month = 8),
        Line("Bank fees", "Pankkikulut", 5, "35", vat = "0"),
        Line("Coffee, food and ingredients", "Kahvi, ruoka ja raaka-aineet", 2, percent = "31"),
        Line("Packaging", "Pakkaukset", 2, percent = "2.5"),
        Line("Card payment fees", "Korttimaksujen kulut", 5, percent = "1.2", vat = "0"),
    )

    /** Adds the example categories and scenarios; existing data is kept. Returns the id of the first scenario. */
    fun load(repo: Repository, language: Language): Long {
        val fi = language == Language.FI
        val categoryIds = categoryNames.mapIndexed { i, (en, fiName) -> repo.categoryByName(if (fi) fiName else en, i) }

        fun expense(l: Line) = Expense(
            name = if (fi) l.fi else l.en,
            categoryId = categoryIds[l.category],
            type = if (l.percent != null) CostType.VARIABLE else CostType.FIXED,
            amount = BigDecimal(l.amount),
            period = l.period,
            paymentMonth = l.month,
            vatRate = BigDecimal(l.vat),
            percentOfRevenue = l.percent?.let(::BigDecimal) ?: BigDecimal.ZERO,
            notes = if (fi) l.notesFi else l.notesEn,
        )

        fun scenario(nameEn: String, nameFi: String, descEn: String, descFi: String, revenue: String) = Scenario(
            name = if (fi) nameFi else nameEn,
            description = if (fi) descFi else descEn,
            expectedMonthlyRevenue = BigDecimal(revenue),
            salesVatRate = BigDecimal("13.5"),
            vatRegistered = true,
            targetMonthlyProfit = BigDecimal("1500"),
            averageSalePrice = BigDecimal("8.90"),
        )

        val baseExpenses = base.map(::expense)
        return repo.run {
            val current = saveScenario(
                scenario(
                    "Café Linden: current", "Kahvila Lehmus: nykytila",
                    "Today's costs with one part-time employee.", "Nykyiset kulut, yksi osa-aikainen työntekijä.",
                    "16500",
                ),
            )
            addExpenses(current, baseExpenses)
            // The first seven expenses are the premises and the people, which every opening hour needs.
            val saved = expenses(current).map { it.id }
            saveUnitCost(
                UnitCost(
                    scenarioId = current, name = if (fi) "Aukiolotunti" else "Opening hour",
                    unitsPerMonth = BigDecimal("230"), expenseIds = saved.take(7).toSet(),
                ),
            )
            saveUnitCost(
                UnitCost(
                    scenarioId = current, name = if (fi) "Yksi myynti" else "One sale", kind = CostUnitKind.UNIT,
                    unit = if (fi) "kpl" else "pcs", unitsPerMonth = BigDecimal("1850"), expenseIds = saved.toSet(),
                ),
            )

            val second = saveScenario(
                scenario(
                    "Café Linden: second employee", "Kahvila Lehmus: toinen työntekijä",
                    "A full-time employee for longer opening hours.", "Kokoaikainen työntekijä pidempiä aukioloaikoja varten.",
                    "20500",
                ),
            )
            addExpenses(
                second,
                baseExpenses.map {
                    when (it.name) {
                        "Part-time employee", "Osa-aikainen työntekijä" ->
                            it.copy(name = if (fi) "Kokoaikainen työntekijä" else "Full-time employee", amount = BigDecimal("2950"))
                        "Employer contributions", "Työnantajamaksut" -> it.copy(amount = BigDecimal("605"))
                        "Electricity and water", "Sähkö ja vesi" -> it.copy(amount = BigDecimal("440"))
                        else -> it
                    }
                },
            )

            val bigger = saveScenario(
                scenario(
                    "Café Linden: bigger premises", "Kahvila Lehmus: isommat tilat",
                    "Moving to a corner location with 40 seats and a terrace.", "Muutto kulmapaikkaan, 40 asiakaspaikkaa ja terassi.",
                    "23000",
                ),
            )
            addExpenses(
                bigger,
                baseExpenses.map {
                    when (it.name) {
                        "Rent", "Vuokra" -> it.copy(amount = BigDecimal("3900"))
                        "Electricity and water", "Sähkö ja vesi" -> it.copy(amount = BigDecimal("560"))
                        "Cleaning", "Siivous" -> it.copy(amount = BigDecimal("480"))
                        else -> it
                    }
                } + expense(Line("Renovation loan interest", "Remonttilainan korot", 5, "180", vat = "0")),
            )
            current
        }
    }
}
