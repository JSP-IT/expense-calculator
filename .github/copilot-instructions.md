# Instructions for developers and AI agents

Expense Calculator is a desktop app (Kotlin, Compose Multiplatform, SQLite) for operating costs, break-even and
profitability of a small business. It is one of the Business Suite apps.

## Build and test

```bash
EXPENSE_CALCULATOR_DATA_DIR=/tmp/ec ./gradlew run   # start with a separate test database
./gradlew test checkLicenses                        # what CI runs
./gradlew screenshots                               # after a change to the interface
```

JDK 21 is needed. Details: [CONTRIBUTING.md](../CONTRIBUTING.md).

## Lasting rules

- **Works alone**, without the suite, a server or an account.
- **Operating modes**: standalone and offline. Do not add a server, a sign-in, synchronization, a command-line tool or a
  PWA without a decision by the maintainers.
- **No network at all.** There is no gate for outbound connections and no `ISOLATED_MODE`, because nothing connects
  anywhere. Do not add HTTP code, telemetry, update checks, or fonts or other content from the web.
- **Data**: the app owns scenarios, expenses and categories in its own SQLite file. No shared database and no two-way
  synchronization.
- **The expense CSV is a contract** with Cashflow Planner, in both directions (`io/Csv.kt`). Do not rename columns or
  change their values. Cashflow Planner recognises an expense by its name.
- **The unit cost file is a contract** with Quotation Calculator (`io/UnitCostFile.kt`). It is defined only in that app's
  [docs/unit-cost-file.md](https://github.com/JSP-IT/quotation-calculator/blob/main/docs/unit-cost-file.md), and
  `src/test/resources/unit-costs-v1.json` is the same file in both repositories. The identifier of a cost never changes.
- **Integrations are optional** and never advertised before they exist. If the app ever sends records to another app, it
  must go one way, with stable ids and an idempotency key.
- **Money and percentages** are `BigDecimal`, never `Double`, and rounded only for display and export. A changed rule
  changes [docs/calculations.md](../docs/calculations.md) too.
- **Released database migrations** are never edited: add the next one.
- **Texts** in English and Finnish, always both, in `i18n/Strings.kt`: a missing one does not compile.
- **Accessibility**: everything works with the keyboard, icons and charts have a description, and nothing is told by
  colour alone. Check the light and dark themes.

## In the same change

- Tests for the changed behaviour, and a line under *Unreleased* in [CHANGELOG.md](../CHANGELOG.md).
- When a mode or an integration changes: the README sections *Operating Modes and Deployment Options* and
  *Integrations with other JSP-IT applications* with their tables, and the suite's registry (`internal/modules` in
  [jsp-business-suite](https://github.com/JSP-IT/jsp-business-suite)).
- Commit messages are plain English sentences, with no `Co-authored-by` or AI attribution lines.

## Rules of the whole suite

- [New app checklist](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/new-app-checklist.md)
- [Operating modes](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/operating-modes.md)
- [Data ownership](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/data-ownership.md)
- [Integration contract](https://github.com/JSP-IT/jsp-business-suite/blob/main/docs/integration.md)
