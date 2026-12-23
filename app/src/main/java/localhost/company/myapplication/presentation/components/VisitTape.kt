package localhost.company.myapplication.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.utils.RulerScale

private val WorkHeight = 32.dp
private val MarkHeight = 8.dp
private val MajorMarkHeight = 18.dp

/**
 * A visit drawn as a measuring tape: solid where there was work, with gaps for the breaks.
 *
 * The tape fills the width once the visit is as long as [minSpan]. It has no semantics, so show the
 * same times as text next to it.
 */
@Composable
fun VisitTape(
    visit: Visit,
    now: Instant,
    modifier: Modifier = Modifier,
    minSpan: Duration = Duration.ZERO,
) {
    val color = LocalContentColor.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val span = maxOf(visit.periodAt(now).duration, minSpan)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(WorkHeight + MajorMarkHeight)
            .graphicsLayer { scaleX = if (isRtl) -1f else 1f },
    ) {
        if (span > Duration.ZERO) {
            drawWork(visit, now, span, color)
            drawMarks(span, color)
        }
    }
}

private fun DrawScope.drawWork(visit: Visit, now: Instant, span: Duration, color: Color) {
    for (period in visit.workPeriodsAt(now)) {
        val start = xOf(Duration.between(visit.startedAt, period.start), span)
        val width = xOf(period.duration, span)
        drawRect(color, Offset(start, 0f), Size(width, WorkHeight.toPx()))
    }
}

private fun DrawScope.drawMarks(span: Duration, color: Color) {
    val top = WorkHeight.toPx()
    val stroke = 2.dp.toPx()
    drawLine(color, Offset(0f, top), Offset(size.width, top), stroke)

    val scale = RulerScale.forSpan(span) ?: return
    var mark = 1
    while (scale.markEvery.multipliedBy(mark.toLong()) < span) {
        val x = xOf(scale.markEvery.multipliedBy(mark.toLong()), span)
        val height = if (mark % scale.marksPerMajor == 0) MajorMarkHeight else MarkHeight
        drawLine(color, Offset(x, top), Offset(x, top + height.toPx()), stroke)
        mark++
    }
}

private fun DrawScope.xOf(offset: Duration, span: Duration): Float =
    size.width * (offset.toMillis().toFloat() / span.toMillis())
