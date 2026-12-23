package localhost.company.myapplication.presentation.utils

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RememberVisitTimeFormatTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val originalTimeZone = TimeZone.getDefault()

    @After
    fun tearDown() = TimeZone.setDefault(originalTimeZone)

    @Test
    fun followsATimeZoneChangedInTheBackground() {
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        var format: VisitTimeFormat? = null
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))
        composeRule.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                format = rememberVisitTimeFormat()
            }
        }
        composeRule.runOnIdle { assertEquals(ZoneId.of("Europe/Prague"), format?.zone) }

        composeRule.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
        composeRule.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }

        composeRule.runOnIdle { assertEquals(ZoneId.of("Asia/Tokyo"), format?.zone) }
    }
}
