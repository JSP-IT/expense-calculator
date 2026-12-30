package fi.jspit.expensecalculator.i18n

import fi.jspit.expensecalculator.domain.ComparedFigure
import fi.jspit.expensecalculator.domain.CostType
import fi.jspit.expensecalculator.domain.Period

/**
 * Every user-visible text. Both languages implement the same interface, so a missing translation is a compile
 * error.
 */
interface Strings {
    val appName: String
    val tagline: String

    // Navigation
    val navOverview: String
    val navExpenses: String
    val navUnitCosts: String
    val navScenarios: String
    val navCompare: String
    val navCategories: String
    val navSettings: String
    val scenario: String
    val chooseScenario: String

    // Common
    val save: String
    val cancel: String
    val delete: String
    val edit: String
    val add: String
    val close: String
    val duplicate: String
    val yes: String
    val no: String
    val none: String
    val optional: String
    val search: String
    val uncategorized: String
    val included: String
    val excluded: String
    val saved: String
    val deleted: String
    val perMonth: String
    val perYear: String
    fun withVat(amount: String): String
    fun withoutVat(amount: String): String
    fun expenseCount(n: Int): String
    fun savedTo(path: String): String
    fun failed(message: String): String

    // Welcome
    val welcomeTitle: String
    val welcomeText: String
    val createScenario: String
    val loadSampleData: String
    val sampleLoaded: String

    // Overview
    val kpiMonthlyCosts: String
    val kpiAnnualCosts: String
    val kpiBreakEven: String
    val kpiProfit: String
    val kpiRequiredRevenue: String
    fun kpiRequiredRevenueHint(profit: String): String
    fun breakEvenSales(count: String): String
    fun noBreakEven(percent: String): String
    val fixedCosts: String
    val variableCosts: String
    fun variableShare(percent: String): String
    val contributionMargin: String
    val profitMargin: String
    val safetyMargin: String
    val expectedRevenue: String
    val costsByCategory: String
    val paymentsByMonth: String
    val paymentsByMonthHint: String
    val average: String
    val highest: String
    val lowest: String
    val breakEvenChart: String
    val breakEvenChartHint: String
    val revenueLine: String
    val costLine: String
    val noExpensesYet: String
    val addFirstExpense: String
    val largestExpenses: String
    val loss: String
    val disclaimerShort: String

    // Expenses
    val expensesTitle: String
    val addExpense: String
    val editExpense: String
    val searchExpenses: String
    val allTypes: String
    fun costType(type: CostType): String
    fun period(period: Period): String
    fun periodAdverb(period: Period): String
    val colName: String
    val colCategory: String
    val colType: String
    val colAmount: String
    val colMonthly: String
    val colIncluded: String
    val fieldName: String
    val fieldCategory: String
    val fieldType: String
    val fieldAmount: String
    val fieldAmountIncludesVat: String
    val fieldVatRate: String
    val fieldPeriod: String
    val fieldPaymentMonth: String
    val fieldPaymentMonthHint: String
    val fieldPercent: String
    val fieldPercentHint: String
    val fieldIncluded: String
    val fieldIncludedHint: String
    val fieldNotes: String
    val fixedHint: String
    val variableHint: String
    fun percentOfRevenue(percent: String): String
    fun monthlyEquivalent(amount: String): String
    fun confirmDeleteExpense(name: String): String
    val importCsv: String
    val exportCsv: String
    fun imported(added: Int, updated: Int): String
    val importPreview: String
    fun importCounts(new: Int, same: Int, changed: Int): String
    val importNew: String
    val importSame: String
    fun importChanged(columns: String): String
    val importExisting: String
    val importKeep: String
    val importUpdate: String
    val importAdd: String
    fun importConfirm(n: Int): String
    val importFailed: String
    fun importLine(line: Int, message: String): String
    val noMatches: String

    // Unit costs
    val unitCostsTitle: String
    val unitCostsIntro: String
    val addUnitCost: String
    val editUnitCost: String
    val noUnitCosts: String
    val unitCostsNeedExpenses: String
    val exportUnitCosts: String
    val exportUnitCostsHint: String
    val exportThis: String
    val unitKind: String
    val unitKindHour: String
    val unitKindUnit: String
    val fieldUnit: String
    val fieldUnitHint: String
    val fieldHoursPerMonth: String
    val fieldHoursPerMonthHint: String
    val fieldUnitsPerMonth: String
    val fieldUnitsPerMonthHint: String
    val unitCostExpenses: String
    val unitCostChooseExpenses: String
    fun unitCostTooManyExpenses(max: Int): String
    fun unitCostFormula(monthly: String, units: String, unit: String): String
    fun unitCostExcluded(n: Int): String
    fun unitCostDependsOnRevenue(revenue: String): String
    val unitCostWithVat: String
    val unitCostWithoutVat: String
    val unitCostNothing: String
    val excludedNow: String
    fun confirmDeleteUnitCost(name: String): String
    fun perUnit(amount: String, unit: String): String
    val errorPositive: String

