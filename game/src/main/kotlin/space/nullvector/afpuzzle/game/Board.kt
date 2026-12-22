package space.nullvector.afpuzzle.game

/** A cell of the board or of a piece; row 0 is the top one, column 0 the left one. */
data class Cell(val row: Int, val column: Int)

/** The square grid, each of its cells empty or occupied. */
data class Board(val size: Int, private val occupied: Set<Cell> = emptySet()) {
    operator fun contains(cell: Cell): Boolean = cell.row in 0 until size && cell.column in 0 until size

    fun isOccupied(cell: Cell): Boolean = cell in occupied

    /** All cells, row by row. */
    fun cells(): Sequence<Cell> =
        (0 until size).asSequence().flatMap { row -> (0 until size).asSequence().map { Cell(row, it) } }

    /** Whether every cell of the piece, its top left corner at [at], lies on the board and is empty. */
    fun fits(piece: Piece, at: Cell): Boolean = piece.cellsAt(at).all { it in this && !isOccupied(it) }

    /** Whether the piece fits anywhere. */
    fun hasRoomFor(piece: Piece): Boolean = cells().any { fits(piece, it) }

    internal fun occupy(cells: Collection<Cell>) = Board(size, occupied + cells)

    /** The full rows and columns, found together and emptied at once, with their number. */
    internal fun clearLines(): Pair<Board, Int> {
        val rows = (0 until size).filter { row -> (0 until size).all { Cell(row, it) in occupied } }.toSet()
        val columns = (0 until size).filter { column -> (0 until size).all { Cell(it, column) in occupied } }.toSet()
        val kept = occupied.filterNot { it.row in rows || it.column in columns }.toSet()
        return Board(size, kept) to rows.size + columns.size
    }
}
