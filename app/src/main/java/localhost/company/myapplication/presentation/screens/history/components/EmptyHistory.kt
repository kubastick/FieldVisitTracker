package localhost.company.myapplication.presentation.screens.history.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import localhost.company.myapplication.R
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

private val CaseSize = 112.dp
private val BladeHeight = 32.dp
private val HookHeight = 44.dp
private val MarkGap = 10.dp
private const val MARKS_PER_MAJOR = 5

@Composable
fun EmptyHistory(modifier: Modifier = Modifier) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        TapeMeasure()
        Spacer(Modifier.height(40.dp))
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.history_empty_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A tape measure whose blank blade is pulled out once. Only decoration, so it has no semantics. */
@Composable
private fun TapeMeasure() {
    val case = MaterialTheme.colorScheme.onSurface
    val blade = MaterialTheme.colorScheme.secondaryContainer
    val marks = MaterialTheme.colorScheme.onSecondaryContainer
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pulledOut = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        pulledOut.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(CaseSize + HookHeight - BladeHeight)
            .graphicsLayer { scaleX = if (isRtl) -1f else 1f },
    ) {
        drawBlade(pulledOut.value, blade, marks, hook = case)
        drawCase(case, hub = blade)
    }
}

private fun DrawScope.drawCase(color: Color, hub: Color) {
    val size = CaseSize.toPx()
    val center = Offset(size / 2, size / 2)
    drawRoundRect(color, size = Size(size, size), cornerRadius = CornerRadius(28.dp.toPx()))
    drawCircle(hub, radius = 30.dp.toPx(), center = center)
    drawCircle(color, radius = 8.dp.toPx(), center = center)
}

private fun DrawScope.drawBlade(pulledOut: Float, color: Color, marks: Color, hook: Color) {
    // Starts behind the case, so that no gap shows at its rounded corner.
    val start = CaseSize.toPx() / 2
    val top = CaseSize.toPx() - BladeHeight.toPx()
    val hookWidth = 4.dp.toPx()
    val pulledIn = CaseSize.toPx()
    val end = pulledIn + (size.width - pulledIn - hookWidth) * pulledOut

    drawRect(color, Offset(start, top), Size(end - start, BladeHeight.toPx()))
    // Counted from the hook, like on a real tape, so that the marks move with the blade.
    var mark = 1
    while (end - mark * MarkGap.toPx() > start) {
        val x = end - mark * MarkGap.toPx()
        val height = if (mark % MARKS_PER_MAJOR == 0) 18.dp else 8.dp
        drawLine(marks, Offset(x, top), Offset(x, top + height.toPx()), 2.dp.toPx())
        mark++
    }
    drawRect(hook, Offset(end, top), Size(hookWidth, HookHeight.toPx()))
}

@Preview
@Composable
private fun EmptyHistoryPreview() {
    FieldVisitTimeTrackerTheme {
        EmptyHistory()
    }
}