    // Validation
    val errorRequired: String
    val errorNumber: String
    val errorNegative: String
    val errorTooLarge: String
    fun errorDecimals(max: Int): String
    val errorPercentRange: String
    val errorMonthRange: String
    val errorNoHeader: String
    val errorMissingColumn: String
    val errorOpenQuote: String
    fun errorTooLong(max: Int): String
    val errorNameTaken: String
    fun errorUnknownValue(value: String): String
    fun errorTooManyRows(max: Int): String

    // Scenarios
    val scenariosTitle: String
    val scenariosIntro: String
    val newScenario: String
    val editScenario: String
    fun copyOf(name: String): String
    fun confirmDeleteScenario(name: String): String
    val fieldScenarioName: String
    val fieldDescription: String
    val fieldExpectedRevenue: String
    val fieldExpectedRevenueHint: String
    val fieldSalesVat: String
    val fieldVatRegistered: String
    val fieldVatRegisteredHint: String
    val fieldTargetProfit: String
    val fieldTargetProfitHint: String
    val fieldAveragePrice: String
    val fieldAveragePriceHint: String
    val exportPdf: String
    val open: String
    val selectedTag: String
    val notVatRegistered: String

    // Comparison
    val compareTitle: String
    val compareIntro: String
    val compareSelect: String
    val baseline: String
    val difference: String
    val figure: String
    fun figure(f: ComparedFigure): String
    fun mostProfitable(name: String): String
    fun lowestBreakEven(name: String): String
    val compareNeedTwo: String
    val notReachable: String

    // Categories
    val categoriesTitle: String
    val categoriesIntro: String
    val addCategory: String
    val categoryName: String
    val categoryColor: String
    fun colorName(index: Int): String
    fun confirmDeleteCategory(name: String): String

    // Settings
    val settingsTitle: String
    val language: String
    val theme: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val companyName: String
    val companyNameHint: String
    val vatRates: String
    val vatRatesHint: String
    val vatRatesInvalid: String
    val dataTitle: String
    val dataFolder: String
    val dataHint: String
    val sampleDataHint: String
    val aboutTitle: String
    fun version(v: String): String
    val license: String
    val disclaimerTitle: String
    val disclaimer: String

    // PDF report
    val reportTitle: String
    val comparisonReportTitle: String
    fun generatedOn(date: String): String
    val keyFigures: String
    val revenueAssumptions: String
    val expensesHeading: String
    val calculationNotes: String
    val calculationNotesText: String
    fun pageOf(page: Int, pages: Int): String
}

object En : Strings {
    override val appName = "Expense Calculator"
    override val tagline = "Operating costs, break-even and scenarios"
    override val navOverview = "Overview"
    override val navExpenses = "Expenses"
    override val navUnitCosts = "Unit costs"
    override val navScenarios = "Scenarios"
    override val navCompare = "Compare"
    override val navCategories = "Categories"
    override val navSettings = "Settings"
    override val scenario = "Scenario"
    override val chooseScenario = "Choose scenario"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val edit = "Edit"
    override val add = "Add"
    override val close = "Close"
    override val duplicate = "Duplicate"
    override val yes = "Yes"
    override val no = "No"
    override val none = "None"
    override val optional = "optional"
    override val search = "Search"
    override val uncategorized = "Uncategorized"
    override val included = "Included"
    override val excluded = "Excluded"
    override val saved = "Saved."
    override val deleted = "Deleted."
    override val perMonth = "/ month"
    override val perYear = "/ year"
    override fun withVat(amount: String) = "$amount incl. VAT"
    override fun withoutVat(amount: String) = "$amount excl. VAT"
    override fun expenseCount(n: Int) = if (n == 1) "1 expense" else "$n expenses"
    override fun savedTo(path: String) = "Saved to $path"
    override fun failed(message: String) = "Something went wrong: $message"

    override val welcomeTitle = "Welcome to Expense Calculator"
    override val welcomeText =
        "Collect your business expenses into a scenario to see your operating costs, the revenue you need to " +
            "break even and how alternative plans compare. Everything is stored on this computer."
    override val createScenario = "Create a scenario"
    override val loadSampleData = "Load example data"
    override val sampleLoaded = "Example data loaded."

    override val kpiMonthlyCosts = "Operating costs per month"
    override val kpiAnnualCosts = "Operating costs per year"
    override val kpiBreakEven = "Break-even revenue per month"
    override val kpiProfit = "Profit per month"
    override val kpiRequiredRevenue = "Revenue needed for target profit"
    override fun kpiRequiredRevenueHint(profit: String) = "per month for a profit of $profit"
    override fun breakEvenSales(count: String) = "$count sales per month"
    override fun noBreakEven(percent: String) = "Not reachable: variable costs take $percent of revenue"
    override val fixedCosts = "Fixed costs"
    override val variableCosts = "Variable costs"
    override fun variableShare(percent: String) = "$percent of revenue"
    override val contributionMargin = "Contribution margin"
    override val profitMargin = "Profit margin"
    override val safetyMargin = "Margin of safety"
    override val expectedRevenue = "Expected revenue"
    override val costsByCategory = "Costs by category"
    override val paymentsByMonth = "Payments by month"
    override val paymentsByMonthHint = "Quarterly and annual costs fall in their payment months."
    override val average = "Average"
    override val highest = "Highest"
    override val lowest = "Lowest"
    override val breakEvenChart = "Break-even"
    override val breakEvenChartHint = "Revenue and total costs per month at different revenue levels."
    override val revenueLine = "Revenue"
    override val costLine = "Total costs"
    override val noExpensesYet = "No expenses in this scenario yet."
    override val addFirstExpense = "Add the first expense"
    override val largestExpenses = "Largest expenses"
    override val loss = "Loss"
    override val disclaimerShort = "Estimates for planning only, not accounting or tax advice."

