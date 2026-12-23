package space.nullvector.afpuzzle

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game

private fun ComposeTestRule.bounds(tag: String) = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

/**
 * Touches the offered piece at [index] of [game] in the middle of the top left cell of its rectangle
 * and drags it until that cell lies on [target], which may be off the board. The finger stays down.
 */
fun ComposeTestRule.drag(game: Game, index: Int, target: Cell) {
    val piece = bounds("offer-$index")
    val offerCell = piece.width / game.offer[index].width
    val start = piece.topLeft + Offset(offerCell / 2, offerCell / 2)
    val board = bounds("board")
    val cell = board.width / game.board.size
    val end = board.topLeft + Offset((target.column + 0.5f) * cell, (target.row + 0.5f) * cell)
    onRoot().performTouchInput {
        down(start)
        // In two steps, as a finger moves through the points between.
        moveTo((start + end) / 2f)
        moveTo(end)
    }
    waitForIdle()
}

fun ComposeTestRule.release() {
    onRoot().performTouchInput { up() }
    waitForIdle()
}
