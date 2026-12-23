package localhost.company.myapplication.presentation.screens.visit_details.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.Instant
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.utils.rememberVisitTimeFormat

@Composable
fun VisitTimeline(visit: Visit, finishedAt: Instant, modifier: Modifier = Modifier) {
    val timeFormat = rememberVisitTimeFormat()
    fun time(instant: Instant) = timeFormat.time(instant, reference = visit.startedAt)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TimelineRow(stringResource(R.string.started_label), time(visit.startedAt))
        visit.breaks.forEach { visitBreak ->
            TimelineRow(
                label = stringResource(R.string.break_label),
                value = stringResource(
                    R.string.time_range,
                    time(visitBreak.startedAt),
                    time(visitBreak.endedAt ?: finishedAt),
                ),
            )
        }
        TimelineRow(stringResource(R.string.finished_label), time(finishedAt))
    }
}

@Composable
private fun TimelineRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
