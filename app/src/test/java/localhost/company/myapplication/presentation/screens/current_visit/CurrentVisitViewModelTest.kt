package localhost.company.myapplication.presentation.screens.current_visit

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.MainDispatcherRule
import localhost.company.myapplication.R
import localhost.company.myapplication.at
import localhost.company.myapplication.bakery
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentVisitViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = at("09:00")
    private val activeVisit = MutableStateFlow<Visit?>(null)
    private val visitRepository = mockk<VisitRepository>(relaxUnitFun = true) {
        every { observeActiveVisit() } returns activeVisit
    }
    private val customerRepository = mockk<CustomerRepository> {
        coEvery { getCustomers() } returns listOf(bakery)
    }

    private fun viewModel(
        clock: Clock = Clock.fixed(now, ZoneOffset.UTC),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = CurrentVisitViewModel(visitRepository, customerRepository, clock, savedStateHandle)

    private fun CurrentVisitViewModel.form() = uiState.value as CurrentVisitUiState.NotStarted

    private fun CurrentVisitViewModel.inProgress() = uiState.value as CurrentVisitUiState.InProgress

    @Test
    fun `shows the form when no visit is active`() = runTest {
        assertEquals(CurrentVisitUiState.NotStarted(listOf(bakery)), viewModel().uiState.value)
    }

    @Test
    fun `can start only with a customer and a job name`() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.form().canStart)

        viewModel.onCustomerSelect(bakery)
        viewModel.onJobNameChange("  ")
        assertFalse(viewModel.form().canStart)

        viewModel.onJobNameChange("Boiler service")
        assertTrue(viewModel.form().canStart)
    }

    @Test
    fun `start saves the visit once even when tapped twice`() = runTest {
        val viewModel = viewModel()
        viewModel.onCustomerSelect(bakery)
        viewModel.onJobNameChange("Boiler service")

        viewModel.onStartClick()
        viewModel.onStartClick()

        coVerify(exactly = 1) { visitRepository.startVisit(bakery, "Boiler service") }
    }

    @Test
    fun `failed start keeps the form and shows a message`() = runTest {
        coEvery { visitRepository.startVisit(any(), any()) } throws IOException()
        val viewModel = viewModel()
        viewModel.onCustomerSelect(bakery)
        viewModel.onJobNameChange("Boiler service")

        viewModel.events.test {
            viewModel.onStartClick()

            assertEquals(CurrentVisitUiEvent.ShowMessage(R.string.start_visit_failed), awaitItem())
        }
        assertEquals("Boiler service", viewModel.form().jobName)
        assertTrue(viewModel.form().canStart)
    }

    @Test
    fun `form comes back after the process is killed`() = runTest {
        val savedStateHandle = SavedStateHandle()
        viewModel(savedStateHandle = savedStateHandle).apply {
            onCustomerSelect(bakery)
            onJobNameChange("Boiler service")
        }

        val form = viewModel(savedStateHandle = savedStateHandle).form()

        assertEquals(bakery, form.selectedCustomer)
        assertEquals("Boiler service", form.jobName)
    }

    @Test
    fun `form is empty after a visit has been started and finished`() = runTest {
        val viewModel = viewModel()
        viewModel.onCustomerSelect(bakery)
        viewModel.onJobNameChange("Boiler service")
        viewModel.onStartClick()

        activeVisit.value = visit()
        activeVisit.value = null

        assertEquals(CurrentVisitUiState.NotStarted(listOf(bakery)), viewModel.uiState.value)
    }

    @Test
    fun `picks up a visit that was started before the app was restarted`() = runTest {
        activeVisit.value = visit(startedAt = at("08:00"))

        val state = viewModel().inProgress()

        assertEquals(Duration.ofHours(1), state.visit.workedAt(state.now))
    }

    @Test
    fun `time worked moves on every second while on screen`() = runTest(mainDispatcherRule.dispatcher) {
        activeVisit.value = visit(startedAt = now)
        val viewModel = viewModel(clock = SchedulerClock(now, testScheduler))

        viewModel.uiState.test {
            repeat(4) { second ->
                val state = awaitItem() as CurrentVisitUiState.InProgress
                assertEquals(Duration.ofSeconds(second.toLong()), state.visit.workedAt(state.now))
            }
        }
    }

    @Test
    fun `catches up when the screen is shown again`() = runTest(mainDispatcherRule.dispatcher) {
        activeVisit.value = visit(startedAt = now)
        val viewModel = viewModel(clock = SchedulerClock(now, testScheduler))

        advanceTimeBy(Duration.ofHours(2).toMillis())
        assertEquals("Nothing ticks off screen", now, viewModel.inProgress().now)

        viewModel.uiState.test {
            val state = expectMostRecentItem() as CurrentVisitUiState.InProgress
            assertEquals(Duration.ofHours(2), state.visit.workedAt(state.now))
        }
    }

    @Test
    fun `pause and resume change the active visit`() = runTest {
        activeVisit.value = visit(id = 5)
        val viewModel = viewModel()

        viewModel.onPauseClick()
        activeVisit.value = visit(id = 5, breaks = listOf(VisitBreak(now, endedAt = null)))
        viewModel.onResumeClick()

        coVerify(exactly = 1) {
            visitRepository.pauseVisit(5)
            visitRepository.resumeVisit(5)
        }
    }

    @Test
    fun `failed pause shows a message`() = runTest {
        activeVisit.value = visit()
        coEvery { visitRepository.pauseVisit(any()) } throws IOException()
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.onPauseClick()

            assertEquals(CurrentVisitUiEvent.ShowMessage(R.string.visit_change_failed), awaitItem())
        }
    }

    @Test
    fun `finish asks first and changes nothing when dismissed`() = runTest {
        activeVisit.value = visit()
        val viewModel = viewModel()

        viewModel.onFinishClick()
        assertTrue(viewModel.inProgress().isConfirmingFinish)

        viewModel.onFinishDismiss()
        assertFalse(viewModel.inProgress().isConfirmingFinish)
        coVerify(exactly = 0) { visitRepository.finishVisit(any()) }
    }

    @Test
    fun `confirmed finish ends the visit and reports it`() = runTest {
        activeVisit.value = visit(id = 5)
        val viewModel = viewModel()
        viewModel.onFinishClick()

        viewModel.events.test {
            viewModel.onFinishConfirm()

            assertEquals(CurrentVisitUiEvent.VisitFinished(5), awaitItem())
        }
        coVerify(exactly = 1) { visitRepository.finishVisit(5) }
    }

    @Test
    fun `finish question stays open while the timer moves on`() =
        runTest(mainDispatcherRule.dispatcher) {
            activeVisit.value = visit(startedAt = now)
            val viewModel = viewModel(clock = SchedulerClock(now, testScheduler))

            viewModel.uiState.test {
                viewModel.onFinishClick()
                advanceTimeBy(2_500)

                val state = expectMostRecentItem() as CurrentVisitUiState.InProgress
                assertEquals(now.plusSeconds(2), state.now)
                assertTrue(state.isConfirmingFinish)
            }
        }

    @Test
    fun `failed finish keeps the visit and only shows a message`() = runTest {
        activeVisit.value = visit()
        coEvery { visitRepository.finishVisit(any()) } throws IOException()
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.onFinishConfirm()

            assertEquals(CurrentVisitUiEvent.ShowMessage(R.string.visit_change_failed), awaitItem())
            expectNoEvents()
        }
        assertEquals(visit(), viewModel.inProgress().visit)
    }

    @Test
    fun `job name over the limit is turned down until it fits`() = runTest {
        val viewModel = viewModel()
        viewModel.onJobNameChange("Boiler service")

        viewModel.onJobNameChange("a".repeat(MAX_JOB_NAME_LENGTH + 1))
        viewModel.onJobNameChange("Boiler service")
        assertEquals("Boiler service", viewModel.form().jobName)
        assertTrue(viewModel.form().isJobNameLimitHit)

        viewModel.onJobNameChange("a".repeat(MAX_JOB_NAME_LENGTH))
        assertEquals(MAX_JOB_NAME_LENGTH, viewModel.form().jobName.length)
        assertFalse(viewModel.form().isJobNameLimitHit)
    }

    @Test
    fun `shows a failure when visits can't be loaded`() = runTest {
        every { visitRepository.observeActiveVisit() } returns flow { throw IOException() }

        assertEquals(CurrentVisitUiState.LoadFailed, viewModel().uiState.value)
    }

    /** Moves together with the virtual time of the test. */
    private class SchedulerClock(
        private val start: Instant,
        private val scheduler: TestCoroutineScheduler,
    ) : Clock() {
        override fun instant(): Instant = start.plusMillis(scheduler.currentTime)
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }
}
