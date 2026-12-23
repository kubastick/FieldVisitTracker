package localhost.company.myapplication.presentation.screens.history

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.CustomerSummary
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.summarizeFor

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    data object LoadFailed : HistoryUiState

    data class Loaded(val visits: List<Visit>) : HistoryUiState {
        /** Customers with at least one finished visit. */
        val customers: List<Customer>
            get() = visits.map { it.customer }.distinct().sortedBy { it.name }
    }
}

sealed interface HistoryUiEvent {
    data class ShareSummary(val summary: CustomerSummary) : HistoryUiEvent
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    visitRepository: VisitRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val channel = Channel<HistoryUiEvent>(Channel.BUFFERED)
    val events = channel.receiveAsFlow()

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

    fun onShareClick(customer: Customer) {
        val state = _uiState.value as? HistoryUiState.Loaded ?: return
        viewModelScope.launch {
            channel.send(HistoryUiEvent.ShareSummary(state.visits.summarizeFor(customer)))
        }
    }

    private companion object {
        const val TAG = "HistoryViewModel"
    }
}
