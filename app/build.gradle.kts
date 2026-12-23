import com.android.build.api.artifact.SingleArtifact
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "space.nullvector.afpuzzle"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "space.nullvector.afpuzzle"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            // A second language made up by the build from every English text, in the debug package
            // alone: a test shows with it that no text of the screen is left in the code (REQ-0029).
            isPseudoLocalesEnabled = true
        }
    }

    buildFeatures {
        compose = true
    }

    // The acceptance tests are compiled with the unit tests (ADR-0015, point 8).
    sourceSets {
        getByName("test") {
            kotlin.directories.add("../acceptance/kotlin")
        }
    }

    testOptions {
        // Robolectric reads the app's resources and manifest.
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(project(":game"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.activity.compose)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}

// What the unit tests read of the build itself: the manifest of the built app (REQ-0031), the
// libraries in its package and the build files, which name the repositories (REQ-0030).
androidComponents {
    onVariants(selector().withName("debug")) { variant ->
        val manifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        val libraries = provider {
            listOf("debugRuntimeClasspath", "releaseRuntimeClasspath").flatMap { name ->
                val classpath = configurations.getByName(name)
                val resolved = classpath.incoming.resolutionResult.allComponents
                    .map { it.id }
                    .filterNot { it is ProjectComponentIdentifier }
                    .map { it.displayName }
                // A file added as a dependency has no coordinates and is listed by its name.
                val files = classpath.allDependencies.filterIsInstance<FileCollectionDependency>()
                    .flatMap { dependency -> dependency.files.map { it.name } }
                resolved + files
            }.distinct().sorted().joinToString(",")
        }
        val buildFiles = rootProject.fileTree(rootDir) {
            include("**/*.gradle", "**/*.gradle.kts")
            exclude("**/build/**", ".gradle/**")
        }
        val root = rootDir.absolutePath
        tasks.withType<Test>().matching { it.name == "testDebugUnitTest" }.configureEach {
            inputs.file(manifest)
            inputs.property("libraries", libraries)
            inputs.files(buildFiles)
            inputs.files(rootProject.fileTree("acceptance/kotlin"))
            jvmArgumentProviders.add(
                CommandLineArgumentProvider {
                    listOf(
                        "-DmergedManifest=${manifest.get().asFile.absolutePath}",
                        "-DshippedLibraries=${libraries.get()}",
                        "-DprojectDirectory=$root",
                    )
                },
            )
        }
    }
}

// The project's check compiles the acceptance tests and runs none of them (ADR-0015, point 1).
tasks.withType<Test>().matching { it.name.endsWith("UnitTest") }.configureEach {
    exclude("acceptance/**")
}

// gradle testAcceptance: a run with the project's configuration, of the package acceptance.delivered,
// and one for each acceptance/configurations/<name>.json, which stands in the place of
// game-config.json, of the package acceptance.<name> (ADR-0015, points 11 and 12).
val acceptanceConfigurations = rootProject.layout.projectDirectory.dir("acceptance/configurations")
val configurationNames = acceptanceConfigurations.asFile.listFiles().orEmpty()
    .filter { it.extension == "json" }
    .map { it.nameWithoutExtension }
    .sorted()
require("delivered" !in configurationNames) { "acceptance/configurations/delivered.json: the name is taken" }
val acceptanceRuns = listOf("delivered") + configurationNames
val acceptanceResults = layout.buildDirectory.dir("test-results/testAcceptance")

val acceptanceTasks = acceptanceRuns.map { run ->
    val configuration = if (run in configurationNames) {
        tasks.register<Sync>("acceptanceConfiguration_$run") {
            from(acceptanceConfigurations.file("$run.json")) { rename { "game-config.json" } }
            into(layout.buildDirectory.dir("acceptance-configurations/$run"))
        }
    } else {
        null
    }
    tasks.register<Test>("testAcceptance_$run") {
        // Run as the unit tests of the debug package are.
        val unitTests = tasks.getByName<Test>("testDebugUnitTest")
        testClassesDirs = unitTests.testClassesDirs
        // The first file of a name on the classpath is the one read.
        classpath = if (configuration == null) unitTests.classpath else files(configuration) + unitTests.classpath
        javaLauncher = unitTests.javaLauncher
        jvmArgs = unitTests.jvmArgs
        systemProperties(unitTests.systemProperties)
        include("acceptance/$run/**")
        // Every run finishes; testAcceptance fails for them all.
        ignoreFailures = true
        doNotTrackState("The acceptance tests run anew at each call.")
        reports.junitXml.outputLocation = acceptanceResults.map { it.dir(run) }
        reports.html.outputLocation = layout.buildDirectory.dir("reports/tests/testAcceptance/$run")
    }
}

tasks.register("testAcceptance") {
    group = "verification"
    description = "Runs the acceptance tests under acceptance/."
    dependsOn(acceptanceTasks)
    val runs = acceptanceRuns
    val results = acceptanceResults
    doLast {
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val failed = runs.flatMap { run ->
            results.get().dir(run).asFile.listFiles().orEmpty().filter { it.extension == "xml" }.flatMap { report ->
                val cases = parser.parse(report).getElementsByTagName("testcase")
                (0 until cases.length).map { cases.item(it) as Element }
                    .filter { it.getElementsByTagName("failure").length > 0 }
                    .map { "${it.getAttribute("classname")}.${it.getAttribute("name")}" }
            }
        }
        if (failed.isNotEmpty()) {
            throw GradleException("Failed acceptance tests:\n" + failed.sorted().joinToString("\n"))
        }
    }
}
