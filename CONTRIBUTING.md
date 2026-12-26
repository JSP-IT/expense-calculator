# Contributing

Thank you for helping to improve Expense Calculator. Bug reports, translations, documentation and code are all
welcome.

## Reporting issues

- Search the existing issues first.
- For bugs, describe what you did, what you expected and what happened, and include the version and operating
  system. For calculation problems, include the values you entered (an exported CSV of the expenses helps) and the
  result you expected.
- Report security problems privately as described in [SECURITY.md](SECURITY.md), not in public issues.

## Development setup

Requirements: JDK 21. The Gradle wrapper downloads Gradle.

```bash
./gradlew run            # start the app (uses your normal data folder)
EXPENSE_CALCULATOR_DATA_DIR=/tmp/ec ./gradlew run   # start with a separate test database
```

## Before you open a pull request

```bash
./gradlew test checkLicenses
```

CI runs the same on Linux and builds the installation packages on Windows, macOS and Linux. If you change the
user interface, run `./gradlew screenshots` and include the updated images in `docs/screenshots`. The same run
renders Finnish versions of the English screenshots, with the same example data in Finnish, into
`docs/screenshots/fi` under the same file names.

## Guidelines

The lasting rules of the app, for people and for AI agents, are in
[.github/copilot-instructions.md](.github/copilot-instructions.md); [AGENTS.md](AGENTS.md) points to the same file.

- **Small, focused pull requests** with a clear description of the change and why it is needed.
- **Tests:** add or update tests with every behaviour change.
- **Calculations:** keep `domain/Calculator.kt` free of I/O and UI code. Use `BigDecimal` for money and
  percentages, never `Double`. Round only for display and export. Every change to a rule needs a unit test and an
  update to [docs/calculations.md](docs/calculations.md).
- **Database changes:** add a new numbered migration in `src/main/resources/db` (for example
  `002_add_budgets.sql`) and list it in `Database.MIGRATIONS`. Never edit a released migration. Use bound
  parameters only.
- **Translations:** every user-visible text goes into the `Strings` interface with both `En` and `Fi`
  implementations in `i18n/Strings.kt`; a missing translation does not compile. Format numbers, money and dates
  with `Formats`.
- **Accessibility:** keep everything keyboard-operable, give icons and charts a content description, and never
  communicate meaning with colour alone.
- **Dependencies:** avoid new dependencies where possible. New runtime dependencies must have an MIT-compatible
  license (`./gradlew checkLicenses`); update [docs/dependency-licenses.md](docs/dependency-licenses.md).
- **Warnings:** the build treats Kotlin warnings as errors.
- **Changelog:** add a line under *Unreleased* in [CHANGELOG.md](CHANGELOG.md).

## License

By contributing, you agree that your contributions are licensed under the [MIT License](LICENSE).
