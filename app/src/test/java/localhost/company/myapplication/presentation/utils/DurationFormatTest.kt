package localhost.company.myapplication.presentation.utils

import java.time.Duration
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {
    @Test
    fun `timer pads minutes and seconds but not hours`() {
        assertEquals("0:00:00", Duration.ZERO.toTimerText(Locale.ENGLISH))
        assertEquals("1:04:09", Duration.ofSeconds(3_849).toTimerText(Locale.ENGLISH))
    }

    @Test
    fun `timer keeps counting hours past a day`() {
        assertEquals("30:00:59", Duration.ofHours(30).plusSeconds(59).toTimerText(Locale.ENGLISH))
    }
}
