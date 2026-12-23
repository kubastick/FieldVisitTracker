package localhost.company.myapplication.presentation.screens.history.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import localhost.company.myapplication.R
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

private const val ROWS = 4

/** Shows where the visits will appear while they are being loaded. */
@Composable
fun HistorySkeleton(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.history_loading)
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
    )

    Column(
        modifier
            .semantics { contentDescription = description }
            .graphicsLayer { this.alpha = alpha }
            .padding(horizontal = 24.dp),
    ) {
        Bar(width = 200.dp, height = 16.dp, Modifier.padding(top = 28.dp, bottom = 8.dp))
        repeat(ROWS) {
            SkeletonRow()
            HorizontalDivider()
        }
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Bar(width = 150.dp, height = 20.dp)
            Bar(width = 120.dp, height = 14.dp)
            Bar(width = 100.dp, height = 12.dp)
        }
        Bar(width = 72.dp, height = 20.dp)
    }
}

@Composable
private fun Bar(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(width)
            .height(height)
            .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp)),
    )
}

@Preview
@Composable
private fun HistorySkeletonPreview() {
    FieldVisitTimeTrackerTheme {
        HistorySkeleton()
    }
}