    override val expensesTitle = "Expenses"
    override val addExpense = "Add expense"
    override val editExpense = "Edit expense"
    override val searchExpenses = "Search expenses"
    override val allTypes = "All"
    override fun costType(type: CostType) = when (type) {
        CostType.FIXED -> "Fixed"
        CostType.VARIABLE -> "Variable"
    }
    override fun period(period: Period) = when (period) {
        Period.MONTHLY -> "Monthly"
        Period.QUARTERLY -> "Quarterly"
        Period.ANNUAL -> "Annual"
    }
    override fun periodAdverb(period: Period) = when (period) {
        Period.MONTHLY -> "per month"
        Period.QUARTERLY -> "per quarter"
        Period.ANNUAL -> "per year"
    }
    override val colName = "Name"
    override val colCategory = "Category"
    override val colType = "Type"
    override val colAmount = "Amount"
    override val colMonthly = "Per month"
    override val colIncluded = "Included"
    override val fieldName = "Name"
    override val fieldCategory = "Category"
    override val fieldType = "Type"
    override val fieldAmount = "Amount"
    override val fieldAmountIncludesVat = "Amount includes VAT"
    override val fieldVatRate = "VAT rate"
    override val fieldPeriod = "Paid"
    override val fieldPaymentMonth = "First payment month"
    override val fieldPaymentMonthHint = "Used for the payments-by-month chart."
    override val fieldPercent = "Percentage of revenue"
    override val fieldPercentHint = "For example 32 for materials that cost 32 % of net sales."
    override val fieldIncluded = "Include in calculations"
    override val fieldIncludedHint = "Turn off to try the scenario without this expense."
    override val fieldNotes = "Notes"
    override val fixedHint = "A fixed amount per month, quarter or year, such as rent or insurance."
    override val variableHint = "Grows with sales, such as materials or card payment fees."
    override fun percentOfRevenue(percent: String) = "$percent of revenue"
    override fun monthlyEquivalent(amount: String) = "$amount per month in calculations"
    override fun confirmDeleteExpense(name: String) = "Delete the expense \"$name\"?"
    override val importCsv = "Import CSV"
    override val exportCsv = "Export CSV"
    override fun imported(added: Int, updated: Int) = "Expenses added: $added, updated: $updated."
    override val importPreview = "Nothing has been saved yet. Check what the file does to this scenario."
    override fun importCounts(new: Int, same: Int, changed: Int) = "New: $new · already here: $same · here with other values: $changed"
    override val importNew = "New"
    override val importSame = "Already here with the same values"
    override fun importChanged(columns: String) = "Already here with another value: $columns"
    override val importExisting = "Expenses that this scenario already has by name"
    override val importKeep = "Leave them as they are"
    override val importUpdate = "Update them from the file"
    override val importAdd = "Add them once more"
    override fun importConfirm(n: Int) = "Import ($n)"
    override val importFailed = "Nothing was imported. Fix these rows and try again:"
    override fun importLine(line: Int, message: String) = "Line $line: $message"
    override val noMatches = "No expenses match the filters."

    override val unitCostsTitle = "Unit costs"
    override val unitCostsIntro =
        "What one working hour or one unit costs you: chosen expenses divided by the hours or units of a month. This is " +
            "your cost, not a selling price."
    override val addUnitCost = "Add unit cost"
    override val editUnitCost = "Edit unit cost"
    override val noUnitCosts = "No unit costs in this scenario yet."
    override val unitCostsNeedExpenses = "Add the expenses of the scenario first."
    override val exportUnitCosts = "Export for a quotation"
    override val exportUnitCostsHint =
        "Saves the ticked costs in a file that Quotation Calculator imports into a draft quotation. The file has the " +
            "costs, how they were calculated and the names of the expenses, but not the amounts of single expenses."
    override val exportThis = "Export"
    override val unitKind = "Cost of one"
    override val unitKindHour = "Hour"
    override val unitKindUnit = "Other unit"
    override val fieldUnit = "Unit"
    override val fieldUnitHint = "For example pcs, delivery or m²."
    override val fieldHoursPerMonth = "Hours per month"
    override val fieldHoursPerMonthHint = "Hours you can charge or use in an average month, not all the hours paid."
    override val fieldUnitsPerMonth = "Units per month"
    override val fieldUnitsPerMonthHint = "How many you make or sell in an average month."
    override val unitCostExpenses = "Expenses of this cost"
    override val unitCostChooseExpenses = "Choose at least one expense"
    override fun unitCostTooManyExpenses(max: Int) = "At most $max expenses"
    override fun unitCostFormula(monthly: String, units: String, unit: String) = "$monthly per month ÷ $units $unit"
    override fun unitCostExcluded(n: Int) =
        if (n == 1) "1 chosen expense is excluded and not counted." else "$n chosen expenses are excluded and not counted."
    override fun unitCostDependsOnRevenue(revenue: String) = "Variable expenses at the expected revenue of $revenue per month."
    override val unitCostWithVat = "Includes the VAT of purchases (not VAT registered)"
    override val unitCostWithoutVat = "Without VAT"
    override val unitCostNothing = "Nothing to export: the cost is zero or too large."
    override val excludedNow = "excluded"
    override fun confirmDeleteUnitCost(name: String) = "Delete the unit cost \"$name\"? The expenses stay."
    override fun perUnit(amount: String, unit: String) = "$amount / $unit"
    override val errorPositive = "Must be greater than zero"

