package localhost.company.myapplication.presentation.utils

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import java.time.Duration
import java.util.Locale
import localhost.company.myapplication.R

/** Hours, minutes and seconds for a running timer, such as 1:04:09. */
fun Duration.toTimerText(locale: Locale = Locale.getDefault()): String =
    String.format(locale, "%d:%02d:%02d", toHours(), toMinutes() % 60, seconds % 60)

/** A duration to read at a glance, such as "1 h 4 min". */
@Composable
fun durationText(duration: Duration): String = LocalResources.current.durationText(duration)

fun Resources.durationText(duration: Duration): String {
    val hours = duration.toHours().toInt()
    val minutes = (duration.toMinutes() % 60).toInt()
    return when {
        hours > 0 -> getString(R.string.duration_hours_minutes, hours, minutes)
        minutes > 0 -> getString(R.string.duration_minutes, minutes)
        else -> getString(R.string.duration_seconds, duration.seconds.toInt())
    }
}
