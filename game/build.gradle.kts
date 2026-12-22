import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The rules of the game, plain Kotlin with no Android dependency (ADR-0002).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

tasks.test {
    // The output of a failed test says what was wrong, such as the key and the rule an invalid
    // configuration breaks (ADR-0005, point 5).
    testLogging {
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    // A test reads the example of the configuration's documentation.
    val documentation = rootProject.layout.projectDirectory.file("docs/configuration.md")
    inputs.file(documentation)
    systemProperty("configurationDocumentation", documentation.asFile.absolutePath)
}

// The project's check runs this name in every module that has it (ADR-0002, point 6).
tasks.register("testDebugUnitTest") {
    dependsOn(tasks.test)
}
