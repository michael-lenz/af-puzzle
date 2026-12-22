package space.nullvector.afpuzzle.game

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A piece of the catalogue with its weight at a draw. */
data class WeightedPiece(val piece: Piece, val weight: Int)

/** The configuration breaks [rule] at [key]. */
class InvalidConfigException(val key: String, rule: String) : IllegalArgumentException("$key: $rule")

/** The configurable values of the game (REQ-0028), valid by the rules of ADR-0005, point 4. */
class GameConfig internal constructor(
    val boardSize: Int,
    val offerSize: Int,
    val pointsPerCell: Int,
    val lineBonus: Int,
    val pieces: List<WeightedPiece>,
) {
    companion object {
        private const val FILE = "game-config.json"
        private val BOARD_SIZES = 8..10
        private val OFFER_SIZES = 1..5
        private val KEYS = listOf("boardSize", "offerSize", "pointsPerCell", "lineBonus", "pieces")
        private val PIECE_KEYS = listOf("rows", "weight")
        private val WHOLE_NUMBER = Regex("-?(0|[1-9][0-9]*)")

        /** The configuration of the project's file, packed into the app when it is built. */
        fun load(): GameConfig {
            val stream = checkNotNull(GameConfig::class.java.getResourceAsStream("/$FILE")) { "$FILE is missing" }
            return parse(stream.bufferedReader().use { it.readText() })
        }

        /** The configuration [text] holds; [InvalidConfigException] where it breaks a rule. */
        fun parse(text: String): GameConfig {
            val json = try {
                Json.parseToJsonElement(text)
            } catch (_: SerializationException) {
                null
            } as? JsonObject ?: throw InvalidConfigException(FILE, "the file holds one JSON object")
            requireKeys(json, KEYS, prefix = "")

            val boardSize = wholeNumber(json.getValue("boardSize"), "boardSize")
            require(boardSize in BOARD_SIZES, "boardSize") { "a whole number from 8 to 10" }
            val offerSize = wholeNumber(json.getValue("offerSize"), "offerSize")
            require(offerSize in OFFER_SIZES, "offerSize") { "a whole number from 1 to 5" }
            val pointsPerCell = atLeastZero(json.getValue("pointsPerCell"), "pointsPerCell")
            val lineBonus = atLeastZero(json.getValue("lineBonus"), "lineBonus")

            val entries = json.getValue("pieces") as? JsonArray
                ?: throw InvalidConfigException("pieces", "a list of pieces")
            require(entries.isNotEmpty(), "pieces") { "at least one piece" }
            val shapes = mutableSetOf<Piece>()
            val pieces = entries.mapIndexed { index, entry ->
                val key = "pieces[$index]"
                val piece = entry as? JsonObject ?: throw InvalidConfigException(key, "a piece is an object")
                requireKeys(piece, PIECE_KEYS, prefix = "$key.")
                val shape = shape(piece.getValue("rows"), "$key.rows", boardSize)
                require(shapes.add(shape), "$key.rows") { "no shape twice" }
                WeightedPiece(shape, atLeastZero(piece.getValue("weight"), "$key.weight"))
            }
            require(pieces.any { it.weight > 0 }, "pieces") { "at least one weight is above 0" }

            return GameConfig(boardSize, offerSize, pointsPerCell, lineBonus, pieces)
        }

        private fun shape(value: JsonElement, key: String, boardSize: Int): Piece {
            val rows = (value as? JsonArray)?.map { row ->
                (row as? JsonPrimitive)?.takeIf { it.isString }?.content
            }?.filterNotNull()
            require(rows != null && rows.size == value.size, key) { "a list of texts" }
            require(rows!!.map { it.length }.distinct().size <= 1, key) { "all rows are of equal length" }
            require(rows.all { row -> row.all { it == 'X' || it == '.' } }, key) { "a row holds only X and ." }
            val cells = Piece.cellsOf(rows)
            require(cells.size in Piece.CELL_COUNT, key) { "a piece has 1 to 9 cells" }
            require(Piece.joinedByEdges(cells), key) { "the cells of a piece are joined by their edges" }
            require(
                listOf(rows.first(), rows.last()).all { 'X' in it } &&
                    rows.any { it.first() == 'X' } && rows.any { it.last() == 'X' },
                key,
            ) { "no empty row or column at its border" }
            require(rows.size <= boardSize && rows.first().length <= boardSize, key) {
                "a piece is neither wider nor higher than the board"
            }
            return Piece.of(*rows.toTypedArray())
        }

        private fun requireKeys(json: JsonObject, keys: List<String>, prefix: String) {
            keys.forEach { require(it in json, prefix + it) { "the key is required" } }
            json.keys.forEach { require(it in keys, prefix + it) { "this is not a key of the configuration" } }
        }

        private fun wholeNumber(value: JsonElement, key: String): Int =
            (value as? JsonPrimitive)
                ?.takeIf { !it.isString && WHOLE_NUMBER.matches(it.content) }
                ?.content?.toIntOrNull()
                ?: throw InvalidConfigException(key, "a whole number")

        private fun atLeastZero(value: JsonElement, key: String): Int =
            wholeNumber(value, key).also { number -> require(number >= 0, key) { "a whole number of at least 0" } }

        private inline fun require(holds: Boolean, key: String, rule: () -> String) {
            if (!holds) throw InvalidConfigException(key, rule())
        }
    }
}
