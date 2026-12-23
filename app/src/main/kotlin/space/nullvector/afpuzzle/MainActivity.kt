package space.nullvector.afpuzzle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import space.nullvector.afpuzzle.game.Cell
import space.nullvector.afpuzzle.game.Game
import space.nullvector.afpuzzle.game.GameConfig
import kotlin.random.Random

/** Holds the current game, which outlives a turn of the device. */
class GameViewModel : ViewModel() {
    var game: Game by mutableStateOf(Game.new(GameConfig.load(), Random.Default))
        private set

    fun place(index: Int, at: Cell) {
        game = game.place(index, at, Random.Default)
    }
}

class MainActivity : ComponentActivity() {
    private val model: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GameScreen(model.game, model::place) }
    }
}
