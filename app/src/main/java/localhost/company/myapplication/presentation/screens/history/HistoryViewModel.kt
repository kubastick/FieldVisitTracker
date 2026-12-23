package localhost.company.myapplication.presentation.screens.history

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    data object LoadFailed : HistoryUiState

    data class Loaded(val visits: List<Visit>) : HistoryUiState
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    visitRepository: VisitRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            visitRepository.observeFinishedVisits()
                .catch { e ->
                    Log.e(TAG, "Could not load finished visits", e)
                    _uiState.update { HistoryUiState.LoadFailed }
                }
                .collect { visits -> _uiState.update { HistoryUiState.Loaded(visits) } }
        }
    }

    private companion object {
        const val TAG = "HistoryViewModel"
    }
}
