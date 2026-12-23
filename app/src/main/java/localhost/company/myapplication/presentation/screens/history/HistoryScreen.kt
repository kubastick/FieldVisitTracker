package localhost.company.myapplication.presentation.screens.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.components.ErrorMessage
import localhost.company.myapplication.presentation.components.ScreenTopBar
import localhost.company.myapplication.presentation.screens.history.components.EmptyHistory
import localhost.company.myapplication.presentation.screens.history.components.HistorySkeleton
import localhost.company.myapplication.presentation.screens.history.components.ShareDialog
import localhost.company.myapplication.presentation.utils.VisitTimeFormat
import localhost.company.myapplication.presentation.utils.durationText
import localhost.company.myapplication.presentation.utils.rememberVisitTimeFormat
import localhost.company.myapplication.presentation.utils.shareText
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onVisitClick: (visitId: Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val resources = LocalResources.current
    val timeFormat by rememberUpdatedState(rememberVisitTimeFormat())

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HistoryUiEvent.ShareSummary -> {
                    val text = event.summary.toPlainText(resources, timeFormat)
                    if (!context.shareText(text)) {
                        // Launched, so that another customer can be shared while this is showing.
                        launch {
                            snackbarHostState.showSnackbar(
                                resources.getString(R.string.share_too_long),
                            )
                        }
                    }
                }
            }
        }
    }

    HistoryContent(
        state = state,
        onBack = onBack,
        onVisitClick = onVisitClick,
        onShareClick = viewModel::onShareClick,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
fun HistoryContent(
    state: HistoryUiState,
    onBack: () -> Unit,
    onVisitClick: (visitId: Long) -> Unit,
    onShareClick: (Customer) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var isChoosingCustomer by rememberSaveable { mutableStateOf(false) }
    val customers = (state as? HistoryUiState.Loaded)?.customers.orEmpty()

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.history_title),
                onBack = onBack,
                actions = {
                    if (customers.isNotEmpty()) {
                        TextButton(onClick = { isChoosingCustomer = true }) {
                            Text(stringResource(R.string.share))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when (state) {
            HistoryUiState.Loading -> HistorySkeleton(Modifier.padding(padding))

            HistoryUiState.LoadFailed ->
                ErrorMessage(stringResource(R.string.load_failed), Modifier.padding(padding))

            is HistoryUiState.Loaded -> if (state.visits.isEmpty()) {
                EmptyHistory(Modifier.padding(padding))
            } else {
                VisitList(state.visits, onVisitClick, padding)
            }
        }
    }

    if (isChoosingCustomer && customers.isNotEmpty()) {
        ShareDialog(
            customers = customers,
            onCustomerClick = { customer ->
                isChoosingCustomer = false
                onShareClick(customer)
            },
            onDismiss = { isChoosingCustomer = false },
        )
    }
}

@Composable
private fun VisitList(
    visits: List<Visit>,
    onVisitClick: (visitId: Long) -> Unit,
    contentPadding: PaddingValues,
) {
    val timeFormat = rememberVisitTimeFormat()
    val visitsByDay = remember(visits, timeFormat.zone) {
        visits.groupByDay(timeFormat.zone)
    }

    LazyColumn(contentPadding = contentPadding) {
        visitsByDay.forEach { (day, visitsOfDay) ->
            item(key = day.toString()) {
                Text(
                    text = timeFormat.day(day),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
            }
            items(visitsOfDay, key = { it.id }) { visit ->
                VisitRow(visit, timeFormat, onClick = { onVisitClick(visit.id) })
                HorizontalDivider(Modifier.padding(horizontal = 24.dp))
            }
        }
    }
}

@Composable
private fun VisitRow(visit: Visit, timeFormat: VisitTimeFormat, onClick: () -> Unit) {
    val finishedAt = visit.finishedAt ?: return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(visit.jobName, style = MaterialTheme.typography.titleLarge)
            Text(visit.customer.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(
                    R.string.time_range,
                    timeFormat.time(visit.startedAt),
                    timeFormat.time(finishedAt, reference = visit.startedAt),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = durationText(visit.workedAt(finishedAt)),
                style = MaterialTheme.typography.titleLarge,
            )
            if (visit.note != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_note),
                    contentDescription = stringResource(R.string.history_has_note),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun HistoryPreview() {
    val visit = Visit(
        id = 1,
        customer = Customer(id = 1, name = "Larkfield Bakery"),
        jobName = "Boiler service",
        startedAt = Instant.parse("2026-01-05T08:30:00Z"),
        finishedAt = Instant.parse("2026-01-05T09:54:00Z"),
        breaks = emptyList(),
        note = "Valve is stiff",
    )
    FieldVisitTimeTrackerTheme {
        HistoryContent(
            state = HistoryUiState.Loaded(listOf(visit, visit.copy(id = 2, note = null))),
            onBack = {},
            onVisitClick = {},
            onShareClick = {},
        )
    }
}
