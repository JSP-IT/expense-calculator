First release of Expense Calculator: a desktop application for Windows, macOS and Linux for business expenses, operating costs, break-even analysis and comparing plans. All data stays in one file on your own computer.

## Highlights

- **Fixed and variable expenses:** fixed costs paid monthly, quarterly or annually with a payment month, and variable costs as a percentage of revenue. Exclude an expense to see its effect.
- **VAT handled correctly:** amounts with or without VAT, configurable VAT rates, and the right cost for VAT-registered and non-registered businesses.
- **Key figures:** operating costs per month and year, break-even revenue and number of sales, contribution margin, margin of safety, profit and the revenue needed for a target profit.
- **Scenarios and comparison:** keep alternative plans, duplicate one to try a change, and compare up to four side by side with the differences.
- **Charts:** costs by category, payments by month, break-even and scenario comparison.
- **PDF and CSV:** PDF summaries of a scenario or a comparison, and CSV export and import in Finnish or English format.
- **Exact arithmetic:** decimal arithmetic for all money, with documented calculation and rounding rules.
- **Finnish and English, light and dark,** and example data of a small café to explore the app.

## Installation

- **Windows 10/11 (x64):** extract `ExpenseCalculator-0.1.0-windows-x64.zip` and run `ExpenseCalculator.exe`.
- **macOS 13 or later (Apple Silicon):** open `ExpenseCalculator-0.1.0-macos-arm64.dmg` and drag the app to Applications. The app is not signed: on first launch, right-click it and choose *Open*.
- **Linux x64:** `sudo apt install ./expense-calculator_0.1.0_linux-x64.deb`, or extract `ExpenseCalculator-0.1.0-linux-x64.tar.gz` and run `ExpenseCalculator/bin/ExpenseCalculator`.

The packages include a Java runtime. Verify downloads with `SHA256SUMS`. Intel Macs can build the app from source with JDK 21 (`./gradlew run`).

## Notes

- The figures are estimates for planning, not certified accounting, financial or tax advice.
- The packages are not code-signed, so Windows SmartScreen and macOS Gatekeeper may warn on first launch.
