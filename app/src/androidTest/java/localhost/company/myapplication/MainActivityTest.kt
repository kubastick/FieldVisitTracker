package localhost.company.myapplication

import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/**
 * Doesn't use a Compose test rule: it holds back composition until the activity has launched, which
 * can't happen before composition lets the splash screen go.
 */
class MainActivityTest {
    /** An activity that is kept from drawing never becomes idle, so the test would wait forever. */
    @get:Rule
    val timeout: Timeout = Timeout.seconds(30)

    @Test
    fun splashScreenGoesAwayWhenRestoredOnAnotherScreen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            find(string(R.string.history_title)).click()
            find(string(R.string.back))

            scenario.recreate()

            find(string(R.string.back))
        }
    }

    /** Waits for a node with this text or content description on the real screen. */
    private fun find(text: String): AccessibilityNodeInfo {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            automation.rootInActiveWindow
                ?.withDescendants()
                ?.find { it.text?.toString() == text || it.contentDescription?.toString() == text }
                ?.let { return it }
            SystemClock.sleep(100)
        }
        throw AssertionError("\"$text\" is not on the screen")
    }

    /** Compose doesn't support finding nodes by text through the accessibility API. */
    private fun AccessibilityNodeInfo.withDescendants(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@withDescendants)
        for (index in 0 until childCount) {
            getChild(index)?.let { yieldAll(it.withDescendants()) }
        }
    }

    private fun AccessibilityNodeInfo.click() {
        val clickable = generateSequence(this) { it.parent }.first { it.isClickable }
        assertTrue(clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }
}
