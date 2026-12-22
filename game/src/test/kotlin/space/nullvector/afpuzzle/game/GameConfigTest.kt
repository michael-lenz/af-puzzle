package space.nullvector.afpuzzle.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class GameConfigTest {
    private fun json(
        boardSize: String = "10",
        offerSize: String = "3",
        pointsPerCell: String = "1",
        lineBonus: String = "10",
        pieces: String = """[{ "rows": ["X"], "weight": 1 }]""",
    ) = """{ "boardSize": $boardSize, "offerSize": $offerSize, "pointsPerCell": $pointsPerCell,
        "lineBonus": $lineBonus, "pieces": $pieces }"""

    private fun rows(vararg rows: String, weight: String = "1") =
        """{ "rows": [${rows.joinToString { "\"$it\"" }}], "weight": $weight }"""

    private fun assertBroken(key: String, rule: String, text: String) {
        val error = assertThrows(InvalidConfigException::class.java) { GameConfig.parse(text) }
        assertEquals(error.message, key, error.key)
        assertTrue("$rule is not in: ${error.message}", rule in error.message!!)
        assertTrue(error.message!!.startsWith("$key: "))
    }

    /** ADR-0005, point 5: this test fails the project's check on an invalid file. */
    @Test
    fun `REQ-0028 REQ-0001 REQ-0007 REQ-0018 REQ-0019 the project's file holds the defaults`() {
        val config = GameConfig.load()
        assertEquals(10, config.boardSize)
        assertEquals(3, config.offerSize)
        assertEquals(1, config.pointsPerCell)
        assertEquals(10, config.lineBonus)
    }

    @Test
    fun `REQ-0005 REQ-0008 the project's catalogue is exactly the 19 pieces, with equal weights`() {
        val expected = buildList {
            add(Piece.of("X"))
            for (length in 2..5) {
                add(Piece.of("X".repeat(length)))
                add(Piece.of(*Array(length) { "X" }))
            }
            add(Piece.of("XX", "XX"))
            add(Piece.of("XXX", "XXX", "XXX"))
            add(Piece.of("XX", "X."))
            add(Piece.of("XX", ".X"))
            add(Piece.of("X.", "XX"))
            add(Piece.of(".X", "XX"))
            add(Piece.of("XXX", "X..", "X.."))
            add(Piece.of("XXX", "..X", "..X"))
            add(Piece.of("X..", "X..", "XXX"))
            add(Piece.of("..X", "..X", "XXX"))
        }
        val pieces = GameConfig.load().pieces
        assertEquals(19, expected.toSet().size)
        assertEquals(19, pieces.size)
        assertEquals(expected.toSet(), pieces.map { it.piece }.toSet())
        assertEquals(setOf(1), pieces.map { it.weight }.toSet())
    }

    @Test
    fun `REQ-0028 changed values change the game, on boards of 8, 9 and 10`() {
        for (size in 8..10) {
            val config = GameConfig.parse(
                json(
                    boardSize = "$size",
                    offerSize = "2",
                    pointsPerCell = "2",
                    lineBonus = "100",
                    pieces = "[${rows("X".repeat(size - 4), weight = "5")}]",
                ),
            )
            val random = Random(1)
            var game = Game.new(config, random)
            assertEquals(size, game.board.size)
            assertEquals(2, game.offer.size)
            game = game.place(0, Cell(0, 0), random)
            game = game.place(0, Cell(1, 0), random)
            assertEquals(4L * (size - 4), game.score)
        }
        // A whole row in one game, to see the changed line bonus.
        val config = GameConfig.parse(json(boardSize = "8", offerSize = "1", lineBonus = "100", pieces = "[${rows("XXXXXXXX")}]"))
        assertEquals(108L, Game.new(config, Random(1)).place(0, Cell(0, 0), Random(1)).score)
    }

    @Test
    fun `REQ-0028 the bounds themselves are valid`() {
        GameConfig.parse(json(boardSize = "8", offerSize = "1", pointsPerCell = "0", lineBonus = "0"))
        GameConfig.parse(json(boardSize = "10", offerSize = "5"))
        GameConfig.parse(json(pieces = "[${rows("XXX", "XXX", "XXX")}, ${rows("X", weight = "0")}]"))
    }

    @Test
    fun `REQ-0028 a board size outside 8 to 10 is refused`() {
        assertBroken("boardSize", "from 8 to 10", json(boardSize = "7"))
        assertBroken("boardSize", "from 8 to 10", json(boardSize = "11"))
    }

    @Test
    fun `REQ-0028 an offer size outside 1 to 5 is refused`() {
        assertBroken("offerSize", "from 1 to 5", json(offerSize = "0"))
        assertBroken("offerSize", "from 1 to 5", json(offerSize = "6"))
    }

    @Test
    fun `REQ-0028 negative points are refused`() {
        assertBroken("pointsPerCell", "at least 0", json(pointsPerCell = "-1"))
        assertBroken("lineBonus", "at least 0", json(lineBonus = "-1"))
    }

    @Test
    fun `REQ-0028 a value that is no whole number is refused`() {
        for (value in listOf("1.5", "\"10\"", "true", "null", "[10]", "99999999999")) {
            assertBroken("boardSize", "whole number", json(boardSize = value))
        }
    }

    @Test
    fun `REQ-0028 a missing key and an unknown key are refused`() {
        for (key in listOf("boardSize", "offerSize", "pointsPerCell", "lineBonus", "pieces")) {
            assertBroken(key, "required", json().replace("\"$key\"", "\"${key}X\""))
        }
        assertBroken("colour", "not a key", json().replaceFirst("{", """{ "colour": 1,"""))
        assertBroken("pieces[0].name", "not a key", json(pieces = """[{ "rows": ["X"], "weight": 1, "name": "dot" }]"""))
        assertBroken("pieces[0].weight", "required", json(pieces = """[{ "rows": ["X"] }]"""))
        assertBroken("pieces[0].rows", "required", json(pieces = """[{ "weight": 1 }]"""))
    }

    @Test
    fun `REQ-0028 text that is no JSON object is refused`() {
        assertBroken("game-config.json", "JSON object", "{ \"boardSize\": ")
        assertBroken("game-config.json", "JSON object", "[]")
    }

    @Test
    fun `REQ-0028 REQ-0004 a catalogue that breaks a rule is refused`() {
        assertBroken("pieces", "at least one piece", json(pieces = "[]"))
        assertBroken("pieces", "list", json(pieces = "{}"))
        assertBroken("pieces[0]", "object", json(pieces = "[1]"))
        assertBroken("pieces[1].rows", "no shape twice", json(pieces = "[${rows("XX")}, ${rows("XX", weight = "2")}]"))
        assertBroken("pieces[0].rows", "list of texts", json(pieces = """[{ "rows": "X", "weight": 1 }]"""))
        assertBroken("pieces[0].rows", "list of texts", json(pieces = """[{ "rows": [1], "weight": 1 }]"""))
        assertBroken("pieces[0].rows", "equal length", json(pieces = "[${rows("XX", "X")}]"))
        assertBroken("pieces[0].rows", "only X and .", json(pieces = "[${rows("Xx")}]"))
        assertBroken("pieces[0].rows", "1 to 9 cells", json(pieces = "[${rows(".")}]"))
        assertBroken("pieces[0].rows", "1 to 9 cells", json(pieces = "[{ \"rows\": [], \"weight\": 1 }]"))
        assertBroken("pieces[0].rows", "1 to 9 cells", json(pieces = "[${rows("XXXXX", "XXXXX")}]"))
        assertBroken("pieces[0].rows", "joined by their edges", json(pieces = "[${rows("X.", ".X")}]"))
        for (bordered in listOf(rows(".", "X"), rows("X", "."), rows(".X"), rows("X."))) {
            assertBroken("pieces[0].rows", "no empty row or column at its border", json(pieces = "[$bordered]"))
        }
        assertBroken("pieces[0].rows", "wider nor higher", json(boardSize = "8", pieces = "[${rows("XXXXXXXXX")}]"))
        val tall = rows(*Array(9) { "X" })
        assertBroken("pieces[0].rows", "wider nor higher", json(boardSize = "8", pieces = "[$tall]"))
    }

    @Test
    fun `REQ-0028 REQ-0008 weights are at least 0 and not all 0`() {
        assertBroken("pieces[0].weight", "at least 0", json(pieces = "[${rows("X", weight = "-1")}]"))
        assertBroken("pieces[0].weight", "whole number", json(pieces = "[${rows("X", weight = "0.5")}]"))
        assertBroken("pieces", "above 0", json(pieces = "[${rows("X", weight = "0")}]"))
    }

    @Test
    fun `REQ-0028 the example of the documentation is a valid configuration`() {
        val documentation = File(System.getProperty("configurationDocumentation")).readText()
        val example = documentation.substringAfter("```json\n").substringBefore("```")
        assertEquals(2, GameConfig.parse(example).pieces.size)
    }
}
