package localhost.company.myapplication.presentation.screens.current_visit.components

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import java.time.Duration
import java.time.Instant
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.components.LargeButton
import localhost.company.myapplication.presentation.components.LargeOutlinedButton
import localhost.company.myapplication.presentation.components.VisitTape
import localhost.company.myapplication.presentation.components.bottomBarInsets
import localhost.company.myapplication.presentation.screens.current_visit.CurrentVisitUiState
import localhost.company.myapplication.presentation.utils.durationText
import localhost.company.myapplication.presentation.utils.rememberVisitTimeFormat
import localhost.company.myapplication.presentation.utils.toTimerText
import localhost.company.myapplication.ui.theme.BladeYellow
import localhost.company.myapplication.ui.theme.Ink
import localhost.company.myapplication.ui.theme.PausedBlue

/** Until a visit is this long, its tape visibly grows across the screen. */
private val MinTapeSpan = Duration.ofMinutes(30)

/** Below this, as on a phone in landscape, the timer doesn't fit under the job. */
private val ShortWindowHeight = 480.dp

private val InkOnColor = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = Ink,
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
)

@Composable
fun VisitInProgress(
    state: CurrentVisitUiState.InProgress,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    onFinishConfirm: () -> Unit,
    onFinishDismiss: () -> Unit,
) {
    val isShort = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < ShortWindowHeight
    }
    val background by animateColorAsState(if (state.visit.isPaused) PausedBlue else BladeYellow)

    // Yellow and blue mean the same in the light and dark theme, so everything on them is ink.
    MaterialTheme(colorScheme = InkOnColor) {
        DarkSystemBarIcons()
        Scaffold(
            containerColor = background,
            contentColor = Ink,
            topBar = topBar,
            snackbarHost = snackbarHost,
            bottomBar = {
                VisitActions(state.visit.isPaused, onPauseClick, onResumeClick, onFinishClick)
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isShort) {
                    JobBesideTimer(state.visit, state.now)
                } else {
                    JobAboveTimer(state.visit, state.now)
                }
                Spacer(Modifier.height(if (isShort) 12.dp else 32.dp))
                VisitTape(state.visit, state.now, minSpan = MinTapeSpan)
                Spacer(Modifier.height(16.dp))
                StartAndBreaks(state.visit, state.now)
            }
        }
    }

    if (state.isConfirmingFinish) {
        FinishDialog(onConfirm = onFinishConfirm, onDismiss = onFinishDismiss)
    }
}

@Composable
private fun JobAboveTimer(visit: Visit, now: Instant) {
    Column(Modifier.padding(horizontal = 24.dp)) {
        Job(visit)
        Spacer(Modifier.height(40.dp))
        Timer(visit, now)
        WorkingOrPaused(visit, now)
    }
}

/** Keeps the timer in view in landscape. */
@Composable
private fun JobBesideTimer(visit: Visit, now: Instant) {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Job(visit)
            Spacer(Modifier.height(8.dp))
            WorkingOrPaused(visit, now)
        }
        Timer(visit, now, Modifier.weight(1f))
    }
}

@Composable
private fun Job(visit: Visit) {
    Text(visit.jobName, style = MaterialTheme.typography.headlineLarge)
    Text(visit.customer.name, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Timer(visit: Visit, now: Instant, modifier: Modifier = Modifier) {
    val worked = visit.workedAt(now)
    val description = stringResource(R.string.worked_description, durationText(worked))

    Text(
        text = worked.toTimerText(),
        style = MaterialTheme.typography.displayLarge,
        autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = 128.sp),
        maxLines = 1,
        modifier = modifier.semantics { contentDescription = description },
    )
}

@Composable
private fun WorkingOrPaused(visit: Visit, now: Instant) {
    val timeFormat = rememberVisitTimeFormat()
    val pausedSince = visit.currentBreak?.startedAt

    Text(
        text = if (pausedSince == null) {
            stringResource(R.string.working)
        } else {
            stringResource(R.string.paused_since, timeFormat.time(pausedSince, now))
        },
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun StartAndBreaks(visit: Visit, now: Instant) {
    val timeFormat = rememberVisitTimeFormat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(40.dp),
    ) {
        Fact(stringResource(R.string.started_label), timeFormat.time(visit.startedAt, now))
        if (visit.breaks.isNotEmpty()) {
            Fact(stringResource(R.string.breaks_label), durationText(visit.breakTimeAt(now)))
        }
    }
}

@Composable
private fun Fact(label: String, value: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun VisitActions(
    isPaused: Boolean,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bottomBarInsets()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LargeButton(
            text = stringResource(if (isPaused) R.string.resume else R.string.pause),
            onClick = if (isPaused) onResumeClick else onPauseClick,
            modifier = Modifier.weight(3f),
        )
        LargeOutlinedButton(
            text = stringResource(R.string.finish),
            onClick = onFinishClick,
            modifier = Modifier.weight(2f),
        )
    }
}

@Composable
private fun FinishDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.finish_visit_title)) },
        text = { Text(stringResource(R.string.finish_visit_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.finish_visit)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep_tracking)) }
        },
    )
}

/** The dark theme has light icons, which can't be read on yellow. */
@Composable
private fun DarkSystemBarIcons() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current

    DisposableEffect(window, view) {
        val controller = WindowCompat.getInsetsController(window, view)
        val hadDarkStatusIcons = controller.isAppearanceLightStatusBars
        val hadDarkNavigationIcons = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        // Older versions put a dark scrim behind the navigation bar, where light icons are right.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            controller.isAppearanceLightNavigationBars = true
        }
        onDispose {
            controller.isAppearanceLightStatusBars = hadDarkStatusIcons
            controller.isAppearanceLightNavigationBars = hadDarkNavigationIcons
        }
    }
}
