package space.nullvector.afpuzzle

import android.util.AtomicFile
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import java.io.File
import kotlin.random.Random

/** The two files, at the level before Android changed how a file is replaced as a whole and after it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 36])
class GameStoreTest {
    private val directory = RuntimeEnvironment.getApplication().filesDir
    private val store = GameStore(directory)
    private val config = GameConfig.load()

    /** Begins to replace the file and stops, as an app that is killed does. */
    private fun interruptAWrite(name: String) {
        val stream = AtomicFile(File(directory, name)).startWrite()
        stream.write("""{"ver""".encodeToByteArray())
        stream.close()
    }

    // REQ-0026, REQ-0022
    @Test
    fun aMissingFileMeansThatNothingIsStored() {
        assertEquals(Stored.Absent, store.readGame(config))
        assertEquals(Stored.Absent, store.readHighScore())
    }

    // REQ-0026
    @Test
    fun anInterruptedWriteLeavesTheSavedGame() {
        val game = Game.new(config, Random(1))
        store.writeGame(game)
        interruptAWrite("game.json")
        val read = (store.readGame(config) as Stored.Read).value
        assertEquals(game.board, read.board)
        assertEquals(game.offer, read.offer)
    }

    // REQ-0021
    @Test
    fun anInterruptedWriteLeavesTheHighScore() {
        store.endGame(17)
        interruptAWrite("high-score.json")
        assertEquals(Stored.Read(17L), store.readHighScore())
    }
}
