package space.nullvector.afpuzzle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import space.nullvector.afpuzzle.game.Board
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.Piece
import space.nullvector.afpuzzle.game.SaveProblem

private val BACKGROUND = Color(0xFFFAFAFA)
private val TEXT = Color(0xFF202124)
private val EMPTY_CELL = Color(0xFFE0E0E0)
private val OCCUPIED_CELL = Color(0xFF3F51B5)
private val PREVIEW_VALID = Color(0xFF9FA8DA)
private val PREVIEW_INVALID = Color(0xFFE57373)
private val SCRIM = Color(0x99000000)

/** The cells a slot of the offer has room for along each side, unless a piece of the catalogue is larger. */
private const val SLOT_CELLS = 5

private val SLOT_GAP = 8.dp

/** The space around a square of a piece within its cell. */
private val CELL_GAP = 1.dp

/**
 * The part of a cell left free on each side of a square of the dragged piece, so that the preview
 * beneath it shows around it, also where the piece lies exactly on its target.
 */
private const val DRAGGED_GAP_SHARE = 0.2f

/** The largest part of the screen's height the offer takes. */
private const val OFFER_SHARE = 0.2f

/**
 * The score and the high score, the board and below it the offer of [game], whose pieces are dragged
 * onto the board. A piece released on the board is handed to [onPlace]. Every rule is [game]'s.
 *
 * While [game] is null, no board, offer or score is shown. A [highScore] of null is not shown. Where
 * [game] is over, its final score and the high score are shown with the way to a new one; before
 * that, [unreadable] is told.
 */
@Composable
fun GameScreen(
    game: Game?,
    highScore: Long? = null,
    unreadable: Stored.Unreadable? = null,
    onNewGame: () -> Unit = {},
    onDismissMessage: () -> Unit = {},
    onPlace: (index: Int, at: Cell) -> Unit,
) {
    Box(Modifier.fillMaxSize().background(BACKGROUND)) {
        Play(game, highScore, onPlace)
        if (unreadable != null) {
            Notice(button = stringResource(R.string.ok), onClick = onDismissMessage) {
                Line(stringResource(unreadableMessage(unreadable.problem)), "message")
            }
        } else if (game != null && game.isOver) {
            Notice(button = stringResource(R.string.new_game), onClick = onNewGame) {
                Line(stringResource(R.string.game_over), "game-over")
                Line(stringResource(R.string.final_score, game.score), "final-score")
                if (highScore != null) Line(stringResource(R.string.high_score, highScore), "final-high-score")
            }
        }
    }
}

private fun unreadableMessage(problem: SaveProblem?): Int = when (problem) {
    null -> R.string.saved_game_not_read
    SaveProblem.DAMAGED -> R.string.saved_game_damaged
    SaveProblem.OTHER_VERSION -> R.string.saved_game_other_version
    SaveProblem.BREAKS_RULES -> R.string.saved_game_breaks_rules
}

/** A card over the whole screen with [content] and one button; nothing behind it can be touched. */
@Composable
private fun Notice(button: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(SCRIM)
            .pointerInput(Unit) { detectTapGestures {} }
            .safeDrawingPadding()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.background(BACKGROUND).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
            BasicText(
                text = button,
                modifier = Modifier
                    .testTag("notice-button")
                    .clickable(role = Role.Button, onClick = onClick)
                    .background(OCCUPIED_CELL)
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                style = TextStyle(color = BACKGROUND, fontSize = 20.sp),
            )
        }
    }
}

@Composable
private fun Line(text: String, tag: String) {
    BasicText(
        text = text,
        modifier = Modifier.testTag(tag),
        style = TextStyle(color = TEXT, fontSize = 20.sp, textAlign = TextAlign.Center),
    )
}

@Composable
private fun Play(game: Game?, highScore: Long?, onPlace: (index: Int, at: Cell) -> Unit) {
    val drag = remember { DragState() }
    // Changes only when the dragged piece reaches another cell, not at every movement of the finger.
    val target by remember(drag) { derivedStateOf { drag.target() } }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
            .onGloballyPositioned { drag.screen = it },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Side by side, or the high score below the score where the row is too narrow for both.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)) {
                if (game != null) Score(stringResource(R.string.score, game.score), "score")
                if (highScore != null) Score(stringResource(R.string.high_score, highScore), "high-score")
            }
            if (game != null) {
                // On a wide screen the offer must not take the board's height.
                val slotSide = min(
                    (this@BoxWithConstraints.maxWidth - SLOT_GAP * (game.config.offerSize - 1)) /
                        game.config.offerSize,
                    this@BoxWithConstraints.maxHeight * OFFER_SHARE,
                )
                // The board takes the largest square the score and the offer leave.
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val dragged = drag.dragged
                    val at = target
                    BoardGrid(
                        board = game.board,
                        preview = if (dragged != null && at != null) {
                            dragged.piece.cellsAt(at).filter { it in game.board }.toSet()
                        } else {
                            emptySet()
                        },
                        previewFits = dragged != null && at != null && game.canPlace(dragged.index, at),
                        boardSize = game.board.size,
                        drag = drag,
                        modifier = Modifier.aspectRatio(1f),
                    )
                }
                Offer(game, slotSide, drag, onPlace)
            }
        }
        DraggedPiece(drag)
    }
}

