package localhost.company.myapplication

import androidx.test.core.app.ActivityScenario
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/**
 * Doesn't use a Compose test rule: it holds back composition until the activity has launched, which
 * can't happen before composition lets the splash screen go.
 */
@HiltAndroidTest
class MainActivityTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    /** An activity that is kept from drawing never becomes idle, so the test would wait forever. */
    @get:Rule(order = 1)
    val timeout: Timeout = Timeout.seconds(30)

    @Test
    fun splashScreenGoesAwayWhenRestoredOnAnotherScreen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            click(string(R.string.history_title))
            find(string(R.string.back))

            scenario.recreate()

            find(string(R.string.back))
        }
    }
}
