package localhost.company.myapplication.presentation.screens.current_visit

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit

const val MAX_JOB_NAME_LENGTH = 100

sealed interface CurrentVisitUiState {
    data object Loading : CurrentVisitUiState

    data object LoadFailed : CurrentVisitUiState

    data class NotStarted(
        val customers: List<Customer>,
        val selectedCustomer: Customer? = null,
        val jobName: String = "",
        /** The last edit was turned down because the job name would have become too long. */
        val isJobNameLimitHit: Boolean = false,
        val isStarting: Boolean = false,
    ) : CurrentVisitUiState {
        val canStart: Boolean
            get() = selectedCustomer != null && jobName.isNotBlank() && !isStarting
    }

    data class InProgress(
        val visit: Visit,
        /** The moment the times on screen are calculated for. */
        val now: Instant,
        val isConfirmingFinish: Boolean = false,
    ) : CurrentVisitUiState
}

sealed interface CurrentVisitUiEvent {
    data class VisitFinished(val visitId: Long) : CurrentVisitUiEvent

    data class ShowMessage(@param:StringRes val message: Int) : CurrentVisitUiEvent
}

@HiltViewModel
class CurrentVisitViewModel @Inject constructor(
    private val visitRepository: VisitRepository,
    private val customerRepository: CustomerRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val _uiState = MutableStateFlow<CurrentVisitUiState>(CurrentVisitUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private val channel = Channel<CurrentVisitUiEvent>(Channel.BUFFERED)
    val events = channel.receiveAsFlow()

    init {
        viewModelScope.launch {
            try {
                observeActiveVisit()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not load the current visit", e)
                _uiState.update { CurrentVisitUiState.LoadFailed }
            }
        }
    }

    fun onCustomerSelect(customer: Customer) {
        savedStateHandle[KEY_CUSTOMER_ID] = customer.id
        updateForm { it.copy(selectedCustomer = customer) }
    }

    fun onJobNameChange(jobName: String) {
        // The text field repeats the current text after an edit is turned down.
        if (jobName == (_uiState.value as? CurrentVisitUiState.NotStarted)?.jobName) return
        if (jobName.length > MAX_JOB_NAME_LENGTH) {
            updateForm { it.copy(isJobNameLimitHit = true) }
            return
        }
        savedStateHandle[KEY_JOB_NAME] = jobName
        updateForm { it.copy(jobName = jobName, isJobNameLimitHit = false) }
    }

    fun onStartClick() {
        val form = _uiState.value as? CurrentVisitUiState.NotStarted ?: return
        val customer = form.selectedCustomer ?: return
        if (!form.canStart) return

        updateForm { it.copy(isStarting = true) }
        viewModelScope.launch {
            val isStarted = change(R.string.start_visit_failed) {
                visitRepository.startVisit(customer, form.jobName)
            }
            if (isStarted) {
                savedStateHandle.remove<Long>(KEY_CUSTOMER_ID)
                savedStateHandle.remove<String>(KEY_JOB_NAME)
            } else {
                updateForm { it.copy(isStarting = false) }
            }
        }
    }

    fun onPauseClick() {
        val visitId = activeVisitId() ?: return
        viewModelScope.launch {
            change(R.string.visit_change_failed) { visitRepository.pauseVisit(visitId) }
        }
    }

    fun onResumeClick() {
        val visitId = activeVisitId() ?: return
        viewModelScope.launch {
            change(R.string.visit_change_failed) { visitRepository.resumeVisit(visitId) }
        }
    }

    fun onFinishClick() = setConfirmingFinish(true)

    fun onFinishDismiss() = setConfirmingFinish(false)

    fun onFinishConfirm() {
        val visitId = activeVisitId() ?: return
        setConfirmingFinish(false)
        viewModelScope.launch {
            val isFinished = change(R.string.visit_change_failed) {
                visitRepository.finishVisit(visitId)
            }
            if (isFinished) channel.send(CurrentVisitUiEvent.VisitFinished(visitId))
        }
    }

    private suspend fun observeActiveVisit() {
        val customers = customerRepository.getCustomers()
        val isOnScreen = _uiState.subscriptionCount.map { it > 0 }.distinctUntilChanged()

        combine(visitRepository.observeActiveVisit(), isOnScreen, ::Pair)
            .collectLatest { (visit, isOnScreen) ->
                if (visit == null) {
                    showForm(customers)
                } else {
                    showVisit(visit)
                    while (isOnScreen) {
                        delay(millisUntilNextSecond(visit))
                        showVisit(visit)
                    }
                }
            }
    }

    private fun showForm(customers: List<Customer>) = _uiState.update { state ->
        state as? CurrentVisitUiState.NotStarted ?: CurrentVisitUiState.NotStarted(
            customers = customers,
            selectedCustomer = savedStateHandle.get<Long>(KEY_CUSTOMER_ID)
                ?.let { id -> customers.find { it.id == id } },
            jobName = savedStateHandle.get<String>(KEY_JOB_NAME).orEmpty(),
        )
    }

    private fun showVisit(visit: Visit) = _uiState.update { state ->
        CurrentVisitUiState.InProgress(
            visit = visit,
            now = clock.instant(),
            isConfirmingFinish = (state as? CurrentVisitUiState.InProgress)?.isConfirmingFinish == true,
        )
    }

    /** Keeps the timer from skipping a second when an update arrives a little late. */
    private fun millisUntilNextSecond(visit: Visit): Long =
        if (visit.isPaused) 1_000 else 1_000 - visit.workedAt(clock.instant()).toMillis() % 1_000

    private fun activeVisitId(): Long? =
        (_uiState.value as? CurrentVisitUiState.InProgress)?.visit?.id

    private fun setConfirmingFinish(isConfirming: Boolean) = _uiState.update { state ->
        if (state is CurrentVisitUiState.InProgress) {
            state.copy(isConfirmingFinish = isConfirming)
        } else {
            state
        }
    }

    private fun updateForm(
        transform: (CurrentVisitUiState.NotStarted) -> CurrentVisitUiState.NotStarted,
    ) = _uiState.update { state ->
        if (state is CurrentVisitUiState.NotStarted) transform(state) else state
    }

    /** Returns whether [block] succeeded, and shows [failureMessage] if it did not. */
    private suspend fun change(
        @StringRes failureMessage: Int,
        block: suspend () -> Unit,
    ): Boolean = try {
        block()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Could not save a change to the current visit", e)
        channel.send(CurrentVisitUiEvent.ShowMessage(failureMessage))
        false
    }

    private companion object {
        const val TAG = "CurrentVisitViewModel"
        const val KEY_CUSTOMER_ID = "customer_id"
        const val KEY_JOB_NAME = "job_name"
    }
}