@Composable
private fun Score(text: String, tag: String) {
    BasicText(text = text, modifier = Modifier.testTag(tag), style = TextStyle(color = TEXT, fontSize = 24.sp))
}

@Composable
private fun BoardGrid(
    board: Board,
    preview: Set<Cell>,
    previewFits: Boolean,
    boardSize: Int,
    drag: DragState,
    modifier: Modifier,
) {
    val empty = stringResource(R.string.cell_empty)
    val occupied = stringResource(R.string.cell_occupied)
    val previewValid = stringResource(R.string.cell_preview_valid)
    val previewInvalid = stringResource(R.string.cell_preview_invalid)
    Column(modifier.testTag("board").onGloballyPositioned { drag.placeBoard(it, boardSize) }) {
        for (row in 0 until board.size) {
            Row(Modifier.weight(1f)) {
                for (column in 0 until board.size) {
                    val cell = Cell(row, column)
                    val filled = board.isOccupied(cell)
                    val (color, state) = when {
                        cell in preview && previewFits -> PREVIEW_VALID to previewValid
                        cell in preview -> PREVIEW_INVALID to previewInvalid
                        filled -> OCCUPIED_CELL to occupied
                        else -> EMPTY_CELL to empty
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(CELL_GAP)
                            .background(color)
                            .testTag("board-$row-$column")
                            .semantics { stateDescription = state },
                    )
                }
            }
        }
    }
}

/** One slot for each piece a round offers, all pieces drawn with cells of the same size. */
@Composable
private fun Offer(game: Game, slotSide: Dp, drag: DragState, onPlace: (Int, Cell) -> Unit) {
    // A saved piece need not be one of the catalogue any more.
    val pieces = game.config.pieces.map { it.piece } + game.offer
    val slotCells = maxOf(SLOT_CELLS, pieces.maxOf { maxOf(it.width, it.height) })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        for (index in 0 until game.config.offerSize) {
            OfferSlot(index, game.offer.getOrNull(index), slotSide, slotSide / slotCells, drag, onPlace)
        }
    }
}

/** The whole slot takes hold of its piece, so that a small piece is not hard to hit. */
@Composable
private fun OfferSlot(
    index: Int,
    piece: Piece?,
    side: Dp,
    cellSide: Dp,
    drag: DragState,
    onPlace: (Int, Cell) -> Unit,
) {
    val currentPiece by rememberUpdatedState(piece)
    val currentCellSide by rememberUpdatedState(cellSide)
    val currentOnPlace by rememberUpdatedState(onPlace)
    var slot by remember { mutableStateOf<LayoutCoordinates?>(null) }
    Box(
        Modifier
            .size(side)
            .onGloballyPositioned { slot = it }
            .pointerInput(index, drag) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val held = currentPiece
                    val coordinates = slot
                    // One piece at a time: another finger takes nothing while one is dragged.
                    if (held == null || coordinates == null || drag.dragged != null) return@awaitEachGesture
                    down.consume()
                    // Where the finger holds the piece, in cells from the top left corner of its rectangle.
                    val cellPixels = currentCellSide.toPx()
                    val corner = Offset(
                        (size.width - held.width * cellPixels) / 2,
                        (size.height - held.height * cellPixels) / 2,
                    )
                    drag.start(index, held, (down.position - corner) / cellPixels, coordinates, down.position)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            drag.move(coordinates, change.position)
                            if (change.changedToUpIgnoreConsumed()) {
                                // A cancelled gesture ends with a release that is already consumed.
                                val at = drag.target()
                                if (!change.isConsumed && at != null) currentOnPlace(index, at)
                                break
                            }
                            change.consume()
                        }
                    } finally {
                        drag.end()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (piece != null) {
            // The dragged piece stays in the layout, unseen, since its slot follows the finger.
            val shown = if (drag.dragged?.index == index) 0f else 1f
            PieceShape(piece, cellSide, "offer-$index", Modifier.alpha(shown))
        }
    }
}

/** The piece under the finger, its cells those of the board in size, its squares smaller. */
@Composable
private fun DraggedPiece(drag: DragState) {
    val dragged = drag.dragged ?: return
    val cellSide = with(LocalDensity.current) { drag.boardCell.toDp() }
    PieceShape(
        dragged.piece,
        cellSide,
        "dragged",
        Modifier.offset { drag.corner().round() },
        gap = cellSide * DRAGGED_GAP_SHARE,
    )
}

@Composable
private fun PieceShape(piece: Piece, cellSide: Dp, tag: String, modifier: Modifier, gap: Dp = CELL_GAP) {
    Column(modifier.testTag(tag)) {
        for (row in 0 until piece.height) {
            Row {
                for (column in 0 until piece.width) {
                    if (Cell(row, column) in piece.cells) {
                        Box(Modifier.size(cellSide).padding(gap).background(OCCUPIED_CELL).testTag("$tag-$row-$column"))
                    } else {
                        Box(Modifier.size(cellSide))
                    }
                }
            }
        }
    }
}
