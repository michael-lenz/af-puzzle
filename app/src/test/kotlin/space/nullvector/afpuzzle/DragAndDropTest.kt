package space.nullvector.afpuzzle

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class DragAndDropTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val opened: Game
        get() = ViewModelProvider(rule.activity)[GameViewModel::class.java].game

    /** Shows a game of pieces of one shape, whose moves the screen makes; the game is read from the result. */
    private fun show(vararg rows: String): () -> Game {
        val shape = rows.joinToString(",") { "\"$it\"" }
        val config = GameConfig.parse(
            """{"boardSize": 8, "offerSize": 3, "pointsPerCell": 1, "lineBonus": 10,
               "pieces": [{"rows": [$shape], "weight": 1}]}""",
        )
        val random = Random(1)
        val state = mutableStateOf(Game.new(config, random))
        rule.runOnUiThread {
            rule.activity.setContent {
                GameScreen(state.value) { index, at -> state.value = state.value.place(index, at, random) }
            }
        }
        rule.waitForIdle()
        return { state.value }
    }

    private fun firstPlace(game: Game, index: Int): Cell = game.board.cells().first { game.canPlace(index, it) }

    private fun place(game: Game, index: Int, at: Cell) {
        rule.drag(game, index, at)
        rule.release()
    }

    /** The cells of the board that show a preview, by the text that says which. */
    private fun previewed(game: Game, text: Int): Set<Cell> = game.board.cells().filter {
        val node = rule.onNodeWithTag("board-${it.row}-${it.column}").fetchSemanticsNode()
        node.config[SemanticsProperties.StateDescription] == rule.activity.getString(text)
    }.toSet()

    private fun assertPreview(game: Game, fits: Set<Cell>, doesNotFit: Set<Cell>) {
        assertEquals(fits, previewed(game, R.string.cell_preview_valid))
        assertEquals(doesNotFit, previewed(game, R.string.cell_preview_invalid))
    }

    // REQ-0009, REQ-0011, REQ-0020: in the app as it opens, the pieces taken in another order than shown.
    @Test
    fun draggedPiecesArePlacedInAnyOrderAndTheScoreRises() {
        for (index in listOf(2, 0, 0)) {
            val before = opened
            val piece = before.offer[index]
            val at = firstPlace(before, index)
            place(before, index, at)

            val after = opened
            assertTrue(after.score > before.score)
            rule.assertShows(after)
            rule.onNodeWithTag("dragged").assertDoesNotExist()
            if (before.offer.size > 1) {
                // By position, since an offer may hold one shape twice.
                assertEquals(before.offer.filterIndexed { i, _ -> i != index }, after.offer)
            }
            if (index == 2) {
                piece.cellsAt(at).forEach { assertTrue(after.board.isOccupied(it)) }
            }
        }
    }

    // REQ-0006: the piece keeps its shape while it is dragged and on the board.
    @Test
    fun aDraggedPieceKeepsItsShape() {
        val game = show("XX.", ".XX")()
        rule.drag(game, 0, Cell(2, 3))
        game.offer[0].cells.forEach {
            rule.onNodeWithTag("dragged-${it.row}-${it.column}", useUnmergedTree = true).assertIsDisplayed()
        }
        rule.onNodeWithTag("dragged-0-2", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("dragged-1-0", useUnmergedTree = true).assertDoesNotExist()
        assertPreview(game, fits = game.offer[0].cellsAt(Cell(2, 3)).toSet(), doesNotFit = emptySet())
    }

    // REQ-0011: the dragged piece is as large as on the board and stays under the finger.
    @Test
    fun theDraggedPieceLiesOverItsTarget() {
        val game = show("XX")()
        rule.drag(game, 1, Cell(4, 2))
        val dragged = rule.onNodeWithTag("dragged").fetchSemanticsNode().boundsInRoot
        val first = rule.onNodeWithTag("board").fetchSemanticsNode().boundsInRoot
        val cell = first.width / 8
        assertEquals(first.left + 2 * cell, dragged.left, 2f)
        assertEquals(first.top + 4 * cell, dragged.top, 2f)
        assertEquals(2 * cell, dragged.width, 2f)
    }

    // REQ-0015
    @Test
    fun thePreviewTellsAValidTargetFromAnOccupiedOne() {
        val current = show("XX")
        place(current(), 0, Cell(3, 3))
        val game = current()

        rule.drag(game, 0, Cell(5, 3))
        assertPreview(game, fits = setOf(Cell(5, 3), Cell(5, 4)), doesNotFit = emptySet())
        rule.onRoot().performTouchInput { cancel() }

        rule.drag(game, 0, Cell(3, 4))
        assertPreview(game, fits = emptySet(), doesNotFit = setOf(Cell(3, 4), Cell(3, 5)))
    }

    // REQ-0015: partly outside the board previews as invalid, wholly outside not at all.
    @Test
    fun aPieceOutsideTheBoardPreviewsAsInvalidOrNotAtAll() {
        val game = show("XX", "XX")()
        rule.drag(game, 0, Cell(2, 7))
        assertPreview(game, fits = emptySet(), doesNotFit = setOf(Cell(2, 7), Cell(3, 7)))
        rule.onRoot().performTouchInput { cancel() }

        rule.drag(game, 0, Cell(-1, -1))
        assertPreview(game, fits = emptySet(), doesNotFit = setOf(Cell(0, 0)))
        rule.onRoot().performTouchInput { cancel() }

        for (outside in listOf(Cell(9, 3), Cell(3, 8), Cell(-2, 3), Cell(3, -2))) {
            rule.drag(game, 0, outside)
            assertPreview(game, fits = emptySet(), doesNotFit = emptySet())
            rule.onNodeWithTag("dragged").assertExists()
            rule.onRoot().performTouchInput { cancel() }
        }
    }

    // REQ-0014
    @Test
    fun aPieceReleasedOnAnInvalidTargetReturnsToTheOffer() {
        val current = show("XX")
        place(current(), 0, Cell(3, 3))
        val game = current()
        // On occupied cells, partly outside the board and wholly outside it.
        for (target in listOf(Cell(3, 4), Cell(0, 7), Cell(9, 0))) {
            place(game, 0, target)
            assertSame(game, current())
            rule.assertShows(game)
            assertPreview(game, fits = emptySet(), doesNotFit = emptySet())
            rule.onNodeWithTag("dragged").assertDoesNotExist()
        }
    }

    // REQ-0014: a drag the system takes away places nothing, even over a valid target.
    @Test
    fun aCancelledDragPlacesNothing() {
        val game = opened
        rule.drag(game, 0, firstPlace(game, 0))
        rule.onRoot().performTouchInput { cancel() }
        rule.waitForIdle()
        assertSame(game, opened)
        rule.assertShows(game)
        rule.onNodeWithTag("dragged").assertDoesNotExist()
    }

    // REQ-0009, REQ-0011: a second finger takes no second piece.
    @Test
    fun onlyOnePieceIsDraggedAtATime() {
        val current = show("XX")
        val game = current()
        rule.drag(game, 0, Cell(2, 2))
        val other = rule.onNodeWithTag("offer-1").fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput {
            down(1, other)
            up(1)
        }
        assertPreview(game, fits = setOf(Cell(2, 2), Cell(2, 3)), doesNotFit = emptySet())
        rule.release()
        assertEquals(2, current().offer.size)
        assertEquals(2L, current().score)
    }

    // REQ-0011: on a wide screen too.
    @Test
    @Config(qualifiers = "w800dp-h360dp-land")
    fun aPieceIsPlacedOnAWideScreen() {
        val current = show("XXX")
        place(current(), 1, Cell(7, 5))
        assertEquals(3L, current().score)
        rule.assertShows(current())
    }
}
