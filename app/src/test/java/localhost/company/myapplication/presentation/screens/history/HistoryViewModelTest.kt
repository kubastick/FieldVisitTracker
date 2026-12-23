package localhost.company.myapplication.presentation.screens.history

import app.cash.turbine.test
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.MainDispatcherRule
import localhost.company.myapplication.apartments
import localhost.company.myapplication.at
import localhost.company.myapplication.bakery
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.CustomerSummary
import localhost.company.myapplication.domain.visit.models.SummarizedVisit
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val visitRepository = mockk<VisitRepository>()

    @Test
    fun `repeat jobs are listed as separate visits`() = runTest {
        val visits = listOf(
            visit(id = 2, startedAt = at("11:00"), finishedAt = at("12:00")),
            visit(id = 1, startedAt = at("08:00"), finishedAt = at("09:00")),
        )
        every { visitRepository.observeFinishedVisits() } returns flowOf(visits)

        assertEquals(HistoryUiState.Loaded(visits), HistoryViewModel(visitRepository).uiState.value)
    }

    @Test
    fun `shows a failure when visits can't be loaded`() = runTest {
        every { visitRepository.observeFinishedVisits() } returns flow { throw IOException() }

        assertEquals(HistoryUiState.LoadFailed, HistoryViewModel(visitRepository).uiState.value)
    }

    @Test
    fun `each customer with finished visits is offered once, by name`() {
        val visits = listOf(
            visit(id = 3, customer = apartments, finishedAt = at("12:00")),
            visit(id = 2, customer = bakery, finishedAt = at("11:00")),
            visit(id = 1, customer = apartments, finishedAt = at("10:00")),
        )

        assertEquals(listOf(bakery, apartments), HistoryUiState.Loaded(visits).customers)
    }

    @Test
    fun `sharing sends the summary of the chosen customer only`() = runTest {
        val visits = listOf(
            visit(id = 2, customer = apartments, finishedAt = at("12:00")),
            visit(id = 1, customer = bakery, finishedAt = at("09:00")),
        )
        every { visitRepository.observeFinishedVisits() } returns flowOf(visits)
        val viewModel = HistoryViewModel(visitRepository)

        viewModel.events.test {
            viewModel.onShareClick(bakery)

            val summary = CustomerSummary(
                customer = bakery,
                visits = listOf(
                    SummarizedVisit("Boiler service", at("08:00"), Duration.ofHours(1)),
                ),
            )
            assertEquals(HistoryUiEvent.ShareSummary(summary), awaitItem())
        }
    }

    @Test
    fun `nothing is shared when visits aren't loaded`() = runTest {
        every { visitRepository.observeFinishedVisits() } returns flow { throw IOException() }
        val viewModel = HistoryViewModel(visitRepository)

        viewModel.events.test {
            viewModel.onShareClick(bakery)

            expectNoEvents()
        }
    }
}
