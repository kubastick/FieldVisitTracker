package localhost.company.myapplication.presentation.screens.history

import java.time.LocalDate
import java.time.ZoneId
import localhost.company.myapplication.at
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Test

class VisitsByDayTest {
    @Test
    fun `visits are grouped by the technician's day, most recent first`() {
        // 23:30 UTC on 5 January is already 6 January in Prague.
        val late = visit(id = 3, startedAt = at("23:30"))
        val afternoon = visit(id = 2, startedAt = at("14:00"))
        val morning = visit(id = 1, startedAt = at("08:00"))

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 6) to listOf(late),
                LocalDate.of(2026, 1, 5) to listOf(afternoon, morning),
            ),
            listOf(late, afternoon, morning).groupByDay(ZoneId.of("Europe/Prague")).toList(),
        )
    }
}
