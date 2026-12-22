package space.nullvector.afpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MoveTest {
    private val random = Random(1)

    private fun occupied(board: Board) = board.cells().filter { board.isOccupied(it) }.toSet()

    @Test
    fun `REQ-0012 a placement is valid when every cell lies on the board and is empty`() {
        val game = Game(config(), board(10, "..X"), listOf(pair), score = 0)
        assertTrue(game.canPlace(0, Cell(0, 0)))
        assertTrue(game.canPlace(0, Cell(9, 8)))
        assertFalse(game.canPlace(0, Cell(0, 1)))
        assertFalse(game.canPlace(0, Cell(0, 2)))
        assertFalse(game.canPlace(0, Cell(0, 9)))
        assertFalse(game.canPlace(0, Cell(10, 0)))
        assertFalse(game.canPlace(0, Cell(0, -1)))
        assertFalse(game.canPlace(0, Cell(-1, 0)))
    }

    @Test
    fun `REQ-0013 a valid placement occupies the covered cells and takes the piece from the offer`() {
        val game = Game(config(), board(10), listOf(single, pair, square), score = 0)
        val next = game.place(1, Cell(2, 3), random)
        assertEquals(setOf(Cell(2, 3), Cell(2, 4)), occupied(next.board))
        assertEquals(listOf(single, square), next.offer)
        assertEquals("the game before stays as it was", 3, game.offer.size)
        assertTrue(occupied(game.board).isEmpty())
    }

    @Test
    fun `REQ-0014 an invalid placement changes nothing and leaves the piece in the offer`() {
        val game = Game(config(), board(10, "X"), listOf(square), score = 7)
        assertSame(game, game.place(0, Cell(0, 0), random))
        assertSame(game, game.place(0, Cell(9, 9), random))
    }

    @Test
    fun `REQ-0013 a piece that is not in the offer cannot be placed`() {
        val game = Game(config(), board(10), listOf(single), score = 0)
        assertThrows(IndexOutOfBoundsException::class.java) { game.place(1, Cell(0, 0), random) }
    }

    @Test
    fun `REQ-0009 the offered pieces can be placed in any order`() {
        val offer = listOf(single, pair, square)
        for (order in listOf(listOf(0, 0, 0), listOf(2, 1, 0), listOf(1, 1, 0), listOf(1, 0, 0))) {
            var game = Game(config(), board(10), offer, score = 0)
            order.forEachIndexed { move, index ->
                val before = game.offer.size
                game = game.place(index, Cell(move * 3, 0), random)
                if (move < 2) assertEquals(before - 1, game.offer.size)
            }
            assertEquals("order $order", 7, occupied(game.board).size)
        }
    }

    @Test
    fun `REQ-0010 a new offer comes only once every piece of the offer is placed`() {
        val pieces = listOf(WeightedPiece(bar, 1))
        var game = Game(config(pieces = pieces), board(10), listOf(single, pair), score = 0)
        game = game.place(0, Cell(0, 0), random)
        assertEquals(listOf(pair), game.offer)
        game = game.place(0, Cell(2, 0), random)
        assertEquals(listOf(bar, bar, bar), game.offer)
    }

    @Test
    fun `REQ-0016 a full row and a full column are cleared by one placement`() {
        val rows = Array(10) { row -> if (row == 0) ".XXXXXXXXX" else "X" }
        val game = Game(config(), board(10, *rows), listOf(single, single), score = 0)
        val next = game.place(0, Cell(0, 0), random)
        assertTrue(occupied(next.board).isEmpty())
    }

    @Test
    fun `REQ-0016 several full rows are cleared at once, and a line that is not full stays`() {
        val game = Game(config(boardSize = 8), board(8, "XXXXXXX", "XXXXXXX", "XXXXXX"), listOf(Piece.of("X", "X"), single), score = 0)
        val next = game.place(0, Cell(0, 7), random)
        assertEquals((0..5).map { Cell(2, it) }.toSet(), occupied(next.board))
    }

    @Test
    fun `REQ-0017 cells outside the cleared lines keep their state`() {
        val game = Game(config(boardSize = 8), board(8, "X.X", "XXXXXXX", ".X"), listOf(single, single), score = 0)
        val next = game.place(0, Cell(1, 7), random)
        assertEquals(setOf(Cell(0, 0), Cell(0, 2), Cell(2, 1)), occupied(next.board))
    }

    @Test
    fun `REQ-0018 each placed cell scores the configured points, also added to the score so far`() {
        val game = Game(config(pointsPerCell = 3), board(10), listOf(square, single), score = 5)
        assertEquals(17L, game.place(0, Cell(0, 0), random).score)
        assertEquals(0L, Game.new(config(), random).score)
    }

    @Test
    fun `REQ-0019 n lines cleared by one placement score the line bonus times n squared`() {
        for (lines in 1..5) {
            val rows = Array(lines) { "XXXXXXXXX" }
            val piece = Piece.of(*Array(lines) { "X" })
            val game = Game(config(lineBonus = 7, pointsPerCell = 0), board(10, *rows), listOf(piece, single), score = 0)
            assertEquals("$lines lines", 7L * lines * lines, game.place(0, Cell(0, 9), random).score)
        }
    }

    @Test
    fun `REQ-0019 a row and a column count as two lines, on top of the points for cells`() {
        val rows = Array(10) { row -> if (row == 0) ".XXXXXXXXX" else "X" }
        val game = Game(config(), board(10, *rows), listOf(single, single), score = 0)
        assertEquals(41L, game.place(0, Cell(0, 0), random).score)
    }

    @Test
    fun `REQ-0024 the game ends when no offered piece fits once full lines are cleared`() {
        // Every cell is taken but a diagonal, so no two empty cells touch.
        val rows = Array(8) { row -> String(CharArray(8) { if (it == row) '.' else 'X' }) }
        val start = Game(config(boardSize = 8), board(8, *rows), listOf(single, pair), score = 0)
        assertFalse(start.isOver)
        // The single fills row 0 and column 0, which empties both: the pair fits again.
        val cleared = start.place(0, Cell(0, 0), random)
        assertFalse(cleared.isOver)
        assertTrue(Game(config(boardSize = 8), board(8, *rows), listOf(pair), score = 0).isOver)
    }

    @Test
    fun `REQ-0024 the game ends when no piece of a new offer fits`() {
        val rows = Array(8) { row -> String(CharArray(8) { if (it == row) '.' else 'X' }) }
        rows[0] = "..XXXXXX"
        val pieces = listOf(WeightedPiece(square, 1))
        val game = Game(config(boardSize = 8, pieces = pieces), board(8, *rows), listOf(single), score = 0)
        assertFalse(game.isOver)
        val next = game.place(0, Cell(0, 1), random)
        assertEquals(listOf(square, square, square), next.offer)
        assertTrue(next.isOver)
    }

    @Test
    fun `REQ-0024 the game goes on while one offered piece fits somewhere`() {
        val rows = Array(8) { row -> String(CharArray(8) { if (it == row) '.' else 'X' }) }
        assertFalse(Game(config(boardSize = 8), board(8, *rows), listOf(square, single), score = 0).isOver)
    }
}
