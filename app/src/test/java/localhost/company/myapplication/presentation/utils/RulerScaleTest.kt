package localhost.company.myapplication.presentation.utils

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RulerScaleTest {
    @Test
    fun `marks get further apart as the visit gets longer`() {
        fun markEvery(span: Duration) = RulerScale.forSpan(span)?.markEvery

        assertEquals(Duration.ofMinutes(1), markEvery(Duration.ofMinutes(30)))
        assertEquals(Duration.ofMinutes(5), markEvery(Duration.ofHours(2)))
        assertEquals(Duration.ofMinutes(15), markEvery(Duration.ofHours(8)))
        assertEquals(Duration.ofHours(1), markEvery(Duration.ofHours(24)))
    }

    @Test
    fun `visit left running for days has no marks`() {
        assertNull(RulerScale.forSpan(Duration.ofDays(3)))
    }
}
