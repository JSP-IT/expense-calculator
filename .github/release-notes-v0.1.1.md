Maintenance release: updates the SQLite library. No visible changes; updating is recommended but not urgent.

## Changes

- **sqlite-jdbc 3.55.0.0** (was 3.54.1.0), with SQLite 3.55.0 and fixes for reading 64-bit integers and for native SQL functions.
- The README tells how Cashflow Planner imports the expense CSV. The CSV format is unchanged.

## Installation

- **Windows 10/11 (x64):** extract `ExpenseCalculator-0.1.1-windows-x64.zip` and run `ExpenseCalculator.exe`.
- **macOS 13 or later (Apple Silicon):** open `ExpenseCalculator-0.1.1-macos-arm64.dmg` and drag the app to Applications. The app is not signed: on first launch, right-click it and choose *Open*.
- **Linux x64:** `sudo apt install ./expense-calculator_0.1.1_linux-x64.deb`, or extract `ExpenseCalculator-0.1.1-linux-x64.tar.gz` and run `ExpenseCalculator/bin/ExpenseCalculator`.

The packages include a Java runtime. Verify downloads with `SHA256SUMS`. Your data is stored separately from the app, so it is kept when you replace 0.1.0 with 0.1.1.
