package acceptance.delivered

import acceptance.App
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Shows that the run of the acceptance tests works; it stands for no requirement. */
@RunWith(RobolectricTestRunner::class)
class OpenTheAppTest {
    @get:Rule
    val app = App()

    @Test
    fun the_app_opens_and_shows_its_score() {
        app.open()
        app.await(hasText("Score: 0")).assertIsDisplayed()
    }
}
