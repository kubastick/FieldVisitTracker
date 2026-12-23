package localhost.company.myapplication.presentation.utils

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Shows instants in the technician's time zone and preferred format. */
class VisitTimeFormat(
    val zone: ZoneId,
    private val time: DateTimeFormatter,
    private val dayAndTime: DateTimeFormatter,
    private val day: DateTimeFormatter,
) {
    fun time(instant: Instant): String = time.format(instant.atZone(zone))

    /** Adds the date when [instant] falls on another day than [reference], as in overnight visits. */
    fun time(instant: Instant, reference: Instant): String {
        val isSameDay = instant.atZone(zone).toLocalDate() == reference.atZone(zone).toLocalDate()
        return (if (isSameDay) time else dayAndTime).format(instant.atZone(zone))
    }

    fun day(date: LocalDate): String = day.format(date)

    fun day(instant: Instant): String = day(instant.atZone(zone).toLocalDate())
}

@Composable
fun rememberVisitTimeFormat(): VisitTimeFormat {
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    var is24Hour by remember { mutableStateOf(DateFormat.is24HourFormat(context)) }
    var zone by remember { mutableStateOf(ZoneId.systemDefault()) }
    val hours = if (is24Hour) "Hm" else "hm"

    // Both may have been changed in the phone's settings while the app was in the background.
    LifecycleResumeEffect(context) {
        is24Hour = DateFormat.is24HourFormat(context)
        zone = ZoneId.systemDefault()
        onPauseOrDispose {}
    }

    return remember(locale, hours, zone) {
        fun formatter(skeleton: String) =
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)

        VisitTimeFormat(
            zone = zone,
            time = formatter(hours),
            dayAndTime = formatter("MMMd$hours"),
            day = formatter("yMMMMEEEEd"),
        )
    }
}
