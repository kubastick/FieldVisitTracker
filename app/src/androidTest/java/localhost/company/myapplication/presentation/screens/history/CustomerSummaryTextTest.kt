package localhost.company.myapplication.presentation.screens.history

import androidx.test.platform.app.InstrumentationRegistry
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import localhost.company.myapplication.bakery
import localhost.company.myapplication.domain.visit.models.CustomerSummary
import localhost.company.myapplication.domain.visit.models.SummarizedVisit
import localhost.company.myapplication.presentation.utils.VisitTimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

/** Runs on a device because the text comes from the app's resources. */
class CustomerSummaryTextTest {
    private val resources =
        InstrumentationRegistry.getInstrumentation().targetContext.resources
    private val day = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    private val timeFormat = VisitTimeFormat(
        zone = ZoneId.of("Europe/Prague"),
        time = day,
        dayAndTime = day,
        day = day,
    )

    @Test
    fun listsEachVisitAndTheTotal() {
        val summary = CustomerSummary(
            customer = bakery,
            visits = listOf(
                // Already 6 January in Prague.
                SummarizedVisit(
                    jobName = "Boiler service",
                    startedAt = Instant.parse("2026-01-05T23:30:00Z"),
                    worked = Duration.ofMinutes(84),
                ),
                SummarizedVisit(
                    jobName = "100% check",
                    startedAt = Instant.parse("2026-01-04T08:00:00Z"),
                    worked = Duration.ofMinutes(20),
                ),
            ),
        )

        assertEquals(
            """
            Completed visits for Larkfield Bakery

            6 January 2026
            Boiler service: 1 h 24 min

            4 January 2026
            100% check: 20 min

            Total time: 1 h 44 min
            """.trimIndent(),
            summary.toPlainText(resources, timeFormat),
        )
    }

    @Test
    fun totalMatchesTheListWhenAVisitIsShorterThanAMinute() {
        assertEquals("Total time: 10 min 40 s", totalOf(600, 40))
        assertEquals("Total time: 1 min 20 s", totalOf(40, 40))
        assertEquals("Total time: 40 s", totalOf(40))
        assertEquals("Total time: 1 h 0 min", totalOf(3_600))
    }

    private fun totalOf(vararg seconds: Long): String {
        val visits = seconds.map {
            SummarizedVisit("Boiler service", Instant.EPOCH, Duration.ofSeconds(it))
        }
        return CustomerSummary(bakery, visits).toPlainText(resources, timeFormat).lines().last()
    }
}
