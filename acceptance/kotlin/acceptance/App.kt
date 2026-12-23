package acceptance

import android.app.Activity
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment

const val APPLICATION_ID = "space.nullvector.afpuzzle"

private const val WAIT_MILLISECONDS = 5_000L

/**
 * The app as its user meets it, a rule of a test: [open] starts it, and [screen] reads and touches
 * what it displays (ADR-0015, points 9 and 13).
 */
class App : TestRule {
    val screen = createEmptyComposeRule()
    private var activity: ActivityScenario<Activity>? = null

    override fun apply(base: Statement, description: Description): Statement = screen.apply(
        object : Statement() {
            override fun evaluate() {
                try {
                    base.evaluate()
                } finally {
                    activity?.close()
                }
            }
        },
        description,
    )

    /**
     * Opens the app by its launch intent. A failure is no [AssertionError], so that it is never
     * taken for an expected one. What the app reads at its start may still be missing: wait for it
     * with [await].
     */
    fun open() {
        try {
            val context = RuntimeEnvironment.getApplication()
            val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(APPLICATION_ID)) {
                "no launch intent for $APPLICATION_ID"
            }
            activity = ActivityScenario.launch(intent)
            screen.waitForIdle()
        } catch (failure: Throwable) {
            throw IllegalStateException("the app did not open", failure)
        }
    }

    /** The one [part] of the screen, once it is there; an [AssertionError] where it does not come. */
    fun await(part: SemanticsMatcher): SemanticsNodeInteraction = asked {
        screen.waitUntil(WAIT_MILLISECONDS) { screen.onAllNodes(part).fetchSemanticsNodes().isNotEmpty() }
        screen.onNode(part)
    }
}

/**
 * Runs what the app is asked to do: a wait that times out, and an exception thrown instead of doing
 * it, become an [AssertionError] (ADR-0015, point 13).
 */
fun <T> asked(action: () -> T): T = try {
    action()
} catch (timeout: ComposeTimeoutException) {
    throw AssertionError(timeout.message, timeout)
} catch (failure: Exception) {
    throw AssertionError(failure.toString(), failure)
}
