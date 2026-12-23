package space.nullvector.afpuzzle

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import org.robolectric.Shadows.shadowOf
import space.nullvector.afpuzzle.game.Game

/** Waits until the files are read and written, and until the main thread has what was read. */
fun settle() {
    // Twice: what is read may have something written.
    repeat(2) {
        GameStore.thread.submit {}.get()
        shadowOf(Looper.getMainLooper()).idle()
    }
}

fun model(activity: ComponentActivity): GameViewModel = ViewModelProvider(activity, GameViewModel.Factory)[GameViewModel::class.java]

/** The game of the app as it is open in [activity], once it is read. */
fun openedGame(activity: ComponentActivity): Game {
    // Asked for first: the model, and with it the reading, begins at the first use.
    val model = model(activity)
    settle()
    return checkNotNull(model.game) { "no game is shown" }
}
