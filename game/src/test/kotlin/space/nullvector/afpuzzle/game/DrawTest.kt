package space.nullvector.afpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DrawTest {
    private fun draw(weights: List<Int>, count: Int): List<Piece> {
        val pieces = listOf(single, pair, square).zip(weights) { piece, weight -> WeightedPiece(piece, weight) }
        val random = Random(8)
        return List(count) { Game.new(config(offerSize = 1, pieces = pieces), random).offer.single() }
    }

    @Test
    fun `REQ-0007 an offer holds the configured number of pieces`() {
        for (size in 1..5) {
            assertEquals(size, Game.new(config(offerSize = size), Random(1)).offer.size)
        }
    }

    @Test
    fun `REQ-0008 over many draws equal weights give equal counts`() {
        val counts = draw(listOf(1, 1, 1), 30_000).groupingBy { it }.eachCount()
        for (piece in listOf(single, pair, square)) {
            assertEquals(10_000.0, counts.getValue(piece).toDouble(), 300.0)
        }
    }

    @Test
    fun `REQ-0008 over many draws unequal weights are followed, and weight 0 is never drawn`() {
        val counts = draw(listOf(1, 3, 0), 40_000).groupingBy { it }.eachCount()
        assertEquals(10_000.0, counts.getValue(single).toDouble(), 300.0)
        assertEquals(30_000.0, counts.getValue(pair).toDouble(), 300.0)
        assertTrue(square !in counts)
    }

    @Test
    fun `REQ-0008 each number below the sum of the weights stands for one share of a piece`() {
        val pieces = listOf(WeightedPiece(single, 2), WeightedPiece(pair, 0), WeightedPiece(square, 1))
        val game = Game.new(config(offerSize = 3, pieces = pieces), Numbers(0, 1, 2))
        assertEquals(listOf(single, single, square), game.offer)
    }

    @Test
    fun `REQ-0008 the pieces of an offer are drawn independently, so one can repeat`() {
        val pieces = listOf(WeightedPiece(single, 1), WeightedPiece(pair, 1))
        assertEquals(listOf(pair, pair, single), Game.new(config(pieces = pieces), Numbers(1, 1, 0)).offer)
    }

    @Test
    fun `REQ-0008 an offer larger than the catalogue is filled`() {
        assertEquals(List(5) { single }, Game.new(config(offerSize = 5), Random(1)).offer)
    }
}
