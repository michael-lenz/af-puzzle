package space.nullvector.afpuzzle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import java.io.File
import kotlin.random.Random

/**
 * Holds what the screen shows, which outlives a turn of the device, and has it stored: the game in
 * progress and the high score (ADR-0006).
 */
class GameViewModel(directory: File) : ViewModel() {
    private val config = GameConfig.load()
    private val store = GameStore(directory)

    /** The current game, ended or not; null until the saved one is read (ADR-0009). */
    var game: Game? by mutableStateOf(null)
        private set

    /** The high score; null while it is loading and where it cannot be read (REQ-0022). */
    var highScore: Long? by mutableStateOf(null)
        private set

    /** Why the saved game could not be read, until the player has seen it (REQ-0027). */
    var unreadable: Stored.Unreadable? by mutableStateOf(null)
        private set

    init {
        val files = GameStore.thread.asCoroutineDispatcher()
        viewModelScope.launch {
            when (val stored = withContext(files) { store.readGame(config) }) {
                is Stored.Read -> game = stored.value
                Stored.Absent -> startNewGame()
                is Stored.Unreadable -> {
                    unreadable = stored
                    startNewGame()
                }
            }
        }
        viewModelScope.launch {
            highScore = when (val stored = withContext(files) { store.readHighScore() }) {
                Stored.Absent -> 0L
                is Stored.Read -> stored.value
                is Stored.Unreadable -> null
            }
        }
    }

    fun place(index: Int, at: Cell) {
        val before = game ?: return
        val after = before.place(index, at, Random.Default)
        if (after === before) return
        game = after
        if (after.isOver) end(after.score) else save(after)
    }

    fun startNewGame() {
        val new = Game.new(config, Random.Default)
        game = new
        save(new)
    }

    fun dismissMessage() {
        unreadable = null
    }

    private fun save(game: Game) {
        GameStore.thread.execute { store.writeGame(game) }
    }

    private fun end(score: Long) {
        // Not the former one while the new one is being found.
        highScore = null
        // Handed to the thread at once, so that it is done also where the screen is closed.
        val result = CompletableDeferred<Long>()
        GameStore.thread.execute { result.complete(store.endGame(score)) }
        viewModelScope.launch { highScore = result.await() }
    }

    companion object {
        /**
         * Gives the model the private storage of the application at hand. AndroidViewModel's own
         * factory keeps the first application of the process, which tests change from one to the next.
         */
        val Factory = viewModelFactory {
            initializer { GameViewModel(checkNotNull(this[APPLICATION_KEY]).filesDir) }
        }
    }
}
