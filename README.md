# Expense Calculator

[![CI](https://github.com/JSP-IT/expense-calculator/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/JSP-IT/expense-calculator/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/JSP-IT/expense-calculator)](https://github.com/JSP-IT/expense-calculator/releases)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-embedded-003b57)
![Windows, macOS and Linux](https://img.shields.io/badge/desktop-Windows%20%7C%20macOS%20%7C%20Linux-lightgrey)

> **Part of [Business Suite](https://github.com/JSP-IT/jsp-business-suite)**: JSP-IT business apps as one self-hosted suite, with single sign-on, a shared dashboard and one Docker Compose setup. People install Expense Calculator from the suite dashboard's download page, and it also works on its own, as described below.

A desktop application for **business expenses, operating costs and profitability** for Windows, macOS and Linux.
Collect your fixed and variable costs into a scenario and see your **monthly and annual operating costs**, the
**revenue you need to break even**, the revenue needed for a **target profit**, and how **alternative plans
compare**. Charts show where the money goes and in which months it is paid. Export summaries as **PDF** and
expenses as **CSV**. The interface is available in **Finnish and English**, in light and dark themes. In Finnish
the app is called *Kululaskuri*.

Everything is stored locally in one file on your computer. No accounts, cloud services or telemetry.

![Overview with key figures, break-even chart, costs by category and payments by month](docs/screenshots/overview.png)

> **Status: v0.2.0.** Unit costs for quotations, and a preview of the CSV import. See the [changelog](CHANGELOG.md).
>
> The figures are estimates for planning, calculated from the values you enter. They are not certified
> accounting, financial or tax advice.

## Contents

- [Features](#features)
- [Screenshots](#screenshots)
- [Installation](#installation)
- [Usage](#usage)
- [Operating Modes and Deployment Options](#operating-modes-and-deployment-options)
- [Integrations with other JSP-IT applications](#integrations-with-other-jsp-it-applications)
- [Calculation examples](#calculation-examples)
- [Data and privacy](#data-and-privacy)
- [Building from source](#building-from-source)
- [Architecture](#architecture)
- [License](#license)

## Features

- **Expense categories** with colours, shared by all scenarios.
- **Fixed and variable expenses**: fixed amounts paid monthly, quarterly or annually (with the payment month),
  and variable costs as a percentage of revenue. Exclude an expense temporarily to see its effect.
- **VAT**: configurable VAT rates; amounts with or without VAT; VAT-registered businesses count costs without
  the deductible VAT, others with it.
- **Operating costs**: totals per month and per year, average monthly costs and a month-by-month payment profile.
- **Break-even analysis**: break-even revenue per month and year, break-even number of sales from an average sale
  price, contribution margin, margin of safety and a break-even chart.
- **Revenue requirement**: the revenue (with and without VAT) needed for a target profit.
- **Unit costs**: what one hour, piece or delivery costs, counted from the expenses you choose and the hours or units of a
  month. Export the ones you choose for a draft quotation in Quotation Calculator.
- **Scenarios**: keep alternative plans side by side, duplicate a scenario to try a change, and **compare** two
  to four scenarios with differences against a baseline.
- **Charts**: costs by category, payments by month, break-even and scenario comparison, each with a text
  alternative for screen readers.
- **CSV import and export** in Finnish (semicolon, decimal comma) or English format, with a byte order mark for
  Excel, protection against spreadsheet formula injection and line-by-line error reports.
- **PDF summaries** of a scenario and of a comparison, with your company name, key figures, expenses, monthly
  payments, calculation notes and a disclaimer.
- **Exact decimal arithmetic** for all money, with documented [calculation and rounding rules](docs/calculations.md).
- **Finnish and English** interface, number formats and reports; **light, dark and system** themes.
- **Example data**: a small café with three scenarios, to explore the app.

## Screenshots

| | |
|---|---|
| ![Expenses of a scenario with categories, types and monthly amounts](docs/screenshots/expenses.png) | ![Editing an annual expense with VAT and payment month](docs/screenshots/expense-editor.png) |
| Expenses | Expense editor |
| ![Three scenarios with their key figures](docs/screenshots/scenarios.png) | ![Comparison of three scenarios with differences and bar charts](docs/screenshots/compare.png) |
| Scenarios | Scenario comparison |
| ![Overview in Finnish, dark theme](docs/screenshots/overview-dark-fi.png) | ![Expenses in Finnish, dark theme](docs/screenshots/expenses-dark-fi.png) |
| Overview (Finnish, dark theme) | Expenses (Finnish, dark theme) |
| ![Settings in Finnish, dark theme](docs/screenshots/settings-dark-fi.png) | ![Welcome page of a new installation](docs/screenshots/welcome.png) |
| Settings (Finnish, dark theme) | Welcome page |
| ![Cost of an opening hour and of one sale](docs/screenshots/unit-costs.png) | |
| Unit costs | |

## Installation

Download the package for your system from [Releases](https://github.com/JSP-IT/expense-calculator/releases) and check
it against `SHA256SUMS`. The packages include their own Java runtime; nothing else is needed.

| System | Package | How to start |
|---|---|---|
| Windows 10 and 11 (x64) | `ExpenseCalculator-0.2.0-windows-x64.zip` | Extract the folder and run `ExpenseCalculator.exe` |
| macOS 13 or later (Apple Silicon) | `ExpenseCalculator-0.2.0-macos-arm64.dmg` | Open the DMG and drag the app to Applications |
| Linux x64 (Debian, Ubuntu) | `expense-calculator_0.2.0_linux-x64.deb` | `sudo apt install ./expense-calculator_0.2.0_linux-x64.deb` |
| Linux x64 (other distributions) | `ExpenseCalculator-0.2.0-linux-x64.tar.gz` | Extract and run `ExpenseCalculator/bin/ExpenseCalculator` |

**Requirements:** a 64-bit system, about 250 MB of disk space and a screen of at least 1024 × 680 pixels.

The packages are not code-signed in v0.2.0:

- **Windows** SmartScreen may warn about an unknown publisher: choose *More info → Run anyway*.
- **macOS** Gatekeeper blocks unsigned apps on first launch: right-click the app, choose *Open* and confirm, or
  allow it under *System Settings → Privacy & Security*.

Intel Macs and other processor architectures can [build the app from source](#building-from-source).

## Usage

1. **Create a scenario** (*Scenarios → New scenario*): give it a name, the **expected net revenue** per month,
   whether the business is **VAT registered**, the sales VAT rate, a **target profit** and, optionally, the
   **average sale** (price of one sale, customer or hour). Or start with *Load example data*.
2. **Add expenses** (*Expenses → Add expense*):
   - **Fixed**: an amount paid monthly, quarterly or annually, its VAT rate and whether the amount includes VAT.
     For quarterly and annual costs, choose the month of the first payment. The editor shows the monthly amount
     used in the calculations.
   - **Variable**: a percentage of net revenue, for example 31 % for ingredients or 1.2 % for card payment fees.
   - Use **categories** (*Categories*) to group expenses in the charts and reports.
3. **Read the overview**: operating costs, break-even revenue, profit at the expected revenue and the revenue
   needed for the target profit, with charts.
4. **Try alternatives**: *Duplicate* a scenario, change it (a second employee, bigger premises, a price change)
   and **compare** the scenarios side by side.
5. **Count a unit cost** (*Unit costs → Add unit cost*): choose the expenses that belong to it and give the hours or units
   of a month, for example the hours you can invoice. *Export for a quotation* saves the ones you choose as a file for
   [Quotation Calculator](#integrations-with-other-jsp-it-applications).
6. **Export**: a PDF summary of a scenario or a comparison, or the expenses as CSV for a spreadsheet. Import
   expenses from CSV in the same format (see [CSV format](#csv-format)).

### CSV format

The export writes one row per expense. The import accepts the same columns in Finnish or English; only *Name*
and *Type* are required, and unknown columns are ignored. Semicolon-separated files are read with decimal commas.

```csv
Name,Category,Type,Amount,Period,Payment month,VAT %,Amount includes VAT,Percent of revenue,Included,Notes
Rent,Premises,fixed,2400,monthly,1,25.5,no,,yes,
Business insurance,Insurance and fees,fixed,1450,annual,1,0,no,,yes,
Coffee and ingredients,Materials,variable,,,,0,no,31,yes,
```

In Finnish: `Nimi;Kategoria;Tyyppi;Summa;Jakso;Maksukuukausi;Alv %;Summa sisältää alv:n;Prosenttia myynnistä;Mukana;Muistiinpanot`
with the values `kiinteä`/`muuttuva`, `kuukausittain`/`neljännesvuosittain`/`vuosittain` and `kyllä`/`ei`.

If any row has a problem, nothing is imported and the app lists every problem with its line number. Otherwise a **preview**
shows what the file does before anything is saved: which expenses are new, and which ones the scenario already has by name,
with the same or with other values. Choose whether those are left as they are, updated from the file or added once more.

![Preview of a CSV import with new, unchanged and changed expenses](docs/screenshots/import-preview.png)

Cashflow Planner reads and writes the same format: see
[Integrations with other JSP-IT applications](#integrations-with-other-jsp-it-applications).

## Operating Modes and Deployment Options

Expense Calculator works on its own on one computer, without Business Suite, a server or an account. That is the
default and the way everyone uses it.

| Mode | Support | In this app |
|---|---|---|
| Standalone | Supported | The default. Install the package and start the app. |
| Server | Not supported | One person plans on their own computer. Nothing is shared through a server. |
| Local | Not applicable | Meant for apps that run in a browser. This is a desktop app; see Offline. |
| Offline | Supported | Needs no network at all after the package has been downloaded. |
| Isolated | Not applicable | A setting for servers. This app never opens a network connection, so there is nothing to turn off. |
| Headless | Not supported | Planning is done on the screen, and the results already come out as CSV and PDF files. |
| Suite-integrated | Partially supported | Installed from the download page of the suite's dashboard, and exchanges files with Cashflow Planner and Quotation Calculator. There is no shared sign-in and no data connection. |

| | |
|---|---|
| Needs a server | No |
| Internet and local network | Not needed |
| Sign-in | None. Anyone who can use your account on the computer can open the app. |
| Where the data is | In one SQLite file on your computer |
| Data this app owns | Cost scenarios, their expenses, and the expense categories |
| Synchronization | None. Two computers have separate data. |
| Backup and restore | Copy the file while the app is closed; see [Data and privacy](#data-and-privacy) |

### When something is not available

- **No internet**: no effect.
- **The suite's dashboard is away**: no effect; only the download page is there.
- **Cashflow Planner is away**: the exported CSV file waits until you import it.
- **Quotation Calculator is away**: the exported unit cost file waits until you import it.
- **The computer breaks**: the scenarios are lost without a backup. The app does not make one by itself.

### Examples

- **On your own computer**: install the package, load the example data to look around, and make your first scenario.
- **On an encrypted drive**: `EXPENSE_CALCULATOR_DATA_DIR=/media/secure/expenses ./ExpenseCalculator/bin/ExpenseCalculator`
  keeps the database there. On Windows, set the same variable in the system's settings.
- **To a new computer**: install the app there, close it, and copy `expense-calculator.db` from the old computer to the
  data folder of the new one.

**Limits**: one person at a time, and no sharing. Do not open the same database from two computers at once, for example
from a synchronized folder. How the modes work in the whole suite:
[operating modes](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/operating-modes.md).

## Integrations with other JSP-IT applications

The app works without any other application. Its integrations are files that you export and import yourself:

| Application | Integration | Data exchanged | Requirements |
|---|---|---|---|
| Cashflow Planner | Expense CSV, from this app | The expenses of a scenario. The fixed, included ones become planned payments. | Cashflow Planner 0.4.0 or later |
| Quotation Calculator | Unit cost file, from this app | The unit and hourly costs that you choose: name, unit, cost, VAT, and how each was counted | A version of Quotation Calculator that has *Import costs* |
| Cashflow Planner | Expense CSV, to this app | Monthly, quarterly and yearly payments, as fixed expenses | Cashflow Planner 0.1.1 or later |

**Your running costs into the cash plan.** Export the expenses as CSV, in Finnish or English, and choose
*Plan → From Expense Calculator* in [Cashflow Planner](https://github.com/JSP-IT/cashflow-planner). The payments are
monthly, quarterly or yearly, from the *Payment month*, and VAT is added to amounts entered without it, so that the plan
shows what leaves the bank. When your costs change, export and import again: the payments made earlier are updated by the
expense's name, so keep the names unique within a scenario. See
[Importing from Expense Calculator](https://github.com/JSP-IT/cashflow-planner#importing-from-expense-calculator).

**The other way.** Recurring payments that you already have in Cashflow Planner can start a new scenario here: choose
*Plan → To Expense Calculator* there, and import the file into an empty scenario here. The amounts come as they are paid,
with VAT 0 %, so correct the VAT of the expenses where you deduct it. If you import the file again, the preview finds the
expenses by name. An update from the file would then also take its VAT 0 %.

**Your costs into a quotation.** Choose *Unit costs → Export for a quotation* here and *Import costs* in a draft of
[Quotation Calculator](https://github.com/JSP-IT/quotation-calculator). It shows what each cost would change before it
saves anything, and keeps the cost apart from the selling price. Each cost has an identifier that stays when you rename or
recalculate it, so a new file updates the same row. The file has the names of the expenses and their total, but not the
amount of a single expense, such as a person's salary. The format is defined in one place:
[the unit cost file](https://github.com/JSP-IT/quotation-calculator/blob/main/docs/unit-cost-file.md).

- **Settings, sign-in and roles**: none here. Importing in Cashflow Planner needs the right to edit the plan, and importing
  in Quotation Calculator needs a user there.
- **Who owns the data**: each app owns its own. The file is a copy, and neither app changes the other.
- **Limits**: the file has the expenses, not the revenue, VAT registration or target profit of the scenario. Cashflow
  Planner leaves out variable expenses, because it needs an amount and a day. Quotation Calculator does not notice a changed
  cost before you import a new file.

How the apps of the suite work together:
[app connections](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/app-connections.md).

## Calculation examples

The full rules, including VAT and rounding, are in [docs/calculations.md](docs/calculations.md).

**Break-even revenue.** A shop has fixed costs of 4 000 € per month. Goods cost 45 % and card fees 1.5 % of
sales, so 46.5 % of every euro goes to variable costs and 53.5 % is left:

> break-even revenue = 4 000 € ÷ 0.535 = **7 476.64 €** per month

**Revenue for a target profit.** For a profit of 1 500 € per month:

> (4 000 € + 1 500 €) ÷ 0.535 = **10 280.37 €** per month, or 12 901.87 € including 25.5 % VAT

**Break-even sales.** With an average sale of 25 € (without VAT): 7 476.64 ÷ 25 = 299.07, so **300 sales** a
month.

**Quarterly and annual costs.** An annual insurance of 1 200 € and quarterly advertising of 450 € add
100 € + 150 € = **250 €** to the monthly fixed costs. In the *Payments by month* chart the insurance appears in its
payment month and the advertising every third month.

**VAT.** Rent of 1 255 € including 25.5 % VAT costs a VAT-registered business 1 255 ÷ 1.255 = **1 000 €**; a
business that is not VAT registered pays the full 1 255 €.

**Cost of an hour.** Salary, employer contributions, a van and insurance cost 4 670 € a month, and 140 hours can be
invoiced: 4 670 ÷ 140 = **33.3571 €** per hour. This is a cost, not a price.

**Comparing scenarios.** The example café makes 589.67 € a month today. A second employee adds 1 325 € of fixed
costs, but the longer opening hours are expected to bring 4 000 € more revenue, so the profit grows to
1 876.67 €. The break-even revenue rises from 15 596.99 € to 17 626.08 €.

## Data and privacy

- All data is in one SQLite database file on your computer:
  - Windows: `%APPDATA%\JSP-IT\ExpenseCalculator\expense-calculator.db`
  - macOS: `~/Library/Application Support/ExpenseCalculator/expense-calculator.db`
  - Linux: `~/.local/share/expense-calculator/expense-calculator.db` (or under `$XDG_DATA_HOME`)
- To keep the data elsewhere (for example on an encrypted drive), set the environment variable
  `EXPENSE_CALCULATOR_DATA_DIR` to a folder.
- **Backup:** close the app and copy the database file. To restore, close the app and put the copy back. If
  there is also a file that ends with `-wal`, which can stay after a crash, start and close the app once before copying.
  The location is shown under *Settings → Data*.
- The app makes no network connections. Exports are written only where you choose.

See [SECURITY.md](SECURITY.md) for how to report a vulnerability.

## Building from source

Requirements: JDK 21 (for example Eclipse Temurin). The Gradle wrapper downloads Gradle itself.

```bash
./gradlew run                    # start the app
./gradlew test                   # unit, database, CSV, PDF and UI tests
./gradlew checkLicenses          # license check of runtime dependencies
./gradlew screenshots            # render the README screenshots with the example data, Finnish versions in docs/screenshots/fi
./scripts/package.sh             # installation packages for the current system into dist/
```

On Windows, use `gradlew.bat` or Git Bash. `./gradlew packageMsi` also builds an MSI installer if the
[WiX Toolset 3](https://wixtoolset.org/) is installed.

## Architecture

```mermaid
flowchart LR
  UI[Compose Multiplatform UI<br/>Material 3, charts] --> S[AppState]
  S --> R[Repository]
  R --> D[(SQLite file<br/>sqlite-jdbc)]
  S --> C[Calculator<br/>BigDecimal]
  UI --> X[CSV import/export]
  UI --> U[Unit cost file<br/>JSON]
  UI --> P[PDF report<br/>Apache PDFBox]
  P --> C
```

- **Kotlin 2.5 and Compose Multiplatform 1.13** for the desktop UI (Material 3), built with **Gradle** and packaged
  with `jpackage` (through the Compose Gradle plugin) together with a trimmed Java 21 runtime.
- `domain/`: the model and the [Calculator](src/main/kotlin/fi/jspit/expensecalculator/domain/Calculator.kt),
  pure functions with exact decimal arithmetic.
- `data/`: SQLite storage with numbered migrations in `src/main/resources/db`, the repository (bound parameters
  only), settings, the data folder and the example data.
- `io/`: CSV import and export, the unit cost file, and PDF reports drawn with Apache PDFBox and the standard Helvetica font.
- `i18n/`: English and Finnish texts behind one interface (a missing translation does not compile) and number
  formats and parsing for both languages.
- `ui/`: screens, dialogs, charts drawn on a Canvas, and the light and dark themes.

```
expense-calculator/
├── src/main/kotlin/…/   domain, data, io, i18n, ui, Main.kt
├── src/main/resources/  database migrations
├── src/test/kotlin/…/   tests and the screenshot renderer
├── packaging/           application icons
├── scripts/package.sh   platform packages
└── docs/                calculation rules, dependency licenses, screenshots
```

Contributions are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE). All libraries shipped with the app use the Apache License 2.0; the packages also include an
OpenJDK runtime (GPL-2.0 with the Classpath Exception). See [docs/dependency-licenses.md](docs/dependency-licenses.md).
