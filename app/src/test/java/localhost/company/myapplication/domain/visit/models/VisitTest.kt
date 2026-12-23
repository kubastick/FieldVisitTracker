package localhost.company.myapplication.domain.visit.models

import java.time.Duration
import localhost.company.myapplication.at
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitTest {
    @Test
    fun `time worked runs from the start until now`() {
        assertEquals(Duration.ofMinutes(90), visit().workedAt(at("09:30")))
    }

    @Test
    fun `time worked leaves out every break`() {
        val visit = visit(
            breaks = listOf(
                VisitBreak(at("08:30"), at("08:45")),
                VisitBreak(at("09:00"), at("09:05")),
            ),
        )

        assertEquals(Duration.ofMinutes(100), visit.workedAt(at("10:00")))
        assertEquals(Duration.ofMinutes(20), visit.breakTimeAt(at("10:00")))
    }

    @Test
    fun `time worked stands still while paused`() {
        val visit = visit(breaks = listOf(VisitBreak(at("08:30"), endedAt = null)))

        assertTrue(visit.isPaused)
        assertEquals(Duration.ofMinutes(30), visit.workedAt(at("08:30")))
        assertEquals(Duration.ofMinutes(30), visit.workedAt(at("12:00")))
        assertEquals(Duration.ofMinutes(210), visit.breakTimeAt(at("12:00")))
    }

    @Test
    fun `nothing changes after the visit is finished`() {
        val visit = visit(
            finishedAt = at("10:00"),
            breaks = listOf(VisitBreak(at("09:00"), at("09:15"))),
        )

        assertFalse(visit.isPaused)
        assertEquals(Duration.ofMinutes(105), visit.workedAt(at("23:00")))
        assertEquals(TimePeriod(at("08:00"), at("10:00")), visit.periodAt(at("23:00")))
    }

    @Test
    fun `visit finished during a break counts work up to the break`() {
        val visit = visit(
            finishedAt = at("10:00"),
            breaks = listOf(VisitBreak(at("09:00"), at("10:00"))),
        )

        assertEquals(Duration.ofMinutes(60), visit.workedAt(at("10:00")))
    }

    @Test
    fun `work periods are the stretches between breaks`() {
        val visit = visit(breaks = listOf(VisitBreak(at("08:30"), at("08:45"))))

        assertEquals(
            listOf(TimePeriod(at("08:00"), at("08:30")), TimePeriod(at("08:45"), at("09:00"))),
            visit.workPeriodsAt(at("09:00")),
        )
    }

    @Test
    fun `break is in progress until it ends`() {
        assertTrue(VisitBreak(at("08:30"), endedAt = null).isInProgress)
        assertFalse(VisitBreak(at("08:30"), at("08:45")).isInProgress)
    }

    @Test
    fun `clock moved back never gives negative time`() {
        assertEquals(Duration.ZERO, visit().workedAt(at("07:00")))
        assertEquals(Duration.ZERO, visit().periodAt(at("07:00")).duration)
    }
}
