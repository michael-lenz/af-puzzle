package space.nullvector.afpuzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** What the app may ship and where the build may look for it (ADR-0001, point 5). */
class DependenciesTest {
    // The libraries of ADR-0001 point 5 and what they bring along.
    private val allowedLibraries = listOf(
        Regex("androidx\\..*"),
        Regex("org\\.jetbrains\\.kotlin:kotlin-stdlib.*"),
        Regex("org\\.jetbrains\\.kotlinx:kotlinx-(coroutines|serialization)-.*"),
        // Brought along by the above.
        Regex("org\\.jetbrains:annotations:.*"),
        Regex("org\\.jspecify:jspecify:.*"),
        Regex("com\\.google\\.guava:listenablefuture:.*"),
    )

    private val allowedRepositories = setOf("google()", "mavenCentral()", "gradlePluginPortal()")

    private fun libraryOutsideTheList(library: String) = allowedLibraries.none { it.matches(library) }

    /** What [buildFile] names as a source of plugins and libraries beyond the allowed repositories. */
    private fun repositoriesOutsideTheList(buildFile: String): List<String> {
        val code = buildFile.replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
            .lines().joinToString("\n") { it.replace(Regex("(?<!:)//.*"), "") }
        val elsewhere = Regex("\\b(maven|ivy|flatDir|mavenLocal|jcenter|exclusiveContent|includeBuild)\\s*[({]|\\bapply\\s*\\(\\s*from")
            .findAll(code).map { it.value }.toList()
        val inBlocks = Regex("\\brepositories\\s*\\{").findAll(code).flatMap { opening ->
            var depth = 1
            var end = opening.range.last + 1
            while (depth > 0) {
                if (code[end] == '{') depth++
                if (code[end] == '}') depth--
                end++
            }
            code.substring(opening.range.last + 1, end - 1).split('\n', ';')
                .map { it.trim() }.filter { it.isNotEmpty() && it !in allowedRepositories }
        }.toList()
        return elsewhere + inBlocks
    }

    // REQ-0030
    @Test
    fun thePackageHoldsNoLibraryOutsideTheList() {
        val shipped = checkNotNull(System.getProperty("shippedLibraries")).split(',')
        assertTrue("the classpath was not read", shipped.any { it.startsWith("androidx.compose.foundation:") })
        assertEquals(emptyList<String>(), shipped.filter(::libraryOutsideTheList))
    }

    // REQ-0030
    @Test
    fun theBuildNamesNoRepositoryOutsideTheList() {
        val root = File(checkNotNull(System.getProperty("projectDirectory")))
        val buildFiles = root.walk()
            .onEnter { it.name != "build" && it.name != ".gradle" }
            .filter { it.name.endsWith(".gradle") || it.name.endsWith(".gradle.kts") }
            .toList()
        assertTrue("the build files were not found", buildFiles.any { it.name == "settings.gradle.kts" })
        val outside = buildFiles.flatMap { file ->
            repositoriesOutsideTheList(file.readText()).map { "${file.relativeTo(root)}: $it" }
        }
        assertEquals(emptyList<String>(), outside)
    }

    // REQ-0030: the two tests above do fail for what is outside the lists.
    @Test
    fun aLibraryAndARepositoryOutsideTheListsAreFound() {
        assertTrue(libraryOutsideTheList("com.google.android.gms:play-services-ads:23.0.0"))
        assertTrue(libraryOutsideTheList("vendored.jar"))
        listOf(
            "repositories {\n    google()\n    maven(\"https://example.org\")\n}",
            "repositories { jcenter() }",
            "repositories {\n    maven { url = uri(\"https://example.org\") }\n}",
            "apply(from = \"https://example.org/x.gradle\")",
        ).forEach { assertTrue(it, repositoriesOutsideTheList(it).isNotEmpty()) }
    }
}
