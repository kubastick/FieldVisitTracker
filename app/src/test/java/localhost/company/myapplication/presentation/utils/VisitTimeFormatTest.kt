package localhost.company.myapplication.presentation.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import localhost.company.myapplication.at
import org.junit.Assert.assertEquals
import org.junit.Test

class VisitTimeFormatTest {
    private val format = VisitTimeFormat(
        zone = ZoneId.of("Europe/Prague"),
        time = DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH),
        dayAndTime = DateTimeFormatter.ofPattern("d MMM H:mm", Locale.ENGLISH),
        day = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH),
    )

    @Test
    fun `shows time in the technician's zone`() {
        assertEquals("9:00", format.time(at("08:00")))
    }

    @Test
    fun `adds the date only when the local day differs`() {
        // 23:30 UTC on 5 January is already 6 January in Prague.
        assertEquals("6 Jan 0:30", format.time(at("23:30"), reference = at("20:00")))
        assertEquals("22:30", format.time(at("21:30"), reference = at("20:00")))
    }

    @Test
    fun `day follows the technician's zone`() {
        assertEquals("6 January 2026", format.day(Instant.parse("2026-01-05T23:30:00Z")))
    }
}
