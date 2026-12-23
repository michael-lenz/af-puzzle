package space.nullvector.afpuzzle

import android.os.Build
import androidx.core.view.WindowCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The status bar's icons against what lies behind them, at every API level the app runs on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29, 30, 31, 32, 33, 34, 35, 36])
class SystemBarsTest {
    @get:Rule
    val rule = ActivityScenarioRule(MainActivity::class.java)

    // From API level 35 on the app is drawn behind a transparent status bar, over its near-white
    // screen, so the icons are dark there. Below it the bar keeps the theme's dark colour.
    @Test
    fun theStatusBarIconsAreDarkOnlyWhereTheScreenLiesBehindThem() {
        rule.scenario.onActivity { activity ->
            val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            assertEquals(Build.VERSION.SDK_INT >= 35, bars.isAppearanceLightStatusBars)
        }
    }
}
