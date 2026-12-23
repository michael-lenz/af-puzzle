import com.android.build.api.artifact.SingleArtifact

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