    override val errorRequired = "Required"
    override val errorNumber = "Enter a number, for example 1250.50"
    override val errorNegative = "Must not be negative"
    override val errorTooLarge = "Too large"
    override fun errorDecimals(max: Int) = "At most $max decimals"
    override val errorPercentRange = "Must be between 0 and 100"
    override val errorMonthRange = "Must be a month from 1 to 12"
    override val errorNoHeader = "The file is empty"
    override val errorMissingColumn = "The file does not have this column"
    override val errorOpenQuote = "A quotation mark (\") is opened but never closed"
    override fun errorTooLong(max: Int) = "At most $max characters"
    override val errorNameTaken = "This name is already in use"
    override fun errorUnknownValue(value: String) = "Unknown value \"$value\""
    override fun errorTooManyRows(max: Int) = "At most $max rows can be imported at once"

    override val scenariosTitle = "Scenarios"
    override val scenariosIntro =
        "A scenario is one version of your plan: today's costs, a second employee, bigger premises. Duplicate a " +
            "scenario to try a change without losing the original."
    override val newScenario = "New scenario"
    override val editScenario = "Edit scenario"
    override fun copyOf(name: String) = "Copy of $name"
    override fun confirmDeleteScenario(name: String) = "Delete the scenario \"$name\" and all its expenses?"
    override val fieldScenarioName = "Name"
    override val fieldDescription = "Description"
    override val fieldExpectedRevenue = "Expected revenue per month (excl. VAT)"
    override val fieldExpectedRevenueHint = "Net sales you expect in an average month."
    override val fieldSalesVat = "VAT rate of sales"
    override val fieldVatRegistered = "VAT registered"
    override val fieldVatRegisteredHint =
        "A registered business deducts the VAT of its purchases, so expenses count without VAT."
    override val fieldTargetProfit = "Target profit per month (before taxes)"
    override val fieldTargetProfitHint = "Used to calculate the revenue you need."
    override val fieldAveragePrice = "Average sale (excl. VAT)"
    override val fieldAveragePriceHint = "Price of one sale, customer or hour. Shows break-even as a number of sales."
    override val exportPdf = "Export PDF"
    override val open = "Open"
    override val selectedTag = "Selected"
    override val notVatRegistered = "Not VAT registered"

    override val compareTitle = "Compare scenarios"
    override val compareIntro = "Choose two to four scenarios. The first one is the baseline for the differences."
    override val compareSelect = "Scenarios to compare"
    override val baseline = "Baseline"
    override val difference = "Difference"
    override val figure = "Figure"
    override fun figure(f: ComparedFigure) = when (f) {
        ComparedFigure.EXPECTED_REVENUE -> "Expected revenue / month"
        ComparedFigure.FIXED_MONTHLY -> "Fixed costs / month"
        ComparedFigure.VARIABLE_MONTHLY -> "Variable costs / month"
        ComparedFigure.TOTAL_MONTHLY -> "Operating costs / month"
        ComparedFigure.TOTAL_ANNUAL -> "Operating costs / year"
        ComparedFigure.BREAK_EVEN_MONTHLY -> "Break-even revenue / month"
        ComparedFigure.REQUIRED_REVENUE -> "Revenue for target profit / month"
        ComparedFigure.PROFIT_MONTHLY -> "Profit / month"
        ComparedFigure.PROFIT_ANNUAL -> "Profit / year"
    }
    override fun mostProfitable(name: String) = "Highest profit: $name"
    override fun lowestBreakEven(name: String) = "Lowest break-even revenue: $name"
    override val compareNeedTwo = "Choose at least two scenarios."
    override val notReachable = "Not reachable"

    override val categoriesTitle = "Categories"
    override val categoriesIntro = "Categories group expenses in the charts and reports. They are shared by all scenarios."
    override val addCategory = "Add category"
    override val categoryName = "Category name"
    override val categoryColor = "Colour"
    override fun colorName(index: Int) =
        listOf("Teal", "Blue", "Purple", "Rose", "Orange", "Amber", "Green", "Slate").getOrElse(index) { "Colour ${index + 1}" }
    override fun confirmDeleteCategory(name: String) = "Delete the category \"$name\"? Its expenses become uncategorized."

