package space.nullvector.afpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

/** The text form of the saved game and of the high score (ADR-0006). */
class SavedFilesTest {
    private val config = GameConfig.load()

    private val emptyRows = List(10) { ".........." }

    private fun text(
        version: String = "1",
        board: List<String> = emptyRows,
        offer: List<List<String>> = listOf(listOf("X")),
        score: String = "0",
    ): String {
        fun list(rows: List<String>) = rows.joinToString(",", "[", "]") { "\"$it\"" }
        return """{"version":$version,"board":${list(board)},"offer":[${offer.joinToString(",") { list(it) }}],"score":$score}"""
    }

    private fun problem(text: String): SaveProblem =
        assertThrows(InvalidSaveException::class.java) { SavedGame.decode(text, config) }.problem

    @Test
    fun `REQ-0026_aGameReadFromItsTextHasTheSameBoardOfferAndScore`() {
        val random = Random(1)
        var game = Game.new(config, random)
        repeat(4) {
            val index = game.offer.indices.first { i -> game.board.hasRoomFor(game.offer[i]) }
            game = game.place(index, game.board.cells().first { game.canPlace(index, it) }, random)

            val read = SavedGame.decode(SavedGame.encode(game), config)
            assertEquals(game.board, read.board)
            assertEquals(game.offer, read.offer)
            assertEquals(game.score, read.score)
        }
    }

    // A piece is held by its shape, so that it stays when the catalogue changes (ADR-0006, point 2).
    @Test
    fun `REQ-0026_aPieceThatIsNotInTheCatalogueIsRead`() {
        val read = SavedGame.decode(text(offer = listOf(listOf("XXX", ".X."))), config)
        assertEquals(listOf(Piece.of("XXX", ".X.")), read.offer)
    }

    @Test
    fun `REQ-0027_damagedTextIsToldApart`() {
        listOf(
            "",
            "not JSON",
            text().dropLast(5),
            "[]",
            """{"board":[]}""",
            text(version = "\"1\""),
            text(score = "\"3\""),
            text(score = "1.5"),
            text(board = emptyRows.dropLast(1) + "...?......"),
            text(offer = listOf(listOf("XX", "X"))),
            text(offer = listOf(listOf("X.X"))),
            text(offer = listOf(listOf("X."))),
            text().dropLast(1) + ",\"more\":1}",
        ).forEach { assertEquals(it, SaveProblem.DAMAGED, problem(it)) }
    }

    @Test
    fun `REQ-0027_anotherVersionIsToldApart`() {
        assertEquals(SaveProblem.OTHER_VERSION, problem(text(version = "2")))
        assertEquals(SaveProblem.OTHER_VERSION, problem("""{"version":0}"""))
    }

    // Content that breaks a rule of the game, a board of another size included.
    @Test
    fun `REQ-0027_contentThatBreaksARuleOfTheGameIsToldApart`() {
        listOf(
            text(board = List(8) { "........" }),
            text(board = List(10) { "........" }),
            // A full row and a full column are cleared at once.
            text(board = emptyRows.drop(1) + "XXXXXXXXXX"),
            text(board = List(10) { "X........." }),
            text(offer = emptyList()),
            text(offer = List(4) { listOf("X") }),
            text(offer = listOf(listOf("XXXXXXXXXXX"))),
            text(score = "-1"),
            // No piece fits: a game that ended is not saved.
            text(board = List(10) { row -> String(CharArray(10) { if ((row + it) % 2 == 0) 'X' else '.' }) },
                offer = listOf(listOf("XX"))),
        ).forEach { assertEquals(it, SaveProblem.BREAKS_RULES, problem(it)) }
    }

    @Test
    fun `REQ-0021_theHighScoreIsReadFromItsText`() {
        assertEquals(12345678901L, SavedHighScore.decode(SavedHighScore.encode(12345678901L)))
    }

    @Test
    fun `REQ-0022_aHighScoreTextThatCannotBeReadIsRefused`() {
        fun problem(text: String) =
            assertThrows(InvalidSaveException::class.java) { SavedHighScore.decode(text) }.problem

        assertEquals(SaveProblem.DAMAGED, problem("{"))
        assertEquals(SaveProblem.DAMAGED, problem("""{"version":1}"""))
        assertEquals(SaveProblem.OTHER_VERSION, problem("""{"version":2,"highScore":1}"""))
        assertEquals(SaveProblem.BREAKS_RULES, problem("""{"version":1,"highScore":-1}"""))
    }
}
