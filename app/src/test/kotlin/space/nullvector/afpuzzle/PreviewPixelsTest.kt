package space.nullvector.afpuzzle

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import kotlin.math.roundToInt
import kotlin.random.Random

/** What is drawn while a piece lies over its target, read from the pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PreviewPixelsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val lightBlue = Color(0xFF9FA8DA)
    private val red = Color(0xFFE57373)
    private val piece = Color(0xFF3F51B5)

    private fun show(): () -> Game {
        val config = GameConfig.parse(
            """{"boardSize": 8, "offerSize": 3, "pointsPerCell": 1, "lineBonus": 10,
               "pieces": [{"rows": ["XX", "XX"], "weight": 1}]}""",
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

    /** The window as drawn, with all that lies over the board. */
    private fun drawn(): Bitmap {
        rule.waitForIdle()
        return rule.runOnUiThread {
            val window = rule.activity.window.decorView
            Bitmap.createBitmap(window.width, window.height, Bitmap.Config.ARGB_8888).also { window.draw(Canvas(it)) }
        }
    }

    /** The share of the pixels of the board's [cell] in [screen] that have [color]. */
    private fun share(screen: Bitmap, cell: Cell, color: Color): Float {
        val bounds = rule.onNodeWithTag("board-${cell.row}-${cell.column}").fetchSemanticsNode().boundsInWindow
        var count = 0
        var all = 0
        for (y in bounds.top.roundToInt() until bounds.bottom.roundToInt()) {
            for (x in bounds.left.roundToInt() until bounds.right.roundToInt()) {
                all++
                if (screen.getPixel(x, y) == color.toArgb()) count++
            }
        }
        return count.toFloat() / all
    }

    private fun assertSeen(cells: List<Cell>, preview: Color, other: Color) {
        val screen = drawn()
        for (cell in cells) {
            val seen = share(screen, cell, preview)
            assertTrue("preview of $cell covers only $seen", seen > 0.25f)
            assertTrue(share(screen, cell, other) == 0f)
            assertTrue("the dragged piece is not seen on $cell", share(screen, cell, piece) > 0.15f)
        }
    }

    // The piece lying on a valid target leaves its preview to be seen.
    @Test
    fun `REQ-0015_thePreviewOfAValidTargetShowsAroundTheDraggedPiece`() {
        val game = show()()
        rule.drag(game, 0, Cell(2, 3))
        assertSeen(game.offer[0].cellsAt(Cell(2, 3)), preview = lightBlue, other = red)
    }

    // And on an invalid one, here on occupied cells.
    @Test
    fun `REQ-0015_thePreviewOfAnInvalidTargetShowsAroundTheDraggedPiece`() {
        val current = show()
        rule.drag(current(), 0, Cell(3, 3))
        rule.release()
        val game = current()
        rule.drag(game, 0, Cell(3, 4))
        assertSeen(game.offer[0].cellsAt(Cell(3, 4)), preview = red, other = lightBlue)
        rule.onRoot().performTouchInput { cancel() }
    }
}