    override val settingsTitle = "Settings"
    override val language = "Language"
    override val theme = "Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val companyName = "Company name"
    override val companyNameHint = "Shown on PDF reports."
    override val vatRates = "VAT rates offered (%)"
    override val vatRatesHint = "Separate with semicolons, for example 25.5; 13.5; 10; 0. Check the current rates."
    override val vatRatesInvalid = "Enter rates between 0 and 100 separated by semicolons."
    override val dataTitle = "Data"
    override val dataFolder = "Database file"
    override val dataHint =
        "All data is in one file on this computer. Back it up by copying the file while the app is closed."
    override val sampleDataHint = "Adds three example scenarios of a small café. Your own data is kept."
    override val aboutTitle = "About"
    override fun version(v: String) = "Version $v"
    override val license = "Open source under the MIT License."
    override val disclaimerTitle = "Important"
    override val disclaimer =
        "The figures are estimates for planning, calculated from the values you enter. They are not certified " +
            "accounting, financial or tax advice. Income taxes, financing costs and changes in prices are not " +
            "included. Check important decisions with your accountant."

    override val reportTitle = "Financial summary"
    override val comparisonReportTitle = "Scenario comparison"
    override fun generatedOn(date: String) = "Created $date"
    override val keyFigures = "Key figures"
    override val revenueAssumptions = "Revenue assumptions"
    override val expensesHeading = "Expenses"
    override val calculationNotes = "How the figures are calculated"
    override val calculationNotesText =
        "Quarterly and annual expenses are spread evenly over the months. Variable expenses are a percentage of net " +
            "revenue. Break-even revenue = fixed costs / (1 - variable share). Amounts are calculated with exact " +
            "decimals and rounded to cents only for display, so totals can differ from the sum of rounded rows by a cent."
    override fun pageOf(page: Int, pages: Int) = "Page $page of $pages"
}

object Fi : Strings {
    override val appName = "Kululaskuri"
    override val tagline = "Toimintakulut, kannattavuusraja ja skenaariot"
    override val navOverview = "Yleiskuva"
    override val navExpenses = "Kulut"
    override val navUnitCosts = "Yksikkökulut"
    override val navScenarios = "Skenaariot"
    override val navCompare = "Vertailu"
    override val navCategories = "Kategoriat"
    override val navSettings = "Asetukset"
    override val scenario = "Skenaario"
    override val chooseScenario = "Valitse skenaario"
    override val save = "Tallenna"
    override val cancel = "Peruuta"
    override val delete = "Poista"
    override val edit = "Muokkaa"
    override val add = "Lisää"
    override val close = "Sulje"
    override val duplicate = "Monista"
    override val yes = "Kyllä"
    override val no = "Ei"
    override val none = "Ei mitään"
    override val optional = "vapaaehtoinen"
    override val search = "Hae"
    override val uncategorized = "Luokittelematon"
    override val included = "Mukana"
    override val excluded = "Ei mukana"
    override val saved = "Tallennettu."
    override val deleted = "Poistettu."
    override val perMonth = "/ kk"
    override val perYear = "/ vuosi"
    override fun withVat(amount: String) = "$amount sis. alv"
    override fun withoutVat(amount: String) = "$amount alv 0 %"
    override fun expenseCount(n: Int) = if (n == 1) "1 kulu" else "$n kulua"
    override fun savedTo(path: String) = "Tallennettu: $path"
    override fun failed(message: String) = "Jokin meni vikaan: $message"

    override val welcomeTitle = "Tervetuloa Kululaskuriin"
    override val welcomeText =
        "Kokoa yrityksesi kulut skenaarioksi, niin näet toimintakulut, kannattavuusrajan saavuttamiseen tarvittavan " +
            "liikevaihdon ja eri suunnitelmien erot. Kaikki tiedot tallentuvat tälle tietokoneelle."
    override val createScenario = "Luo skenaario"
    override val loadSampleData = "Lataa esimerkkitiedot"
    override val sampleLoaded = "Esimerkkitiedot ladattu."

    override val kpiMonthlyCosts = "Toimintakulut kuukaudessa"
    override val kpiAnnualCosts = "Toimintakulut vuodessa"
    override val kpiBreakEven = "Kannattavuusraja kuukaudessa"
    override val kpiProfit = "Tulos kuukaudessa"
    override val kpiRequiredRevenue = "Tavoitetulokseen tarvittava myynti"
    override fun kpiRequiredRevenueHint(profit: String) = "kuukaudessa, kun tavoitetulos on $profit"
    override fun breakEvenSales(count: String) = "$count myyntiä kuukaudessa"
    override fun noBreakEven(percent: String) = "Ei saavutettavissa: muuttuvat kulut vievät $percent myynnistä"
    override val fixedCosts = "Kiinteät kulut"
    override val variableCosts = "Muuttuvat kulut"
    override fun variableShare(percent: String) = "$percent myynnistä"
    override val contributionMargin = "Myyntikate"
    override val profitMargin = "Tulosprosentti"
    override val safetyMargin = "Varmuusmarginaali"
    override val expectedRevenue = "Arvioitu myynti"
    override val costsByCategory = "Kulut kategorioittain"
    override val paymentsByMonth = "Maksut kuukausittain"
    override val paymentsByMonthHint = "Neljännesvuosi- ja vuosikulut osuvat maksukuukausilleen."
    override val average = "Keskimäärin"
    override val highest = "Suurin"
    override val lowest = "Pienin"
    override val breakEvenChart = "Kannattavuusraja"
    override val breakEvenChartHint = "Myynti ja kokonaiskulut kuukaudessa eri myyntitasoilla."
    override val revenueLine = "Myynti"
    override val costLine = "Kokonaiskulut"
    override val noExpensesYet = "Tässä skenaariossa ei ole vielä kuluja."
    override val addFirstExpense = "Lisää ensimmäinen kulu"
    override val largestExpenses = "Suurimmat kulut"
    override val loss = "Tappio"
    override val disclaimerShort = "Arvioita suunnittelun tueksi, ei kirjanpito- tai veroneuvontaa."

