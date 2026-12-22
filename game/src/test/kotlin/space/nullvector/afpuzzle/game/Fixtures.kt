package space.nullvector.afpuzzle.game

import kotlin.random.Random

val single = Piece.of("X")
val pair = Piece.of("XX")
val square = Piece.of("XX", "XX")
val bar = Piece.of("XXXXX")

fun config(
    boardSize: Int = 10,
    offerSize: Int = 3,
    pointsPerCell: Int = 1,
    lineBonus: Int = 10,
    pieces: List<WeightedPiece> = listOf(WeightedPiece(single, 1)),
) = GameConfig(boardSize, offerSize, pointsPerCell, lineBonus, pieces)

/** A board drawn from the top left, `X` an occupied cell; rows and columns not given are empty. */
fun board(size: Int, vararg rows: String) = Board(
    size,
    rows.flatMapIndexed { row, line ->
        line.withIndex().filter { it.value == 'X' }.map { Cell(row, it.index) }
    }.toSet(),
)

/** A source of random numbers that gives the given numbers in turn. */
class Numbers(private vararg val values: Long) : Random() {
    private var next = 0

    override fun nextBits(bitCount: Int): Int = error("The draw asks for a number below a bound.")

    override fun nextLong(until: Long): Long = values[next++ % values.size].also { check(it < until) }
}
