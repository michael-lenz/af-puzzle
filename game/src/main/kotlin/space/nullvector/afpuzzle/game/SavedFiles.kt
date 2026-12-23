package space.nullvector.afpuzzle.game

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Why the text of a stored file cannot be read (ADR-0006, point 6). */
enum class SaveProblem { DAMAGED, OTHER_VERSION, BREAKS_RULES }

/** The text of a stored file cannot be read, for the reason [problem]. */
class InvalidSaveException(val problem: SaveProblem) : IllegalArgumentException(problem.name)

private const val VERSION = 1L
private val WHOLE_NUMBER = Regex("-?(0|[1-9][0-9]*)")

private fun damaged(): Nothing = throw InvalidSaveException(SaveProblem.DAMAGED)

private fun rule(holds: Boolean) {
    if (!holds) throw InvalidSaveException(SaveProblem.BREAKS_RULES)
}

private fun wholeNumber(value: JsonElement?): Long =
    (value as? JsonPrimitive)
        ?.takeIf { !it.isString && WHOLE_NUMBER.matches(it.content) }
        ?.content?.toLongOrNull()
        ?: damaged()

/** The object [text] holds, of the version written now and with exactly [keys] beside it. */
private fun read(text: String, vararg keys: String): JsonObject {
    val json = try {
        Json.parseToJsonElement(text)
    } catch (_: SerializationException) {
        damaged()
    } as? JsonObject ?: damaged()
    // The version first: another one may hold other keys.
    if (wholeNumber(json["version"]) != VERSION) throw InvalidSaveException(SaveProblem.OTHER_VERSION)
    if (json.keys != keys.toSet() + "version") damaged()
    return json
}

/** Rows of equal length, `X` an occupied cell and `.` an empty one. */
private fun rows(value: JsonElement?): List<String> {
    val rows = (value as? JsonArray ?: damaged()).map { row ->
        (row as? JsonPrimitive)?.takeIf { it.isString }?.content ?: damaged()
    }
    if (rows.any { row -> row.length != rows.first().length || row.any { it != 'X' && it != '.' } }) damaged()
    return rows
}

private fun array(rows: List<String>) = JsonArray(rows.map(::JsonPrimitive))

/** The text form of a game in progress; each piece is held by its shape (ADR-0006, point 2). */
object SavedGame {
    fun encode(game: Game): String = buildJsonObject {
        put("version", VERSION)
        put(
            "board",
            array(
                (0 until game.board.size).map { row ->
                    String(CharArray(game.board.size) { if (game.board.isOccupied(Cell(row, it))) 'X' else '.' })
                },
            ),
        )
        put("offer", JsonArray(game.offer.map { array(it.toString().split('/')) }))
        put("score", game.score)
    }.toString()

    /** The game [text] holds; [InvalidSaveException] where it cannot be one of a game with [config]. */
    fun decode(text: String, config: GameConfig): Game {
        val json = read(text, "board", "offer", "score")
        val drawnBoard = rows(json["board"])
        val offer = (json["offer"] as? JsonArray ?: damaged()).map { piece(rows(it), config.boardSize) }
        val score = wholeNumber(json["score"])

        rule(drawnBoard.size == config.boardSize && drawnBoard.all { it.length == config.boardSize })
        val board = Board(config.boardSize, Piece.cellsOf(drawnBoard))
        // Full lines are cleared by the placement that fills them.
        rule(board.clearLines().second == 0)
        rule(offer.size in 1..config.offerSize)
        rule(score >= 0)
        val game = Game(config, board, offer, score)
        // A game that ended is not saved (ADR-0006, point 5).
        rule(!game.isOver)
        return game
    }

    private fun piece(rows: List<String>, boardSize: Int): Piece {
        rule(rows.size <= boardSize && rows.all { it.length <= boardSize })
        val cells = Piece.cellsOf(rows)
        if (cells.size !in Piece.CELL_COUNT || !Piece.joinedByEdges(cells)) damaged()
        val piece = Piece.of(*rows.toTypedArray())
        // No empty row or column at the border, as the piece is written.
        if (piece.toString() != rows.joinToString("/")) damaged()
        return piece
    }
}

/** The text form of the high score. */
object SavedHighScore {
    fun encode(highScore: Long): String = buildJsonObject {
        put("version", VERSION)
        put("highScore", highScore)
    }.toString()

    /** The high score [text] holds; [InvalidSaveException] where it holds none. */
    fun decode(text: String): Long =
        wholeNumber(read(text, "highScore")["highScore"]).also { rule(it >= 0) }
}
