package space.nullvector.afpuzzle

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import org.robolectric.RuntimeEnvironment
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game

private val TAGGED_CELL = Regex("(board|offer-\\d+)-\\d+-\\d+")

private val cellNodes = SemanticsMatcher("is a cell of the board or of an offered piece") {
    it.config.getOrNull(SemanticsProperties.TestTag)?.matches(TAGGED_CELL) == true
}

/** The screen shows exactly the board, the offer and the score of [game]. */
fun ComposeTestRule.assertShows(game: Game) {
    val context = RuntimeEnvironment.getApplication()
    onNodeWithTag("score").assertIsDisplayed().assertTextEquals(context.getString(R.string.score, game.score))

    game.board.cells().forEach { cell ->
        val state = if (game.board.isOccupied(cell)) R.string.cell_occupied else R.string.cell_empty
        onNodeWithTag("board-${cell.row}-${cell.column}")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, context.getString(state)))
    }
    game.offer.forEachIndexed { index, piece ->
        piece.cells.forEach { onNodeWithTag("offer-$index-${it.row}-${it.column}").assertIsDisplayed() }
    }

    // No cell and no piece beyond those of the game.
    val expected = game.board.cells().map { "board-${it.row}-${it.column}" }.toList() +
        game.offer.flatMapIndexed { index, piece -> piece.cells.map { "offer-$index-${it.row}-${it.column}" } }
    val shown = onAllNodes(cellNodes, useUnmergedTree = true).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.TestTag] }
    org.junit.Assert.assertEquals(expected.sorted(), shown.sorted())

    // The offer stands below the board (REQ-0007).
    val board = onNodeWithTag("board").fetchSemanticsNode().boundsInRoot
    game.offer.indices.forEach {
        val piece = onNodeWithTag("offer-$it").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue("piece $it is not below the board", piece.top >= board.bottom)
    }
}
