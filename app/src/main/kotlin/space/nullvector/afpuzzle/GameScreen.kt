package space.nullvector.afpuzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import space.nullvector.afpuzzle.game.Board
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.Piece

private val BACKGROUND = Color(0xFFFAFAFA)
private val TEXT = Color(0xFF202124)
private val EMPTY_CELL = Color(0xFFE0E0E0)
private val OCCUPIED_CELL = Color(0xFF3F51B5)

/** The cells a slot of the offer has room for along each side, unless a piece of the catalogue is larger. */
private const val SLOT_CELLS = 5

private val SLOT_GAP = 8.dp

/** The largest part of the screen's height the offer takes. */
private const val OFFER_SHARE = 0.2f

/** The score, the board and below it the offer of [game]. It only shows: every rule is [game]'s. */
@Composable
fun GameScreen(game: Game) {
    BoxWithConstraints(Modifier.fillMaxSize().background(BACKGROUND).safeDrawingPadding().padding(16.dp)) {
        // On a wide screen the offer must not take the board's height.
        val slotSide = min(
            (maxWidth - SLOT_GAP * (game.config.offerSize - 1)) / game.config.offerSize,
            maxHeight * OFFER_SHARE,
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                text = stringResource(R.string.score, game.score),
                modifier = Modifier.testTag("score"),
                style = TextStyle(color = TEXT, fontSize = 24.sp),
            )
            // The board takes the largest square the score and the offer leave.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                BoardGrid(game.board, Modifier.aspectRatio(1f))
            }
            Offer(game, slotSide)
        }
    }
}

@Composable
private fun BoardGrid(board: Board, modifier: Modifier) {
    val empty = stringResource(R.string.cell_empty)
    val occupied = stringResource(R.string.cell_occupied)
    Column(modifier.testTag("board")) {
        for (row in 0 until board.size) {
            Row(Modifier.weight(1f)) {
                for (column in 0 until board.size) {
                    val filled = board.isOccupied(Cell(row, column))
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(1.dp)
                            .background(if (filled) OCCUPIED_CELL else EMPTY_CELL)
                            .testTag("board-$row-$column")
                            .semantics { stateDescription = if (filled) occupied else empty },
                    )
                }
            }
        }
    }
}

/** One slot for each piece a round offers, all pieces drawn with cells of the same size. */
@Composable
private fun Offer(game: Game, slotSide: Dp) {
    val slotCells = maxOf(SLOT_CELLS, game.config.pieces.maxOf { maxOf(it.piece.width, it.piece.height) })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        for (index in 0 until game.config.offerSize) {
            Box(Modifier.size(slotSide), contentAlignment = Alignment.Center) {
                game.offer.getOrNull(index)?.let { PieceShape(index, it, slotSide / slotCells) }
            }
        }
    }
}

@Composable
private fun PieceShape(index: Int, piece: Piece, cellSide: Dp) {
    Column(Modifier.testTag("offer-$index")) {
        for (row in 0 until piece.height) {
            Row {
                for (column in 0 until piece.width) {
                    if (Cell(row, column) in piece.cells) {
                        Box(Modifier.size(cellSide).padding(1.dp).background(OCCUPIED_CELL).testTag("offer-$index-$row-$column"))
                    } else {
                        Box(Modifier.size(cellSide))
                    }
                }
            }
        }
    }
}
