package space.nullvector.afpuzzle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** An acceptance test meets the app by its screen alone (ADR-0015, point 9). */
class AcceptanceTestsCodeTest {
    /** The package of both modules; alone between quotes it is the application id. */
    private val code = "space.nullvector.afpuzzle"

    private fun usesTheCode(source: String): Boolean = source
        .replace("\"$code\"", "")
        .replace("`", "")
        .replace(Regex("\\s*\\.\\s*"), ".")
        .contains(code)

    @Test
    fun noFileUnderAcceptanceUsesTheCodeOfTheApp() {
        val root = File(checkNotNull(System.getProperty("projectDirectory")), "acceptance/kotlin")
        val files = root.walk().filter { it.isFile }.toList()
        assertTrue("no acceptance test was found", files.isNotEmpty())
        assertEquals(emptyList<String>(), files.filter { usesTheCode(it.readText()) }.map { it.relativeTo(root).path })
    }

    // The test above does fail for a file that uses the code.
    @Test
    fun aUseOfTheCodeIsFoundAndTheApplicationIdIsNot() {
        assertTrue(usesTheCode("import space.nullvector.afpuzzle.MainActivity"))
        assertTrue(usesTheCode("package space.nullvector.afpuzzle"))
        assertTrue(usesTheCode("val size = space.nullvector.`afpuzzle`\n    .game.Cell(0, 0)"))
        assertTrue(usesTheCode("Class.forName(\"space.nullvector.afpuzzle.MainActivity\")"))
        assertFalse(usesTheCode("const val APPLICATION_ID = \"space.nullvector.afpuzzle\""))
    }
}
