package space.nullvector.afpuzzle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Piece
import kotlin.math.roundToInt

/** The piece of the offer at [index] that a finger holds at [grip], in cells from its top left corner. */
class Dragged(val index: Int, val piece: Piece, val grip: Offset)

/** The drag of a piece from the offer. All positions are pixels of the screen's content, [screen]. */
class DragState {
    var screen: LayoutCoordinates? = null

    var dragged: Dragged? by mutableStateOf(null)
        private set

    private var finger by mutableStateOf(Offset.Zero)
    private var boardCorner by mutableStateOf(Offset.Zero)

    /** The side of a cell of the board. */
    var boardCell by mutableFloatStateOf(0f)
        private set
    private var boardSize by mutableIntStateOf(0)

    fun placeBoard(board: LayoutCoordinates, size: Int) {
        boardCorner = screen?.localPositionOf(board, Offset.Zero) ?: return
        boardCell = board.size.width.toFloat() / size
        boardSize = size
    }

    /** [position] is one within [from]. */
    fun start(index: Int, piece: Piece, grip: Offset, from: LayoutCoordinates, position: Offset) {
        move(from, position)
        dragged = Dragged(index, piece, grip)
    }

    fun move(from: LayoutCoordinates, position: Offset) {
        finger = screen?.localPositionOf(from, position) ?: return
    }

    fun end() {
        dragged = null
    }

    /** The top left corner of the dragged piece, drawn at the size of the board. */
    fun corner(): Offset = finger - (dragged?.grip ?: Offset.Zero) * boardCell

    /**
     * The cell of the board nearest to the top left corner of the dragged piece, which may be off the
     * board; null while nothing is dragged.
     */
    fun target(): Cell? {
        if (dragged == null || boardSize == 0 || boardCell <= 0f) return null
        val offset = (corner() - boardCorner) / boardCell
        return Cell(offset.y.roundToInt(), offset.x.roundToInt())
    }
}