    override val expensesTitle = "Kulut"
    override val addExpense = "Lisää kulu"
    override val editExpense = "Muokkaa kulua"
    override val searchExpenses = "Hae kuluja"
    override val allTypes = "Kaikki"
    override fun costType(type: CostType) = when (type) {
        CostType.FIXED -> "Kiinteä"
        CostType.VARIABLE -> "Muuttuva"
    }
    override fun period(period: Period) = when (period) {
        Period.MONTHLY -> "Kuukausittain"
        Period.QUARTERLY -> "Neljännesvuosittain"
        Period.ANNUAL -> "Vuosittain"
    }
    override fun periodAdverb(period: Period) = when (period) {
        Period.MONTHLY -> "kuukaudessa"
        Period.QUARTERLY -> "neljännesvuodessa"
        Period.ANNUAL -> "vuodessa"
    }
    override val colName = "Nimi"
    override val colCategory = "Kategoria"
    override val colType = "Tyyppi"
    override val colAmount = "Summa"
    override val colMonthly = "Kuukaudessa"
    override val colIncluded = "Mukana"
    override val fieldName = "Nimi"
    override val fieldCategory = "Kategoria"
    override val fieldType = "Tyyppi"
    override val fieldAmount = "Summa"
    override val fieldAmountIncludesVat = "Summa sisältää arvonlisäveron"
    override val fieldVatRate = "Alv-kanta"
    override val fieldPeriod = "Maksetaan"
    override val fieldPaymentMonth = "Ensimmäinen maksukuukausi"
    override val fieldPaymentMonthHint = "Käytetään maksut kuukausittain -kaaviossa."
    override val fieldPercent = "Prosenttia myynnistä"
    override val fieldPercentHint = "Esimerkiksi 32, jos raaka-aineet maksavat 32 % nettomyynnistä."
    override val fieldIncluded = "Mukana laskelmissa"
    override val fieldIncludedHint = "Poista valinta kokeillaksesi skenaariota ilman tätä kulua."
    override val fieldNotes = "Muistiinpanot"
    override val fixedHint = "Kiinteä summa kuukaudessa, neljännesvuodessa tai vuodessa, kuten vuokra tai vakuutus."
    override val variableHint = "Kasvaa myynnin mukana, kuten raaka-aineet tai korttimaksujen kulut."
    override fun percentOfRevenue(percent: String) = "$percent myynnistä"
    override fun monthlyEquivalent(amount: String) = "laskelmissa $amount kuukaudessa"
    override fun confirmDeleteExpense(name: String) = "Poistetaanko kulu \"$name\"?"
    override val importCsv = "Tuo CSV"
    override val exportCsv = "Vie CSV"
    override fun imported(added: Int, updated: Int) = "Kuluja lisätty: $added, päivitetty: $updated."
    override val importPreview = "Mitään ei ole vielä tallennettu. Tarkista, mitä tiedosto tekee tälle skenaariolle."
    override fun importCounts(new: Int, same: Int, changed: Int) = "Uusia: $new · on jo: $same · on jo eri arvoilla: $changed"
    override val importNew = "Uusi"
    override val importSame = "On jo samoilla arvoilla"
    override fun importChanged(columns: String) = "On jo, mutta eri arvo: $columns"
    override val importExisting = "Kulut, joiden nimi on jo tässä skenaariossa"
    override val importKeep = "Jätä ne ennalleen"
    override val importUpdate = "Päivitä ne tiedostosta"
    override val importAdd = "Lisää ne toiseen kertaan"
    override fun importConfirm(n: Int) = "Tuo ($n)"
    override val importFailed = "Mitään ei tuotu. Korjaa nämä rivit ja yritä uudelleen:"
    override fun importLine(line: Int, message: String) = "Rivi $line: $message"
    override val noMatches = "Hakuehtoja vastaavia kuluja ei löytynyt."

