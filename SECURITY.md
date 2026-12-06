# Security policy

## Reporting a vulnerability

Please **do not open a public issue** for security problems. Report them privately through GitHub's
[private vulnerability reporting](https://github.com/JSP-IT/expense-calculator/security/advisories/new) for this
repository. Include the affected version, your operating system, a description and, if possible, steps to
reproduce.

We aim to acknowledge reports within 5 business days and will agree on a fix and disclosure timeline with you.

## Supported versions

| Version | Supported |
| --- | --- |
| 0.1.x | Yes |

## Scope

Expense Calculator is a single-user desktop application without network features. Of particular interest:
formula injection through CSV exports, crashes or resource exhaustion caused by an imported CSV file, SQL
injection, files written outside the location the user chose, and data readable by other users of the same
computer.

## How the application protects your data

- **Local only:** the app makes no network connections and has no telemetry. Data never leaves the computer
  unless you export it.
- **Storage:** all data is in one SQLite file in your user profile. On macOS and Linux the file is created with
  `0600` permissions; on Windows it is in your own `%APPDATA%` folder. SQL uses bound parameters only.
- **Input validation:** amounts, percentages, names and notes are validated for range, number of decimals and
  length both in the editor and in the repository.
- **CSV import:** files are limited to 5 MB and 2 000 rows, every row is validated before anything is saved and
  an import with any problem changes nothing.
- **CSV export:** values that a spreadsheet would run as a formula (starting with `=`, `+`, `-`, `@`, tab or
  carriage return) are prefixed with an apostrophe.
- **Packages:** release packages are built by GitHub Actions from the tagged source and published with SHA-256
  checksums.

## Recommendations

- Verify downloaded packages against `SHA256SUMS`.
- The database file is not encrypted. If the figures are confidential, use full-disk encryption or set
  `EXPENSE_CALCULATOR_DATA_DIR` to an encrypted folder, and protect your backups in the same way.
- Keep the app up to date; each release includes an updated Java runtime.

## Known limitations

- The packages are not code-signed in v0.1.0.
- There is no password protection inside the app; anyone who can use your operating system account can open the
  data.
