package space.nullvector.afpuzzle

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import space.nullvector.afpuzzle.game.Cell

/** The one test run at every API level from 29 to the one the app targets (ADR-0004, point 4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31, 32, 33, 34, 35, 36])
class OpenAtEveryApiLevelTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    // REQ-0031, REQ-0011, REQ-0020
    @Test
    fun theAppOpensPlacesAPieceAndShowsTheScore() {
        assertTrue(Build.VERSION.SDK_INT in 29..36)
        val game = openedGame(rule.activity)
        rule.waitForIdle()
        rule.onNodeWithTag("score")
            .assertIsDisplayed()
            .assertTextEquals(rule.activity.getString(R.string.score, 0L))

        rule.drag(game, 0, Cell(0, 0))
        rule.release()
        // One point for each cell, as the configuration is delivered.
        val points = game.offer[0].cells.size.toLong() * game.config.pointsPerCell
        rule.onNodeWithTag("score").assertTextEquals(rule.activity.getString(R.string.score, points))
    }
}
