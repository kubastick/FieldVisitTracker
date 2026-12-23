package localhost.company.myapplication.presentation.screens.visit_details

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.VisitDetailsRoute

const val MAX_NOTE_LENGTH = 2_000

sealed interface VisitDetailsUiState {
    data object Loading : VisitDetailsUiState

    data object LoadFailed : VisitDetailsUiState

    data object NotFound : VisitDetailsUiState

    data class Loaded(
        val visit: Visit,
        val noteDraft: String,
        /** The last edit was turned down because the note would have become too long. */
        val isNoteLimitHit: Boolean = false,
        val isSavingNote: Boolean = false,
    ) : VisitDetailsUiState {
        val hasUnsavedNote: Boolean
            get() = noteDraft.trim() != visit.note.orEmpty()
    }
}

sealed interface VisitDetailsUiEvent {
    data class ShowMessage(@param:StringRes val message: Int) : VisitDetailsUiEvent
}

@HiltViewModel
class VisitDetailsViewModel @Inject constructor(
    private val visitRepository: VisitRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val visitId = savedStateHandle.toRoute<VisitDetailsRoute>().visitId

    private val _uiState = MutableStateFlow<VisitDetailsUiState>(VisitDetailsUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val channel = Channel<VisitDetailsUiEvent>(Channel.BUFFERED)
    val events = channel.receiveAsFlow()

    init {
        viewModelScope.launch {
            visitRepository.observeVisit(visitId)
                .catch { e ->
                    Log.e(TAG, "Could not load the visit", e)
                    _uiState.update { VisitDetailsUiState.LoadFailed }
                }
                .collect(::showVisit)
        }
    }

    fun onNoteChange(note: String) {
        // The text field repeats the current text after an edit is turned down.
        if (note == (_uiState.value as? VisitDetailsUiState.Loaded)?.noteDraft) return
        // Turned down as a whole, because cutting the end off could remove text written earlier.
        if (note.length > MAX_NOTE_LENGTH) {
            updateLoaded { it.copy(isNoteLimitHit = true) }
            return
        }
        savedStateHandle[KEY_NOTE_DRAFT] = note
        updateLoaded { it.copy(noteDraft = note, isNoteLimitHit = false) }
    }

    fun onSaveNoteClick() {
        val state = _uiState.value as? VisitDetailsUiState.Loaded ?: return
        if (!state.hasUnsavedNote || state.isSavingNote) return

        updateLoaded { it.copy(isSavingNote = true) }
        viewModelScope.launch {
            val message = try {
                visitRepository.updateNote(visitId, state.noteDraft)
                R.string.note_saved
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not save the note", e)
                R.string.note_save_failed
            }
            updateLoaded { it.copy(isSavingNote = false) }
            channel.send(VisitDetailsUiEvent.ShowMessage(message))
        }
    }

    private fun showVisit(visit: Visit?) = _uiState.update { state ->
        when {
            visit == null -> VisitDetailsUiState.NotFound
            state is VisitDetailsUiState.Loaded -> state.copy(visit = visit)
            else -> VisitDetailsUiState.Loaded(
                visit = visit,
                noteDraft = savedStateHandle.get<String>(KEY_NOTE_DRAFT) ?: visit.note.orEmpty(),
            )
        }
    }

    private fun updateLoaded(
        transform: (VisitDetailsUiState.Loaded) -> VisitDetailsUiState.Loaded,
    ) = _uiState.update { state ->
        if (state is VisitDetailsUiState.Loaded) transform(state) else state
    }

    private companion object {
        const val TAG = "VisitDetailsViewModel"
        const val KEY_NOTE_DRAFT = "note_draft"
    }
}
