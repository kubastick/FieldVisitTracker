package localhost.company.myapplication.presentation.screens.history

import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.MainDispatcherRule
import localhost.company.myapplication.at
import localhost.company.myapplication.domain.visit.VisitRepository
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
}
