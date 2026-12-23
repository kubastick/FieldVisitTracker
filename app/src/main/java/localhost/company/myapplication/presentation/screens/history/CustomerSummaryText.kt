package localhost.company.myapplication.presentation.screens.history

import android.content.res.Resources
import java.time.Duration
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.models.CustomerSummary
import localhost.company.myapplication.presentation.utils.VisitTimeFormat
import localhost.company.myapplication.presentation.utils.durationText

/** The summary as plain text that reads well in any app it is shared to. */
fun CustomerSummary.toPlainText(resources: Resources, timeFormat: VisitTimeFormat): String {
    val title = resources.getString(R.string.summary_title, customer.name)
    val visits = visits.map { visit ->
        val job = resources.getString(
            R.string.summary_job,
            visit.jobName,
            resources.durationText(visit.worked),
        )
        "${timeFormat.day(visit.startedAt)}\n$job"
    }
    val total = resources.getString(R.string.summary_total, resources.totalText(totalWorked))

    return (listOf(title) + visits + total).joinToString("\n\n")
}

/** Keeps the seconds that visits shorter than a minute add, so that the total matches the list. */
private fun Resources.totalText(total: Duration): String {
    val seconds = Duration.ofSeconds(total.seconds % 60)
    return if (total.toMinutes() > 0 && !seconds.isZero) {
        "${durationText(total)} ${durationText(seconds)}"
    } else {
        durationText(total)
    }
}
