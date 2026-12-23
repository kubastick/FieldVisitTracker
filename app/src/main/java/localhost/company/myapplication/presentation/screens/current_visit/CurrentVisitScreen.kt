package localhost.company.myapplication.presentation.screens.current_visit

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.presentation.components.ErrorMessage
import localhost.company.myapplication.presentation.components.ScreenTopBar
import localhost.company.myapplication.presentation.screens.current_visit.components.StartVisitForm
import localhost.company.myapplication.presentation.screens.current_visit.components.VisitInProgress
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

@Composable
fun CurrentVisitScreen(
    onLoaded: () -> Unit,
    onHistoryClick: () -> Unit,
    onVisitFinished: (visitId: Long) -> Unit,
    viewModel: CurrentVisitViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val currentOnVisitFinished by rememberUpdatedState(onVisitFinished)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CurrentVisitUiEvent.VisitFinished -> currentOnVisitFinished(event.visitId)
                // Launched, so that a message on screen doesn't hold back the next event.
                is CurrentVisitUiEvent.ShowMessage -> launch {
                    snackbarHostState.showSnackbar(resources.getString(event.message))
                }
            }
        }
    }

    CurrentVisitContent(
        state = state,
        onHistoryClick = onHistoryClick,
        onCustomerSelect = viewModel::onCustomerSelect,
        onJobNameChange = viewModel::onJobNameChange,
        onStartClick = viewModel::onStartClick,
        onPauseClick = viewModel::onPauseClick,
        onResumeClick = viewModel::onResumeClick,
        onFinishClick = viewModel::onFinishClick,
        onFinishConfirm = viewModel::onFinishConfirm,
        onFinishDismiss = viewModel::onFinishDismiss,
        snackbarHostState = snackbarHostState,
        onLoaded = onLoaded,
    )
}

@Composable
fun CurrentVisitContent(
    state: CurrentVisitUiState,
    onHistoryClick: () -> Unit,
    onCustomerSelect: (Customer) -> Unit,
    onJobNameChange: (String) -> Unit,
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    onFinishConfirm: () -> Unit,
    onFinishDismiss: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onLoaded: () -> Unit = {},
) {
    val isLoading = state is CurrentVisitUiState.Loading
    val currentOnLoaded by rememberUpdatedState(onLoaded)

    LaunchedEffect(isLoading) {
        if (!isLoading) currentOnLoaded()
    }

    when (state) {
        // Hidden behind the splash screen, which stays until loading is over.
        CurrentVisitUiState.Loading -> Surface(Modifier.fillMaxSize()) {}

        CurrentVisitUiState.LoadFailed -> Scaffold { padding ->
            ErrorMessage(stringResource(R.string.load_failed), Modifier.padding(padding))
        }

        is CurrentVisitUiState.NotStarted -> StartVisitForm(
            state = state,
            topBar = {
                ScreenTopBar(
                    title = stringResource(R.string.start_visit_title),
                    actions = { HistoryButton(onHistoryClick) },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            onCustomerSelect = onCustomerSelect,
            onJobNameChange = onJobNameChange,
            onStartClick = onStartClick,
        )

        is CurrentVisitUiState.InProgress -> VisitInProgress(
            state = state,
            topBar = {
                ScreenTopBar(title = "", actions = { HistoryButton(onHistoryClick) })
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            onPauseClick = onPauseClick,
            onResumeClick = onResumeClick,
            onFinishClick = onFinishClick,
            onFinishConfirm = onFinishConfirm,
            onFinishDismiss = onFinishDismiss,
        )
    }
}

@Composable
private fun HistoryButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(stringResource(R.string.history_title))
    }
}

@Composable
private fun PreviewContent(state: CurrentVisitUiState) {
    FieldVisitTimeTrackerTheme {
        CurrentVisitContent(
            state = state,
            onHistoryClick = {},
            onCustomerSelect = {},
            onJobNameChange = {},
            onStartClick = {},
            onPauseClick = {},
            onResumeClick = {},
            onFinishClick = {},
            onFinishConfirm = {},
            onFinishDismiss = {},
        )
    }
}

private val previewCustomer = Customer(id = 1, name = "Larkfield Bakery")

private val previewVisit = Visit(
    id = 1,
    customer = previewCustomer,
    jobName = "Boiler service",
    startedAt = Instant.parse("2026-01-05T08:30:00Z"),
    finishedAt = null,
    breaks = listOf(
        VisitBreak(
            startedAt = Instant.parse("2026-01-05T09:10:00Z"),
            endedAt = Instant.parse("2026-01-05T09:22:00Z"),
        ),
    ),
    note = null,
)

@Preview
@Composable
private fun NotStartedPreview() = PreviewContent(
    CurrentVisitUiState.NotStarted(
        customers = listOf(previewCustomer, Customer(id = 2, name = "Osprey Court Apartments")),
        selectedCustomer = previewCustomer,
        jobName = "Boiler service",
    ),
)

@Preview
@Composable
private fun WorkingPreview() = PreviewContent(
    CurrentVisitUiState.InProgress(previewVisit, now = Instant.parse("2026-01-05T10:06:07Z")),
)

@Preview
@Composable
private fun PausedPreview() = PreviewContent(
    CurrentVisitUiState.InProgress(
        visit = previewVisit.copy(
            breaks = previewVisit.breaks +
                VisitBreak(startedAt = Instant.parse("2026-01-05T10:00:00Z"), endedAt = null),
        ),
        now = Instant.parse("2026-01-05T10:06:07Z"),
    ),
)
