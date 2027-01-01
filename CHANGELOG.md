# Changelog

All notable changes to this project are documented in this file. The format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.2.0] - 2027-01-01

### Added

- **Unit costs**: count what one hour, piece or delivery costs from the expenses you choose, and **export the costs for a
  quotation**. Quotation Calculator imports the file into a draft, where the cost stays apart from the selling price. The file
  tells the unit, the currency, whether VAT is included, and how each cost was counted. A backup made before the update can
  still be opened: the database gets the new tables when the app starts.
- **A preview of the CSV import.** Before anything is saved, the app shows which expenses are new and which ones the scenario
  already has by name, and what differs. Leave those as they are, update them from the file or add them once more. Before,
  importing the same file twice made every expense twice.

### Changed

- The README tells which operating modes there are and what happens when something is not available. It also tells that
  the expense CSV goes both ways with Cashflow Planner, and how the two directions differ.

### Fixed

- A quotation mark that is never closed in a CSV file is reported with its line. Before, the rows after it were lost without
  a word.
- The problems of a CSV file say what is wrong when a payment month is not from 1 to 12, a column is missing or the file is
  empty.

## [0.1.1] - 2026-12-13

### Added

- CI writes the resolved runtime dependencies to a `gradle.lockfile` and checks them for known vulnerabilities with
  OSV-Scanner.
- The README tells how Cashflow Planner imports the expense CSV as planned payments, and imports it again to update
  them. The CSV format is unchanged.

### Changed

- Updated sqlite-jdbc from 3.54.1.0 to 3.55.0.0 (SQLite 3.55.0, with fixes for 64-bit integer reads and native
  SQL functions). No visible changes.

## [0.1.0] - 2026-12-05

### Added

- Desktop application for Windows, macOS and Linux built with Kotlin and Compose Multiplatform.
- Expense categories with colours.
- Fixed expenses paid monthly, quarterly or annually with a payment month, and variable expenses as a percentage
  of revenue. Expenses can be excluded from the calculations without deleting them.
- VAT handling with configurable VAT rates, amounts with or without VAT and VAT-registered or not registered
  businesses.
- Operating costs per month and per year, and a month-by-month payment profile.
- Break-even revenue, break-even number of sales, contribution margin, margin of safety and the revenue needed
  for a target profit.
- Scenarios: create, edit, duplicate, delete and compare two to four scenarios side by side.
- Charts for costs by category, payments by month, break-even and scenario comparison, with text alternatives.
- CSV export and import in Finnish and English formats with formula-injection protection and line-by-line
  validation.
- PDF summaries of a scenario and a scenario comparison.
- Finnish and English user interface; light, dark and system themes.
- Example data of a small café with three scenarios.
- Local SQLite storage with migrations; the data folder can be changed with `EXPENSE_CALCULATOR_DATA_DIR`.
- Installation packages: Windows ZIP, macOS DMG and ZIP, Linux DEB and tar.gz, each with a Java runtime.

[Unreleased]: https://github.com/JSP-IT/expense-calculator/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/JSP-IT/expense-calculator/compare/v0.1.1...v0.2.0
[0.1.1]: https://github.com/JSP-IT/expense-calculator/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/JSP-IT/expense-calculator/releases/tag/v0.1.0
