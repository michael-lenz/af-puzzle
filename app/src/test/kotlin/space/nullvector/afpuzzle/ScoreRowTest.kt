package space.nullvector.afpuzzle

import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import kotlin.random.Random

/** ISSUE-0029: the score and the high score each keep to one line, side by side where there is room. */
@RunWith(RobolectricTestRunner::class)
// Without native graphics a text is measured as one pixel for each character.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScoreRowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun show() {
        // One piece of one cell, placed once, scores 12345, as long as the high score shown.
        val random = Random(1)
        val config = GameConfig.parse(
            """{"boardSize": 8, "offerSize": 3, "pointsPerCell": 12345, "lineBonus": 10,
               "pieces": [{"rows": ["X"], "weight": 1}]}""",
        )
        val game = Game.new(config, random).place(0, Cell(0, 0), random)
        assertEquals(12345L, game.score)
        rule.runOnUiThread { rule.activity.setContent { GameScreen(game, highScore = 12345) { _, _ -> } } }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun lines(tag: String): Int {
        val results = mutableListOf<TextLayoutResult>()
        rule.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single().lineCount
    }

    private fun assertOneLineEach() {
        assertEquals("score", 1, lines("score"))
        assertEquals("high score", 1, lines("high-score"))
    }

    /** The board is as wide as the screen within its padding of 16 dp on each side. */
    private fun assertBoardTakesTheWidth() {
        val expected = rule.activity.resources.displayMetrics.run { widthPixels - 32 * density }
        assertEquals(expected, bounds("board").width, 1f)
    }

    @Test
    @Config(qualifiers = "w411dp-h731dp")
    fun aWideEnoughScreenShowsTheHighScoreBesideTheScore() {
        show()
        assertOneLineEach()
        assertEquals(bounds("score").top, bounds("high-score").top, 0f)
        assertTrue(bounds("high-score").left >= bounds("score").right)
        assertBoardTakesTheWidth()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun aNarrowScreenShowsTheHighScoreBelowTheScore() {
        show()
        assertOneLineEach()
        assertTrue(bounds("high-score").top >= bounds("score").bottom)
        assertBoardTakesTheWidth()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 2f)
    fun aLargeFontShowsTheHighScoreBelowTheScore() {
        show()
        assertOneLineEach()
        assertTrue(bounds("high-score").top >= bounds("score").bottom)
        assertBoardTakesTheWidth()
    }
}
