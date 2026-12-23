package localhost.company.myapplication.presentation.utils

import android.content.ContextWrapper
import android.content.Intent
import androidx.core.content.IntentCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTextTest {
    private val startedIntents = mutableListOf<Intent>()
    private val context = object : ContextWrapper(
        InstrumentationRegistry.getInstrumentation().targetContext,
    ) {
        override fun startActivity(intent: Intent) {
            startedIntents += intent
        }
    }

    @Test
    fun opensTheShareMenuWithTheText() {
        val text = "a".repeat(MAX_SHARED_TEXT_LENGTH)

        assertTrue(context.shareText(text))

        val chooser = startedIntents.single()
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val shared =
            IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SEND, shared?.action)
        assertEquals("text/plain", shared?.type)
        assertEquals(text, shared?.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun textThatIsTooLongIsNotShared() {
        assertFalse(context.shareText("a".repeat(MAX_SHARED_TEXT_LENGTH + 1)))

        assertEquals(emptyList<Intent>(), startedIntents)
    }
}
