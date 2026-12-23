package localhost.company.myapplication.presentation.screens.visit_details

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.presentation.components.ErrorMessage
import localhost.company.myapplication.presentation.components.LargeButton
import localhost.company.myapplication.presentation.components.ScreenTopBar
import localhost.company.myapplication.presentation.components.VisitTape
import localhost.company.myapplication.presentation.components.bottomBarInsets
import localhost.company.myapplication.presentation.screens.visit_details.components.NoteEditor
import localhost.company.myapplication.presentation.screens.visit_details.components.VisitTimeline
import localhost.company.myapplication.presentation.utils.durationText
import localhost.company.myapplication.presentation.utils.rememberVisitTimeFormat
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme

/** In a shorter window, such as in landscape, the bar and the keyboard would cover the note. */
private val MinHeightForSaveBar = 600.dp

@Composable
fun VisitDetailsScreen(
    onBack: () -> Unit,
    viewModel: VisitDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is VisitDetailsUiEvent.ShowMessage ->
                    snackbarHostState.showSnackbar(resources.getString(event.message))
            }
        }
    }

    VisitDetailsContent(
        state = state,
        onBack = onBack,
        onNoteChange = viewModel::onNoteChange,
        onSaveNoteClick = viewModel::onSaveNoteClick,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
fun VisitDetailsContent(
    state: VisitDetailsUiState,
    onBack: () -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveNoteClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var isConfirmingLeave by rememberSaveable { mutableStateOf(false) }
    var isNoteFocused by remember { mutableStateOf(false) }
    val hasUnsavedNote = state is VisitDetailsUiState.Loaded && state.hasUnsavedNote
    val isEditingNote = state is VisitDetailsUiState.Loaded && (isNoteFocused || hasUnsavedNote)
    val canSaveNote = hasUnsavedNote && !state.isSavingNote
    val isWindowShort = LocalWindowInfo.current.containerDpSize.height < MinHeightForSaveBar
    val focusManager = LocalFocusManager.current
    val onSaveClick = {
        focusManager.clearFocus()
        onSaveNoteClick()
    }

    ClearFocusWhenKeyboardCloses()
    BackHandler(enabled = hasUnsavedNote) { isConfirmingLeave = true }

    Scaffold(
        modifier = Modifier.pointerInput(focusManager) {
            detectTapGestures { focusManager.clearFocus() }
        },
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.visit_title),
                onBack = { if (hasUnsavedNote) isConfirmingLeave = true else onBack() },
                actions = {
                    if (isEditingNote && isWindowShort) {
                        TextButton(onClick = onSaveClick, enabled = canSaveNote) {
                            Text(stringResource(R.string.save_note))
                        }
                    }
                },
            )
        },
        bottomBar = {
            SaveNoteBar(
                isVisible = isEditingNote && !isWindowShort,
                canSave = canSaveNote,
                onSaveClick = onSaveClick,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Includes the keyboard, which the content has to stay clear of when there is no bar.
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (state) {
            VisitDetailsUiState.Loading -> Unit
            VisitDetailsUiState.LoadFailed ->
                ErrorMessage(stringResource(R.string.load_failed), modifier)

            VisitDetailsUiState.NotFound ->
                ErrorMessage(stringResource(R.string.visit_not_found), modifier)

            is VisitDetailsUiState.Loaded -> LoadedVisit(
                state = state,
                onNoteChange = onNoteChange,
                onNoteFocusChange = { isNoteFocused = it },
                modifier = modifier,
            )
        }
    }

    if (isConfirmingLeave) {
        LeaveDialog(
            onConfirm = {
                isConfirmingLeave = false
                onBack()
            },
            onDismiss = { isConfirmingLeave = false },
        )
    }
}

/** Android leaves the cursor in the text field after the keyboard is closed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClearFocusWhenKeyboardCloses() {
    val focusManager = LocalFocusManager.current
    val windowInfo = LocalWindowInfo.current
    val isKeyboardVisible = WindowInsets.isImeVisible

    LaunchedEffect(isKeyboardVisible) {
        // A dialog or another app also hides the keyboard, but the user will return to the note.
        if (!isKeyboardVisible && windowInfo.isWindowFocused) focusManager.clearFocus()
    }
}

@Composable
private fun SaveNoteBar(isVisible: Boolean, canSave: Boolean, onSaveClick: () -> Unit) {
    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        LargeButton(
            text = stringResource(R.string.save_note),
            onClick = onSaveClick,
            enabled = canSave,
            modifier = Modifier
                .fillMaxWidth()
                .bottomBarInsets()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

@Composable
private fun LoadedVisit(
    state: VisitDetailsUiState.Loaded,
    onNoteChange: (String) -> Unit,
    onNoteFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visit = state.visit
    // Only finished visits have details to show.
    val finishedAt = visit.finishedAt ?: return
    val sidePadding = Modifier.padding(horizontal = 24.dp)

    Column(modifier.verticalScroll(rememberScrollState())) {
        Column(sidePadding) {
            Text(visit.jobName, style = MaterialTheme.typography.headlineLarge)
            Text(visit.customer.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = rememberVisitTimeFormat().day(visit.startedAt),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.worked_label),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = durationText(visit.workedAt(finishedAt)),
                style = MaterialTheme.typography.displaySmall,
            )
        }
        Spacer(Modifier.height(16.dp))
        VisitTape(visit, now = finishedAt)
        Spacer(Modifier.height(16.dp))
        VisitTimeline(visit, finishedAt, sidePadding)
        Spacer(Modifier.height(32.dp))
        NoteEditor(
            note = state.noteDraft,
            isLimitHit = state.isNoteLimitHit,
            onNoteChange = onNoteChange,
            modifier = sidePadding.onFocusChanged { onNoteFocusChange(it.hasFocus) },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LeaveDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.discard_note_title)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.discard_note)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep_editing)) }
        },
    )
}

@Preview
@Composable
private fun VisitDetailsPreview() {
    FieldVisitTimeTrackerTheme {
        VisitDetailsContent(
            state = VisitDetailsUiState.Loaded(
                visit = Visit(
                    id = 1,
                    customer = Customer(id = 1, name = "Larkfield Bakery"),
                    jobName = "Boiler service",
                    startedAt = Instant.parse("2026-01-05T08:30:00Z"),
                    finishedAt = Instant.parse("2026-01-05T10:06:00Z"),
                    breaks = listOf(
                        VisitBreak(
                            startedAt = Instant.parse("2026-01-05T09:10:00Z"),
                            endedAt = Instant.parse("2026-01-05T09:22:00Z"),
                        ),
                    ),
                    note = null,
                ),
                noteDraft = "Valve is stiff",
            ),
            onBack = {},
            onNoteChange = {},
            onSaveNoteClick = {},
        )
    }
}
