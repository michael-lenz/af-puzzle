package space.nullvector.afpuzzle

import android.util.AtomicFile
import android.util.Log
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import space.nullvector.afpuzzle.game.InvalidSaveException
import space.nullvector.afpuzzle.game.SaveProblem
import space.nullvector.afpuzzle.game.SavedGame
import space.nullvector.afpuzzle.game.SavedHighScore
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/** What a stored file holds. */
sealed interface Stored<out T> {
    /** There is no file: nothing is stored. */
    data object Absent : Stored<Nothing>

    data class Read<T>(val value: T) : Stored<T>

    /** [problem] is null where reading the file failed, and else says what is wrong with its content. */
    data class Unreadable(val problem: SaveProblem?) : Stored<Nothing>
}

/**
 * The saved game and the high score in [directory] (ADR-0006). Its functions block: they run on
 * [thread], in the order they are asked for.
 */
class GameStore(directory: File) {
    private val game = AtomicFile(File(directory, "game.json"))
    private val highScore = AtomicFile(File(directory, "high-score.json"))

    fun readGame(config: GameConfig): Stored<Game> = read(game) { SavedGame.decode(it, config) }

    fun readHighScore(): Stored<Long> = read(highScore, SavedHighScore::decode)

    fun writeGame(value: Game) {
        write(game, SavedGame.encode(value))
    }

    /**
     * Ends a game with [score] and returns the high score after it. The high score is read anew, and
     * replaced where [score] is higher or it cannot be read (ADR-0008); the saved game is deleted
     * after it, and kept where the high score could not be written.
     */
    fun endGame(score: Long): Long {
        val best = when (val stored = readHighScore()) {
            Stored.Absent -> 0L
            is Stored.Read -> stored.value
            is Stored.Unreadable -> null
        }
        val replaces = best == null || score > best
        if (!replaces || write(highScore, SavedHighScore.encode(score))) game.delete()
        return if (best == null) score else maxOf(score, best)
    }

    private fun <T> read(file: AtomicFile, decode: (String) -> T): Stored<T> = try {
        Stored.Read(decode(file.readFully().decodeToString()))
    } catch (e: InvalidSaveException) {
        Stored.Unreadable(e.problem)
    } catch (e: FileNotFoundException) {
        // Also thrown for a file that is there and cannot be opened.
        if (file.baseFile.exists()) unreadable(e) else Stored.Absent
    } catch (e: IOException) {
        unreadable(e)
    }

    private fun unreadable(e: IOException): Stored.Unreadable {
        Log.w(TAG, "A stored file cannot be read", e)
        return Stored.Unreadable(null)
    }

    /** Replaces the file as a whole; a write that fails leaves the former content. */
    private fun write(file: AtomicFile, text: String): Boolean = try {
        val stream = file.startWrite()
        try {
            stream.write(text.encodeToByteArray())
            file.finishWrite(stream)
        } catch (e: IOException) {
            file.failWrite(stream)
            throw e
        }
        true
    } catch (e: IOException) {
        Log.w(TAG, "A file cannot be written", e)
        false
    }

    companion object {
        private const val TAG = "GameStore"

        /**
         * The one thread the files are read and written on, off the main one. It belongs to the
         * process, so that a write is finished, and read, also after the screen that asked for it
         * is gone.
         */
        val thread: ExecutorService = Executors.newSingleThreadExecutor()
    }
}
