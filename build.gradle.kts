import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

group = "fi.jspit"
version = "0.1.1"

kotlin {
    jvmToolchain(21)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    // The Compose runtime with the native graphics library (Skiko) of the operating system that builds the app.
    // Each platform's package is built on that platform in CI.
    @Suppress("DEPRECATION")
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.sqlite.jdbc)
    implementation(libs.pdfbox)

    testImplementation(kotlin("test"))
    testImplementation(libs.compose.ui.test)
}

tasks.test {
    useJUnitPlatform()
    // Fixed locale and time zone so formatting tests do not depend on the machine.
    systemProperty("user.language", "en")
    systemProperty("user.country", "GB")
    systemProperty("user.timezone", "Europe/Helsinki")
    systemProperty("java.awt.headless", "true")
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

/**
 * Fails when a runtime dependency (everything shipped in the app) has a license that is not on the MIT-compatible
 * allow list. Licenses are read from the POM files, following parent POMs. Writes build/reports/licenses.txt.
 */
tasks.register("checkLicenses") {
    group = "verification"
    description = "Checks that runtime dependencies use MIT-compatible licenses."
    notCompatibleWithConfigurationCache("Resolves POM files of dependencies while running")
    val report = layout.buildDirectory.file("reports/licenses.txt")
    doLast {
        val allowed = listOf("apache", "mit", "bsd", "public domain", "unlicense", "eclipse distribution license")
        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        }
        fun pomOf(id: String): org.w3c.dom.Element? = runCatching {
            val conf = configurations.detachedConfiguration(dependencies.create("$id@pom")).apply { isTransitive = false }
            factory.newDocumentBuilder().parse(conf.singleFile).documentElement
        }.getOrNull()
        fun child(e: org.w3c.dom.Element, name: String): org.w3c.dom.Element? {
            val nodes = e.childNodes
            for (i in 0 until nodes.length) {
                val n = nodes.item(i)
                if (n is org.w3c.dom.Element && n.tagName == name) return n
            }
            return null
        }
        fun licenses(id: String, depth: Int = 0): List<String> {
            val pom = pomOf(id) ?: return emptyList()
            val own = child(pom, "licenses")?.getElementsByTagName("name")?.let { list ->
                (0 until list.length).map { list.item(it).textContent.trim() }
            }.orEmpty()
            if (own.isNotEmpty() || depth > 4) return own
            val parent = child(pom, "parent") ?: return emptyList()
            val pid = listOf("groupId", "artifactId", "version").joinToString(":") { child(parent, it)?.textContent?.trim().orEmpty() }
            return licenses(pid, depth + 1)
        }
        val modules = configurations.getByName("runtimeClasspath").resolvedConfiguration.resolvedArtifacts
            .map { it.moduleVersion.id }
            .distinctBy { "${it.group}:${it.name}" }
            .sortedBy { "${it.group}:${it.name}" }
        val rows = modules.map { m -> "${m.group}:${m.name}:${m.version}" to licenses("${m.group}:${m.name}:${m.version}") }
        val bad = rows.filter { (_, l) -> l.isEmpty() || l.none { name -> allowed.any { name.lowercase().contains(it) } } }
        val file = report.get().asFile
        file.parentFile.mkdirs()
        file.writeText(rows.joinToString("\n") { (id, l) -> "$id\t${l.joinToString("; ").ifEmpty { "UNKNOWN" }}" } + "\n")
        val counts = rows.groupingBy { (_, l) -> l.firstOrNull() ?: "UNKNOWN" }.eachCount()
        println("Checked ${rows.size} runtime packages: $counts")
        if (bad.isNotEmpty()) {
            throw GradleException("Licenses not on the allow list:\n" + bad.joinToString("\n") { (id, l) -> "  $id: ${l.ifEmpty { listOf("UNKNOWN") }}" })
        }
    }
}

/** Renders the README screenshots with sample data: ./gradlew screenshots */
tasks.register<JavaExec>("screenshots") {
    group = "documentation"
    description = "Renders the README screenshots into docs/screenshots and their Finnish versions into docs/screenshots/fi."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass.set("fi.jspit.expensecalculator.ScreenshotsKt")
    args(layout.projectDirectory.dir("docs/screenshots").asFile.absolutePath)
    systemProperty("java.awt.headless", "true")
}

compose.desktop {
    application {
        mainClass = "fi.jspit.expensecalculator.MainKt"
        jvmArgs("-Dfile.encoding=UTF-8")

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "ExpenseCalculator"
            packageVersion = "0.1.1"
            description = "Business expense, operating cost and break-even calculator"
            vendor = "JSP-IT Solutions Oy"
            copyright = "Copyright (c) 2026 JSP-IT Solutions Oy. MIT License."
            licenseFile.set(project.file("LICENSE"))
            modules("java.instrument", "java.sql", "jdk.unsupported")

            windows {
                menuGroup = "JSP-IT"
                shortcut = true
                // Keeps upgrades of the MSI installing over the previous version.
                upgradeUuid = "6f4f3c1e-2f0b-4c38-9d55-1c4e7a52b9d1"
                iconFile.set(project.file("packaging/icon.ico"))
            }
            macOS {
                bundleID = "fi.jspit.expensecalculator"
                // macOS bundle versions must start with a number greater than zero, so 0.x.y is written as 1.x.y
                // in the bundle metadata only. The app itself shows the real version.
                val (major, minor, patch) = version.toString().split(".").map(String::toInt)
                packageVersion = "${major + 1}.$minor.$patch"
                iconFile.set(project.file("packaging/icon.icns"))
            }
            linux {
                packageName = "expense-calculator"
                menuGroup = "Office"
                iconFile.set(project.file("packaging/icon.png"))
            }
        }
    }
}
