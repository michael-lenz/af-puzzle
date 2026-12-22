package space.nullvector.afpuzzle.game

import kotlin.random.Random

/**
 * A game at one moment. It never changes: a move gives the next game (ADR-0002, point 4).
 * The source of random numbers is handed in from outside (point 5).
 */
class Game internal constructor(
    val config: GameConfig,
    val board: Board,
    /** The pieces of the current offer not yet placed. */
    val offer: List<Piece>,
    val score: Long,
) {
    /** Whether no piece of the offer can be placed anywhere. */
    val isOver: Boolean by lazy { offer.none { board.hasRoomFor(it) } }

    /** Whether the offered piece at [index] may be placed with its top left corner at [at]. */
    fun canPlace(index: Int, at: Cell): Boolean = board.fits(offer[index], at)

    /**
     * The game after the offered piece at [index] is placed with its top left corner at [at].
     * An invalid placement changes nothing: this game itself is returned.
     */
    fun place(index: Int, at: Cell, random: Random): Game {
        if (!canPlace(index, at)) return this
        val piece = offer[index]
        val (cleared, lines) = board.occupy(piece.cellsAt(at)).clearLines()
        val points = piece.cells.size.toLong() * config.pointsPerCell + config.lineBonus.toLong() * lines * lines
        val left = offer.filterIndexed { i, _ -> i != index }
        return Game(config, cleared, left.ifEmpty { draw(config, random) }, score + points)
    }

    companion object {
        /** A new game: an empty board, a first offer and no points. */
        fun new(config: GameConfig, random: Random): Game =
            Game(config, Board(config.boardSize), draw(config, random), score = 0)

        /** An offer, each piece drawn by the weights and independently of the others (ADR-0007). */
        private fun draw(config: GameConfig, random: Random): List<Piece> {
            val total = config.pieces.sumOf { it.weight.toLong() }
            return List(config.offerSize) {
                var left = random.nextLong(total)
                config.pieces.first { entry ->
                    left -= entry.weight
                    left < 0
                }.piece
            }
        }
    }
}
