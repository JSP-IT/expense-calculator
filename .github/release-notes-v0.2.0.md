Expense Calculator 0.2.0 counts unit costs for quotations and shows what a CSV import would change before it saves anything.

## Added

- **Unit costs**: count what one hour, piece or delivery costs from the expenses you choose, and **export the costs for a quotation**. Quotation Calculator imports the file into a draft, where the cost stays apart from the selling price. The file tells the unit, the currency, whether VAT is included, and how each cost was counted. A backup made before the update can still be opened: the database gets the new tables when the app starts.
- **A preview of the CSV import.** Before anything is saved, the app shows which expenses are new and which ones the scenario already has by name, and what differs. Leave those as they are, update them from the file or add them once more. Before, importing the same file twice made every expense twice.

## Changed

- The README tells which operating modes there are and what happens when something is not available. It also tells that the expense CSV goes both ways with Cashflow Planner, and how the two directions differ.

## Fixed

- A quotation mark that is never closed in a CSV file is reported with its line. Before, the rows after it were lost without a word.
- The problems of a CSV file say what is wrong when a payment month is not from 1 to 12, a column is missing or the file is empty.

## Installation

- **Windows 10/11 (x64):** extract `ExpenseCalculator-0.2.0-windows-x64.zip` and run `ExpenseCalculator.exe`.
- **macOS 13 or later (Apple Silicon):** open `ExpenseCalculator-0.2.0-macos-arm64.dmg` and drag the app to Applications. The app is not signed: on first launch, right-click it and choose *Open*.
- **Linux x64:** `sudo apt install ./expense-calculator_0.2.0_linux-x64.deb`, or extract `ExpenseCalculator-0.2.0-linux-x64.tar.gz` and run `ExpenseCalculator/bin/ExpenseCalculator`.

The packages include a Java runtime. Verify downloads with `SHA256SUMS`. Your data is stored separately from the app, so it is kept when you replace an older version; the database gets the new tables at the first start.
