package space.nullvector.afpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardAndPieceTest {
    @Test
    fun `REQ-0001_the board is a square of the configured size`() {
        for (size in 8..10) {
            val board = Game.new(config(boardSize = size), Random(1)).board
            assertEquals(size, board.size)
            assertTrue(Cell(size - 1, size - 1) in board)
            assertFalse(Cell(size, 0) in board)
            assertFalse(Cell(0, size) in board)
            assertFalse(Cell(-1, 0) in board)
        }
    }

    @Test
    fun `REQ-0002_REQ-0003_every cell of a new game's board is empty, and a placed one is occupied`() {
        val game = Game.new(config(), Random(1))
        assertTrue(game.board.cells().none { game.board.isOccupied(it) })
        assertEquals(100, game.board.cells().count())
        val next = game.place(0, Cell(4, 5), Random(1))
        assertEquals(listOf(Cell(4, 5)), next.board.cells().filter { next.board.isOccupied(it) }.toList())
    }

    @Test
    fun `REQ-0004_a piece is 1 to 9 cells joined by their edges`() {
        assertEquals(setOf(Cell(0, 0)), single.cells)
        assertEquals(9, Piece.of("XXX", "XXX", "XXX").cells.size)
        assertThrows(IllegalArgumentException::class.java) { Piece.of(".") }
        assertThrows(IllegalArgumentException::class.java) { Piece.of("XXXXX", "XXXXX") }
        assertThrows(IllegalArgumentException::class.java) { Piece.of("X.", ".X") }
        assertThrows(IllegalArgumentException::class.java) { Piece.of("X.X") }
    }

    @Test
    fun `REQ-0004_a shape is the same piece wherever it was drawn`() {
        assertEquals(pair, Piece.of("..", "XX"))
        assertEquals(pair.hashCode(), Piece.of(".XX").hashCode())
    }
}
