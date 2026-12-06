# Dependency license review

Expense Calculator is released under the [MIT License](../LICENSE). Before choosing MIT, the licenses of everything
that is distributed with the application were reviewed: the libraries on the runtime classpath and the Java runtime
that the installation packages include.

## Libraries

`./gradlew checkLicenses` reads the license of every runtime dependency from its Maven POM (following parent POMs),
writes the list to `build/reports/licenses.txt` and fails if a license is not on the allow list (Apache, MIT, BSD,
public domain, Unlicense, EDL). CI runs it on every change.

| License | Packages | Compatible with MIT distribution |
|---|---|---|
| Apache-2.0 | 58: Kotlin standard library, kotlinx-coroutines, Compose Multiplatform (runtime, UI, foundation, Material 3, icons), AndroidX libraries, Skiko, Apache PDFBox, FontBox, Apache Commons Logging, sqlite-jdbc, JSpecify, JetBrains annotations | Yes (keep the NOTICE files; the packages include them in their JARs) |

Libraries that contain native code or bundled third-party code:

- **Skiko** (Apache-2.0) includes the **Skia** graphics library, licensed under BSD-3-Clause.
- **sqlite-jdbc** (Apache-2.0) includes **SQLite**, which is in the public domain.

There are no copyleft (GPL, LGPL, AGPL, MPL) or unknown licenses among the libraries. Test and build tools
(JUnit, the Compose test library, the Gradle plugins) are not distributed.

## Java runtime in the packages

The ZIP, DMG, DEB and tar.gz packages contain a trimmed Java runtime created by `jlink`/`jpackage` from the Eclipse
Temurin build of OpenJDK used in CI. OpenJDK is licensed under **GPL-2.0 with the Classpath Exception**, which allows
distributing it together with applications under other licenses; the license texts are included in the runtime's
`legal` folder inside the package.

## Fonts and icons

The app uses the operating system's fonts and does not ship font files. PDF reports use the standard PDF font
Helvetica, which is referenced by name and not embedded. Icons come from the Material icons library (Apache-2.0);
the app icon is drawn in code.

Last reviewed for v0.1.0.
