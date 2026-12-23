package space.nullvector.afpuzzle

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import space.nullvector.afpuzzle.game.Cell
import java.io.File

/**
 * Every text of the app with a second language added: the made-up one the debug build derives from
 * the English resources, each of whose texts stands in square brackets. A text left in the code
 * would have none.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-rXA")
class TranslationTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val context = RuntimeEnvironment.getApplication()

    /** Every text on the screen, those a screen reader alone tells among them. */
    private fun texts(): List<String> {
        settle()
        rule.waitForIdle()
        return rule.onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node ->
                node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                    node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                    listOfNotNull(node.config.getOrNull(SemanticsProperties.StateDescription))
            }
    }

    private fun assertTranslated(vararg ids: Int) {
        val shown = texts()
        assertEquals(emptyList<String>(), shown.filterNot { it.startsWith("[") })
        ids.forEach { id ->
            // The text without its values, up to the first of them.
            val start = context.resources.getString(id).substringBefore('%')
            assertTrue("$start is not among $shown", shown.any { it.startsWith(start) })
        }
    }

    private fun activity(app: ActivityScenario<MainActivity>): MainActivity {
        var opened: MainActivity? = null
        app.onActivity { opened = it }
        return opened!!
    }

    private fun open(savedGame: String, test: (ActivityScenario<MainActivity>) -> Unit) {
        File(context.filesDir, "game.json").writeText(savedGame)
        ActivityScenario.launch(MainActivity::class.java).use(test)
        settle()
    }

    // REQ-0029
    @Test
    fun theTextsOfAGameAndOfItsEndComeFromTheResources() = open(aboutToEnd()) { app ->
        assertTrue(context.getString(R.string.app_name).startsWith("["))
        assertTranslated(R.string.score, R.string.high_score, R.string.cell_empty, R.string.cell_occupied)

        app.onActivity { model(it).place(0, Cell(0, 1)) }
        assertTranslated(R.string.game_over, R.string.final_score, R.string.high_score, R.string.new_game)
    }

    // REQ-0029, REQ-0015
    @Test
    fun theTextsOfThePreviewComeFromTheResources() = open(aboutToEnd()) {
        val game = openedGame(activity(it))
        rule.waitForIdle()
        rule.drag(game, 0, Cell(0, 1))
        assertTranslated(R.string.cell_preview_valid)
        rule.release()
    }

    // REQ-0029, REQ-0015
    @Test
    fun theTextsOfAPreviewThatDoesNotFitComeFromTheResources() = open(aboutToEnd()) {
        val game = openedGame(activity(it))
        rule.waitForIdle()
        rule.drag(game, 0, Cell(0, 0))
        assertTranslated(R.string.cell_preview_invalid)
        rule.release()
    }

    // REQ-0029, REQ-0027
    @Test
    fun theMessagesOfAnUnreadableSavedGameComeFromTheResources() {
        val messages = listOf(
            "damaged" to R.string.saved_game_damaged,
            """{"version":2}""" to R.string.saved_game_other_version,
            aboutToEnd().replace("\"score\":50", "\"score\":-1") to R.string.saved_game_breaks_rules,
        )
        for ((saved, message) in messages) {
            open(saved) { assertTranslated(message, R.string.ok) }
        }
        val file = File(context.filesDir, "game.json")
        file.delete()
        file.mkdirs()
        ActivityScenario.launch(MainActivity::class.java).use {
            assertTranslated(R.string.saved_game_not_read, R.string.ok)
        }
    }
}
