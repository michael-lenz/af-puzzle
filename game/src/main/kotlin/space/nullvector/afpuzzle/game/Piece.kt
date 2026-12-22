package space.nullvector.afpuzzle.game

/**
 * A fixed shape of 1 to 9 cells joined by their edges. Its cells are counted from the top left
 * corner of the rectangle around it, so that equal shapes are equal pieces.
 */
class Piece private constructor(val cells: Set<Cell>) {
    val height: Int = cells.maxOf { it.row } + 1
    val width: Int = cells.maxOf { it.column } + 1

    /** The cells of the board the piece covers with its top left corner at [at]. */
    fun cellsAt(at: Cell): List<Cell> = cells.map { Cell(at.row + it.row, at.column + it.column) }

    override fun equals(other: Any?): Boolean = other is Piece && other.cells == cells

    override fun hashCode(): Int = cells.hashCode()

    override fun toString(): String = (0 until height).joinToString("/") { row ->
        (0 until width).joinToString("") { if (Cell(row, it) in cells) "X" else "." }
    }

    companion object {
        val CELL_COUNT = 1..9

        /** The piece drawn by [rows], `X` a cell of the piece and `.` none. */
        fun of(vararg rows: String): Piece {
            require(rows.all { row -> row.all { it == 'X' || it == '.' } }) { "a row holds only X and ." }
            val drawn = cellsOf(rows.asList())
            require(drawn.size in CELL_COUNT) { "a piece has $CELL_COUNT cells" }
            require(joinedByEdges(drawn)) { "the cells of a piece are joined by their edges" }
            val top = drawn.minOf { it.row }
            val left = drawn.minOf { it.column }
            return Piece(drawn.map { Cell(it.row - top, it.column - left) }.toSet())
        }

        internal fun cellsOf(rows: List<String>): Set<Cell> = rows.flatMapIndexed { row, line ->
            line.indices.filter { line[it] == 'X' }.map { Cell(row, it) }
        }.toSet()

        internal fun joinedByEdges(cells: Set<Cell>): Boolean {
            val reached = mutableSetOf(cells.first())
            val open = mutableListOf(cells.first())
            while (open.isNotEmpty()) {
                val (row, column) = open.removeAt(open.lastIndex)
                listOf(Cell(row - 1, column), Cell(row + 1, column), Cell(row, column - 1), Cell(row, column + 1))
                    .filter { it in cells && reached.add(it) }
                    .forEach { open.add(it) }
            }
            return reached.size == cells.size
        }
    }
}
