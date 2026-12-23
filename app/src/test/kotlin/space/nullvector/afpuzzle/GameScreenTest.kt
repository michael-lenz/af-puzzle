package space.nullvector.afpuzzle

import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import java.time.Duration
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class GameScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val opened: Game
        get() = rule.activity.let { androidx.lifecycle.ViewModelProvider(it)[GameViewModel::class.java].game }

    private fun show(game: androidx.compose.runtime.State<Game>) {
        rule.runOnUiThread { rule.activity.setContent { GameScreen(game.value) { _, _ -> } } }
    }

    // REQ-0007, REQ-0020
    @Test
    fun theAppOpensWithAnEmptyBoardAnOfferAndTheScoreZero() {
        val config = GameConfig.load()
        val game = opened
        assertEquals(config.boardSize, game.board.size)
        assertTrue(game.board.cells().none { game.board.isOccupied(it) })
        assertEquals(config.offerSize, game.offer.size)
        assertEquals(0L, game.score)
        rule.assertShows(game)
    }

    // REQ-0020: the game is kept, and so shown, when the activity is made anew.
    @Test
    fun theGameStaysWhenTheActivityIsRecreated() {
        val before = opened
        rule.activityRule.scenario.recreate()
        assertTrue(before === opened)
        rule.assertShows(before)
    }

    // REQ-0007, REQ-0020
    @Test
    fun aGameInProgressIsShownWithItsCellsItsRemainingPiecesAndItsScore() {
        val random = Random(1)
        val new = Game.new(GameConfig.load(), random)
        val moved = new.place(1, firstPlace(new, 1), random)
        assertEquals(new.offer.size - 1, moved.offer.size)
        assertTrue(moved.score > 0)

        val state = mutableStateOf(new)
        show(state)
        rule.assertShows(new)
        // The screen follows the game it is given.
        rule.runOnUiThread { state.value = moved }
        rule.assertShows(moved)
    }

    // REQ-0007: the size of the offer and of the board are the configuration's.
    @Test
    fun anotherConfigurationShowsAnotherBoardAndOffer() {
        val config = GameConfig.parse(
            """{"boardSize": 8, "offerSize": 5, "pointsPerCell": 1, "lineBonus": 10,
               "pieces": [{"rows": ["XXXXXXXX"], "weight": 1}, {"rows": ["X.", "XX"], "weight": 1}]}""",
        )
        val game = Game.new(config, Random(3))
        show(mutableStateOf(game))
        rule.assertShows(game)
    }

    // REQ-0007, REQ-0020: on a wide screen too the board keeps its room, with the offer below it.
    @Test
    @Config(qualifiers = "w800dp-h360dp-land")
    fun aWideScreenShowsTheBoardTheOfferAndTheScore() {
        rule.assertShows(opened)
        val board = rule.onNodeWithTag("board").fetchSemanticsNode().boundsInRoot
        val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("the board is too small: $board in $screen", board.height > screen.height * 0.45f)
        assertEquals(board.width, board.height, 1f)
    }

    // REQ-0006
    @Test
    fun aTapADoubleTapAndALongPressLeaveAPieceAsItIs() {
        val game = opened
        game.offer.indices.forEach { index ->
            val piece = rule.onNodeWithTag("offer-$index")
            piece.performTouchInput { click() }
            rule.assertShows(game)
            piece.performTouchInput { doubleClick() }
            rule.assertShows(game)
            piece.performTouchInput { longClick() }
            rule.assertShows(game)
        }
        // Nothing on the screen can be tapped, so there is no control that rotates or mirrors.
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    // REQ-0023
    @Test
    fun anHourChangesNothing() {
        val game = opened
        rule.assertShows(game)
        rule.mainClock.advanceTimeBy(Duration.ofHours(1).toMillis())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofHours(1))
        rule.waitForIdle()
        assertTrue(game === opened)
        rule.assertShows(game)
    }

    private fun firstPlace(game: Game, index: Int): Cell = game.board.cells().first { game.canPlace(index, it) }
}