    override val unitCostsTitle = "Yksikkökulut"
    override val unitCostsIntro =
        "Mitä yksi työtunti tai yksi yksikkö maksaa sinulle: valitut kulut jaettuna kuukauden tunneilla tai määrällä. " +
            "Tämä on oma kustannuksesi, ei myyntihinta."
    override val addUnitCost = "Lisää yksikkökulu"
    override val editUnitCost = "Muokkaa yksikkökulua"
    override val noUnitCosts = "Tässä skenaariossa ei ole vielä yksikkökuluja."
    override val unitCostsNeedExpenses = "Lisää ensin skenaarion kulut."
    override val exportUnitCosts = "Vie tarjousta varten"
    override val exportUnitCostsHint =
        "Tallentaa valitut yksikkökulut tiedostoon, jonka Tarjouslaskuri tuo tarjousluonnokseen. Tiedostossa ovat " +
            "yksikkökulut, niiden laskentatapa ja kulujen nimet, mutta ei yksittäisten kulujen summia."
    override val exportThis = "Vie"
    override val unitKind = "Mitä lasketaan"
    override val unitKindHour = "Tunti"
    override val unitKindUnit = "Muu yksikkö"
    override val fieldUnit = "Yksikkö"
    override val fieldUnitHint = "Esimerkiksi kpl, toimitus tai m²."
    override val fieldHoursPerMonth = "Tunteja kuukaudessa"
    override val fieldHoursPerMonthHint = "Tunnit, jotka voit laskuttaa tai käyttää keskimääräisenä kuukautena, ei kaikkia maksettuja tunteja."
    override val fieldUnitsPerMonth = "Määrä kuukaudessa"
    override val fieldUnitsPerMonthHint = "Kuinka monta teet tai myyt keskimääräisenä kuukautena."
    override val unitCostExpenses = "Mukaan laskettavat kulut"
    override val unitCostChooseExpenses = "Valitse vähintään yksi kulu"
    override fun unitCostTooManyExpenses(max: Int) = "Enintään $max kulua"
    override fun unitCostFormula(monthly: String, units: String, unit: String) = "$monthly kuukaudessa ÷ $units $unit"
    override fun unitCostExcluded(n: Int) =
        if (n == 1) "1 valittu kulu on jätetty pois laskelmista eikä sitä lasketa mukaan." else "$n valittua kulua on jätetty pois laskelmista eikä niitä lasketa mukaan."
    override fun unitCostDependsOnRevenue(revenue: String) = "Muuttuvat kulut on laskettu arvioidulla myynnillä $revenue kuukaudessa."
    override val unitCostWithVat = "Sisältää ostojen alv:n (ei arvonlisäverovelvollinen)"
    override val unitCostWithoutVat = "Ilman alv:tä"
    override val unitCostNothing = "Ei vietävää: kulu on nolla tai liian suuri."
    override val excludedNow = "ei mukana"
    override fun confirmDeleteUnitCost(name: String) = "Poistetaanko yksikkökulu \"$name\"? Kulut säilyvät."
    override fun perUnit(amount: String, unit: String) = "$amount / $unit"
    override val errorPositive = "Oltava suurempi kuin nolla"

    override val errorRequired = "Pakollinen"
    override val errorNumber = "Anna luku, esimerkiksi 1250,50"
    override val errorNegative = "Ei saa olla negatiivinen"
    override val errorTooLarge = "Liian suuri"
    override fun errorDecimals(max: Int) = "Enintään $max desimaalia"
    override val errorPercentRange = "Oltava välillä 0–100"
    override val errorMonthRange = "Oltava kuukausi 1–12"
    override val errorNoHeader = "Tiedosto on tyhjä"
    override val errorMissingColumn = "Tiedostossa ei ole tätä saraketta"
    override val errorOpenQuote = "Lainausmerkki (\") on avattu, mutta sitä ei ole suljettu"
    override fun errorTooLong(max: Int) = "Enintään $max merkkiä"
    override val errorNameTaken = "Nimi on jo käytössä"
    override fun errorUnknownValue(value: String) = "Tuntematon arvo \"$value\""
    override fun errorTooManyRows(max: Int) = "Kerralla voi tuoda enintään $max riviä"

    override val scenariosTitle = "Skenaariot"
    override val scenariosIntro =
        "Skenaario on yksi versio suunnitelmastasi: nykyiset kulut, toinen työntekijä, isommat toimitilat. Monista " +
            "skenaario kokeillaksesi muutosta alkuperäistä menettämättä."
    override val newScenario = "Uusi skenaario"
    override val editScenario = "Muokkaa skenaariota"
    override fun copyOf(name: String) = "$name (kopio)"
    override fun confirmDeleteScenario(name: String) = "Poistetaanko skenaario \"$name\" ja kaikki sen kulut?"
    override val fieldScenarioName = "Nimi"
    override val fieldDescription = "Kuvaus"
    override val fieldExpectedRevenue = "Arvioitu myynti kuukaudessa (alv 0 %)"
    override val fieldExpectedRevenueHint = "Nettomyynti, jota odotat keskimääräisenä kuukautena."
    override val fieldSalesVat = "Myynnin alv-kanta"
    override val fieldVatRegistered = "Arvonlisäverovelvollinen"
    override val fieldVatRegisteredHint =
        "Verovelvollinen yritys vähentää ostojensa arvonlisäveron, joten kulut lasketaan ilman alv:tä."
    override val fieldTargetProfit = "Tavoitetulos kuukaudessa (ennen veroja)"
    override val fieldTargetProfitHint = "Käytetään tarvittavan myynnin laskemiseen."
    override val fieldAveragePrice = "Keskiostos (alv 0 %)"
    override val fieldAveragePriceHint =
        "Yhden myynnin, asiakkaan tai tunnin hinta. Näyttää kannattavuusrajan myyntien määränä."
    override val exportPdf = "Vie PDF"
    override val open = "Avaa"
    override val selectedTag = "Valittuna"
    override val notVatRegistered = "Ei arvonlisäverovelvollinen"

