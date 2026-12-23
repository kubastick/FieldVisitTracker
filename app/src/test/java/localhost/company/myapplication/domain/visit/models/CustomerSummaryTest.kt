package localhost.company.myapplication.domain.visit.models

import java.time.Duration
import localhost.company.myapplication.apartments
import localhost.company.myapplication.at
import localhost.company.myapplication.bakery
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CustomerSummaryTest {
    @Test
    fun `has only the finished visits of the customer, in the same order`() {
        val visits = listOf(
            visit(id = 4, startedAt = at("14:00")),
            visit(id = 3, startedAt = at("12:00"), finishedAt = at("13:00")),
            visit(id = 2, customer = apartments, startedAt = at("10:00"), finishedAt = at("11:00")),
            visit(id = 1, startedAt = at("08:00"), finishedAt = at("08:30")),
        )

        assertEquals(
            CustomerSummary(
                customer = bakery,
                visits = listOf(
                    SummarizedVisit("Boiler service", at("12:00"), Duration.ofHours(1)),
                    SummarizedVisit("Boiler service", at("08:00"), Duration.ofMinutes(30)),
                ),
            ),
            visits.summarizeFor(bakery),
        )
    }

    @Test
    fun `leaves out notes`() {
        val visits = listOf(visit(finishedAt = at("09:00"), note = "Valve is stiff"))

        assertFalse("Valve is stiff" in visits.summarizeFor(bakery).toString())
    }

    @Test
    fun `durations don't include breaks`() {
        val visits = listOf(
            visit(
                finishedAt = at("10:00"),
                breaks = listOf(VisitBreak(startedAt = at("08:30"), endedAt = at("09:00"))),
            ),
        )

        assertEquals(Duration.ofMinutes(90), visits.summarizeFor(bakery).totalWorked)
    }

    @Test
    fun `total is the sum of the listed whole minutes`() {
        val visits = List(3) { visit(finishedAt = at("08:10").plusSeconds(40)) }

        val summary = visits.summarizeFor(bakery)

        assertEquals(List(3) { Duration.ofMinutes(10) }, summary.visits.map { it.worked })
        assertEquals(Duration.ofMinutes(30), summary.totalWorked)
    }

    @Test
    fun `visits shorter than a minute are listed and added up in whole seconds`() {
        val visits = List(2) { visit(finishedAt = at("08:00").plusMillis(40_900)) }

        val summary = visits.summarizeFor(bakery)

        assertEquals(List(2) { Duration.ofSeconds(40) }, summary.visits.map { it.worked })
        assertEquals(Duration.ofSeconds(80), summary.totalWorked)
    }
}
