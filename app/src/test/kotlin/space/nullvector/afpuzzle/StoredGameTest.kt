package space.nullvector.afpuzzle

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import java.io.File
import java.util.concurrent.CountDownLatch

/** The app over what it has stored: opened, closed and opened again. */
@RunWith(RobolectricTestRunner::class)
class StoredGameTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private val gameFile = File(context.filesDir, "game.json")
    private val highScoreFile = File(context.filesDir, "high-score.json")
    private var app: ActivityScenario<MainActivity>? = null

    @After
    fun close() {
        // Waits for the files only after an app, so that a test can hold them back before the first.
        val open = app ?: return
        app = null
        open.close()
        settle()
    }

    /** Starts the app, after closing it where it is open. */
    private fun start() {
        close()
        app = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun <T> inApp(read: (MainActivity) -> T): T {
        var result: T? = null
        app!!.onActivity { result = read(it) }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun opened(): Game {
        val game = inApp { openedGame(it) }
        rule.waitForIdle()
        return game
    }

    private fun assertText(tag: String, id: Int, vararg values: Any) {
        rule.onNodeWithTag(tag).assertTextEquals(context.getString(id, *values))
    }

    private fun assertAbsent(vararg tags: String) {
        tags.forEach { rule.onNodeWithTag(it).assertDoesNotExist() }
    }

    private fun assertHighScore(value: Long) = assertText("high-score", R.string.high_score, value)

    private fun storeHighScore(value: Long) {
        highScoreFile.writeText("""{"version":1,"highScore":$value}""")
    }

    /** Places the piece that leaves the other one without room: the game ends with 51 points. */
    private fun endTheGame(game: Game) {
        rule.drag(game, 0, Cell(0, 1))
        rule.release()
        settle()
        rule.waitForIdle()
    }

    private fun startAGameAboutToEnd(): Game {
        gameFile.writeText(aboutToEnd())
        start()
        return opened()
    }

    // REQ-0026: the first start.
    @Test
    fun theFirstStartOpensANewGameWithoutAMessage() {
        start()
        val game = opened()
        assertEquals(0L, game.score)
        assertTrue(game.board.cells().none { game.board.isOccupied(it) })
        rule.assertShows(game)
        assertAbsent("message", "game-over")
        assertTrue("a new game is stored at once", gameFile.isFile)
    }

    // REQ-0026
    @Test
    fun aGameClosedAfterSomePlacementsContinues() {
        start()
        repeat(2) {
            val game = opened()
            rule.drag(game, 0, game.board.cells().first { game.canPlace(0, it) })
            rule.release()
        }
        val before = opened()
        assertTrue(before.score > 0)

        start()
        val after = opened()
        assertEquals(before.board, after.board)
        assertEquals(before.offer, after.offer)
        assertEquals(before.score, after.score)
        rule.assertShows(after)
        assertAbsent("message")
    }

    // REQ-0026, REQ-0022
    @Test
    fun nothingOfAGameAndNoHighScoreIsShownWhileTheyAreRead() {
        storeHighScore(42)
        val read = CountDownLatch(1)
        GameStore.thread.execute { read.await() }
        try {
            start()
            rule.waitForIdle()
            assertAbsent("score", "board", "offer-0", "high-score", "message", "game-over")
        } finally {
            read.countDown()
        }
        rule.assertShows(opened())
        assertHighScore(42)
    }

    // REQ-0022: 0 before the first game has ended, also after a restart.
    @Test
    fun theHighScoreReadsZeroBeforeTheFirstGameHasEnded() {
        start()
        opened()
        assertHighScore(0)
        start()
        opened()
        assertHighScore(0)
    }

    // REQ-0022
    @Test
    fun nothingStandsInPlaceOfAHighScoreThatCannotBeRead() {
        highScoreFile.writeText("damaged")
        start()
        rule.assertShows(opened())
        assertAbsent("high-score", "message")
    }

    // REQ-0025, REQ-0021: a game played to its end, and a new one from there.
    @Test
    fun theEndShowsBothScoresAndStartsANewGame() {
        storeHighScore(100)
        endTheGame(startAGameAboutToEnd())

        assertText("game-over", R.string.game_over)
        assertText("final-score", R.string.final_score, 51L)
        assertText("final-high-score", R.string.high_score, 100L)
        assertTrue("an ended game is not kept", !gameFile.exists())

        rule.onNodeWithTag("notice-button").performClick()
        val game = opened()
        assertEquals(0L, game.score)
        rule.assertShows(game)
        assertHighScore(100)
        assertAbsent("game-over", "final-score")
        assertTrue(gameFile.isFile)
    }

    // REQ-0026: with no game in progress after one that ended, the app opens with a new game.
    @Test
    fun aStartAfterAGameThatEndedOpensANewGame() {
        endTheGame(startAGameAboutToEnd())
        start()
        val game = opened()
        assertEquals(0L, game.score)
        rule.assertShows(game)
        assertAbsent("message", "game-over")
    }

    // REQ-0021
    @Test
    fun aHigherScoreReplacesTheHighScoreAndIsThereAfterARestart() {
        storeHighScore(50)
        endTheGame(startAGameAboutToEnd())
        assertText("final-high-score", R.string.high_score, 51L)
        start()
        opened()
        assertHighScore(51)
    }

    // REQ-0021
    @Test
    fun anEqualOrLowerScoreLeavesTheHighScore() {
        for (stored in listOf(51L, 52L)) {
            storeHighScore(stored)
            // Written otherwise than the app writes it, so that a rewrite would be seen.
            highScoreFile.appendText("\n")
            val text = highScoreFile.readText()
            endTheGame(startAGameAboutToEnd())
            assertText("final-high-score", R.string.high_score, stored)
            assertEquals(text, highScoreFile.readText())
        }
    }

    // REQ-0021, as ADR-0008 amends it.
    @Test
    fun aHighScoreThatCannotBeReadAtTheEndEitherIsReplaced() {
        highScoreFile.writeText("damaged")
        endTheGame(startAGameAboutToEnd())
        assertText("final-high-score", R.string.high_score, 51L)
        start()
        opened()
        assertHighScore(51)
    }

    // REQ-0021, as ADR-0008 amends it.
    @Test
    fun aHighScoreThatCanBeReadAgainAtTheEndIsKeptUnlessTheScoreIsHigher() {
        for ((stored, after) in listOf(90L to 90L, 7L to 51L)) {
            highScoreFile.writeText("damaged")
            val game = startAGameAboutToEnd()
            assertAbsent("high-score")
            storeHighScore(stored)
            endTheGame(game)
            assertText("final-high-score", R.string.high_score, after)
            assertHighScore(after)
        }
    }

    // REQ-0021: the last move is offered again rather than the high score lost (ADR-0006, point 5).
    @Test
    fun theSavedGameIsKeptWhereTheHighScoreCannotBeWritten() {
        // A directory where the new content is to be written.
        File(context.filesDir, "high-score.json.new").mkdirs()
        endTheGame(startAGameAboutToEnd())
        assertTrue(gameFile.isFile)
    }

    /** The saved game [text], or what [prepare] makes, gives the message [id] and a new game. */
    private fun assertMessage(id: Int, prepare: () -> Unit) {
        prepare()
        start()
        val game = opened()
        assertText("message", id)
        assertEquals(0L, game.score)
        assertTrue(game.board.cells().none { game.board.isOccupied(it) })
        rule.onNodeWithTag("notice-button").performClick()
        rule.waitForIdle()
        assertAbsent("message")
        rule.assertShows(game)
        assertNull(inApp { model(it).unreadable })
    }

    // REQ-0027
    @Test
    fun aDamagedSavedGameGivesAMessageAndANewGame() {
        assertMessage(R.string.saved_game_damaged) { gameFile.writeText(aboutToEnd().dropLast(9)) }
        // The new game has replaced the damaged one.
        start()
        opened()
        assertAbsent("message")
    }

    // REQ-0027
    @Test
    fun aSavedGameOfAnotherVersionGivesAMessageAndANewGame() {
        assertMessage(R.string.saved_game_other_version) {
            gameFile.writeText(aboutToEnd().replace("\"version\":1", "\"version\":2"))
        }
    }

    // REQ-0027: a board of another size than the app's.
    @Test
    fun aSavedGameOfAnotherBoardSizeGivesAMessageAndANewGame() {
        assertMessage(R.string.saved_game_breaks_rules) {
            gameFile.writeText(
                """{"version":1,"board":[${List(8) { "\"........\"" }.joinToString(",")}],"offer":[["X"]],"score":3}""",
            )
        }
    }

    // REQ-0027: reading fails.
    @Test
    fun aSavedGameThatCannotBeOpenedGivesAMessageAndANewGame() {
        assertMessage(R.string.saved_game_not_read) { gameFile.mkdirs() }
    }
}

/**
 * A saved game of 50 points on a chequered board, offering a single cell and a square of 3 by 3
 * cells, which has no room on it: placing the single cell ends the game.
 */
fun aboutToEnd(): String {
    val board = List(10) { row -> String(CharArray(10) { if ((row + it) % 2 == 0) 'X' else '.' }) }
    return """{"version":1,"board":[${board.joinToString(",") { "\"$it\"" }}],""" +
        """"offer":[["X"],["XXX","XXX","XXX"]],"score":50}"""
}