    override val compareTitle = "Vertaile skenaarioita"
    override val compareIntro = "Valitse kahdesta neljään skenaariota. Erot lasketaan ensimmäiseen verrattuna."
    override val compareSelect = "Vertailtavat skenaariot"
    override val baseline = "Vertailukohta"
    override val difference = "Ero"
    override val figure = "Tunnusluku"
    override fun figure(f: ComparedFigure) = when (f) {
        ComparedFigure.EXPECTED_REVENUE -> "Arvioitu myynti / kk"
        ComparedFigure.FIXED_MONTHLY -> "Kiinteät kulut / kk"
        ComparedFigure.VARIABLE_MONTHLY -> "Muuttuvat kulut / kk"
        ComparedFigure.TOTAL_MONTHLY -> "Toimintakulut / kk"
        ComparedFigure.TOTAL_ANNUAL -> "Toimintakulut / vuosi"
        ComparedFigure.BREAK_EVEN_MONTHLY -> "Kannattavuusraja / kk"
        ComparedFigure.REQUIRED_REVENUE -> "Tavoitetulokseen tarvittava myynti / kk"
        ComparedFigure.PROFIT_MONTHLY -> "Tulos / kk"
        ComparedFigure.PROFIT_ANNUAL -> "Tulos / vuosi"
    }
    override fun mostProfitable(name: String) = "Paras tulos: $name"
    override fun lowestBreakEven(name: String) = "Matalin kannattavuusraja: $name"
    override val compareNeedTwo = "Valitse vähintään kaksi skenaariota."
    override val notReachable = "Ei saavutettavissa"

    override val categoriesTitle = "Kategoriat"
    override val categoriesIntro = "Kategoriat ryhmittelevät kulut kaavioissa ja raporteissa. Ne ovat yhteisiä kaikille skenaarioille."
    override val addCategory = "Lisää kategoria"
    override val categoryName = "Kategorian nimi"
    override val categoryColor = "Väri"
    override fun colorName(index: Int) =
        listOf("Turkoosi", "Sininen", "Violetti", "Ruusu", "Oranssi", "Meripihka", "Vihreä", "Harmaa").getOrElse(index) { "Väri ${index + 1}" }
    override fun confirmDeleteCategory(name: String) = "Poistetaanko kategoria \"$name\"? Sen kulut jäävät luokittelemattomiksi."

    override val settingsTitle = "Asetukset"
    override val language = "Kieli"
    override val theme = "Teema"
    override val themeSystem = "Järjestelmä"
    override val themeLight = "Vaalea"
    override val themeDark = "Tumma"
    override val companyName = "Yrityksen nimi"
    override val companyNameHint = "Näytetään PDF-raporteissa."
    override val vatRates = "Valittavat alv-kannat (%)"
    override val vatRatesHint = "Erota puolipisteellä, esimerkiksi 25,5; 13,5; 10; 0. Tarkista voimassa olevat kannat."
    override val vatRatesInvalid = "Anna puolipisteillä eroteltuja kantoja väliltä 0–100."
    override val dataTitle = "Tiedot"
    override val dataFolder = "Tietokantatiedosto"
    override val dataHint =
        "Kaikki tiedot ovat yhdessä tiedostossa tällä tietokoneella. Varmuuskopioi kopioimalla tiedosto, kun sovellus on suljettu."
    override val sampleDataHint = "Lisää pienen kahvilan kolme esimerkkiskenaariota. Omat tietosi säilyvät."
    override val aboutTitle = "Tietoja"
    override fun version(v: String) = "Versio $v"
    override val license = "Avointa lähdekoodia MIT-lisenssillä."
    override val disclaimerTitle = "Tärkeää"
    override val disclaimer =
        "Luvut ovat suunnittelun tueksi laskettuja arvioita, jotka perustuvat antamiisi tietoihin. Ne eivät ole " +
            "varmennettua kirjanpito-, rahoitus- tai veroneuvontaa. Tuloverot, rahoituskulut ja hintojen muutokset " +
            "eivät sisälly laskelmiin. Tarkista tärkeät päätökset kirjanpitäjäsi kanssa."

    override val reportTitle = "Talouden yhteenveto"
    override val comparisonReportTitle = "Skenaarioiden vertailu"
    override fun generatedOn(date: String) = "Luotu $date"
    override val keyFigures = "Tunnusluvut"
    override val revenueAssumptions = "Myyntioletukset"
    override val expensesHeading = "Kulut"
    override val calculationNotes = "Näin luvut lasketaan"
    override val calculationNotesText =
        "Neljännesvuosi- ja vuosikulut jaetaan tasaisesti kuukausille. Muuttuvat kulut ovat prosenttiosuus " +
            "nettomyynnistä. Kannattavuusraja = kiinteät kulut / (1 - muuttuvien kulujen osuus). Summat lasketaan " +
            "tarkoilla desimaaleilla ja pyöristetään senteiksi vain näytettäessä, joten loppusumma voi poiketa " +
            "pyöristettyjen rivien summasta sentillä."
    override fun pageOf(page: Int, pages: Int) = "Sivu $page / $pages"
}

fun stringsFor(language: Language): Strings = if (language == Language.FI) Fi else En
