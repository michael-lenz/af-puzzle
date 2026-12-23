package space.nullvector.afpuzzle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val model: GameViewModel by viewModels { GameViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GameScreen(
                game = model.game,
                highScore = model.highScore,
                unreadable = model.unreadable,
                onNewGame = model::startNewGame,
                onDismissMessage = model::dismissMessage,
                onPlace = model::place,
            )
        }
    }
}
