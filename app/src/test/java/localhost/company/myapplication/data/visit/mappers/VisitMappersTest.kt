package localhost.company.myapplication.data.visit.mappers

import localhost.company.myapplication.apartments
import localhost.company.myapplication.at
import localhost.company.myapplication.bakery
import localhost.company.myapplication.data.visit.entities.VisitBreakEntity
import localhost.company.myapplication.data.visit.entities.VisitEntity
import localhost.company.myapplication.data.visit.entities.VisitWithBreaks
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VisitMappersTest {
    @Test
    fun `maps every field and orders breaks as they were taken`() {
        val entity = VisitWithBreaks(
            visit = VisitEntity(
                id = 7,
                customerId = 1,
                jobName = "Boiler service",
                startedAt = at("08:00"),
                finishedAt = at("10:00"),
                note = "Valve is stiff",
            ),
            breaks = listOf(
                VisitBreakEntity(id = 2, visitId = 7, startedAt = at("09:00"), endedAt = at("09:10")),
                VisitBreakEntity(id = 1, visitId = 7, startedAt = at("08:30"), endedAt = at("08:40")),
            ),
        )

        assertEquals(
            visit(
                id = 7,
                finishedAt = at("10:00"),
                breaks = listOf(
                    VisitBreak(at("08:30"), at("08:40")),
                    VisitBreak(at("09:00"), at("09:10")),
                ),
                note = "Valve is stiff",
            ),
            entity.toDomain(listOf(apartments, bakery)),
        )
    }

    @Test
    fun `visit with an unknown customer is reported`() {
        val entity = VisitWithBreaks(
            visit = VisitEntity(
                id = 7,
                customerId = 99,
                jobName = "Boiler service",
                startedAt = at("08:00"),
            ),
            breaks = emptyList(),
        )

        assertThrows(IllegalStateException::class.java) { entity.toDomain(listOf(bakery)) }
    }
}
