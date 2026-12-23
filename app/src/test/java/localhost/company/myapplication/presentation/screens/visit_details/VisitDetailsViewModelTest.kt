package localhost.company.myapplication.presentation.screens.visit_details

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.MainDispatcherRule
import localhost.company.myapplication.R
import localhost.company.myapplication.at
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.presentation.VisitDetailsRoute
import localhost.company.myapplication.visit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class VisitDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val finishedVisit = visit(id = 5, finishedAt = at("10:00"), note = "Valve is stiff")
    private val storedVisit = MutableStateFlow<Visit?>(finishedVisit)
    private val visitRepository = mockk<VisitRepository>(relaxUnitFun = true) {
        every { observeVisit(5) } returns storedVisit
    }
    private val savedStateHandle = SavedStateHandle()

    @Before
    fun setUp() {
        // Reading a route needs android.os.Bundle, which does nothing in JVM tests.
        mockkStatic(SAVED_STATE_HANDLE_EXTENSIONS)
        every { savedStateHandle.toRoute<VisitDetailsRoute>() } returns VisitDetailsRoute(5)
    }

    @After
    fun tearDown() = unmockkStatic(SAVED_STATE_HANDLE_EXTENSIONS)

    private fun viewModel() = VisitDetailsViewModel(visitRepository, savedStateHandle)

    private fun VisitDetailsViewModel.loaded() = uiState.value as VisitDetailsUiState.Loaded

    @Test
    fun `shows the visit with its saved note`() = runTest {
        val state = viewModel().loaded()

        assertEquals(finishedVisit, state.visit)
        assertEquals("Valve is stiff", state.noteDraft)
        assertFalse(state.hasUnsavedNote)
    }

    @Test
    fun `saves the edited note`() = runTest {
        val viewModel = viewModel()
        coEvery { visitRepository.updateNote(5, any()) } coAnswers {
            storedVisit.value = finishedVisit.copy(note = secondArg())
        }

        viewModel.onNoteChange("Replaced the valve")
        assertTrue(viewModel.loaded().hasUnsavedNote)

        viewModel.events.test {
            viewModel.onSaveNoteClick()
            assertEquals(VisitDetailsUiEvent.ShowMessage(R.string.note_saved), awaitItem())
        }
        coVerify(exactly = 1) { visitRepository.updateNote(5, "Replaced the valve") }
        assertFalse(viewModel.loaded().hasUnsavedNote)
        assertFalse(viewModel.loaded().isSavingNote)
    }

    @Test
    fun `failed save keeps what was written`() = runTest {
        coEvery { visitRepository.updateNote(any(), any()) } throws IOException()
        val viewModel = viewModel()
        viewModel.onNoteChange("Replaced the valve")

        viewModel.events.test {
            viewModel.onSaveNoteClick()
            assertEquals(VisitDetailsUiEvent.ShowMessage(R.string.note_save_failed), awaitItem())
        }
        assertEquals("Replaced the valve", viewModel.loaded().noteDraft)
        assertTrue(viewModel.loaded().hasUnsavedNote)
    }

    @Test
    fun `unsaved note comes back after the process is killed`() = runTest {
        viewModel().onNoteChange("Replaced the valve")

        assertEquals("Replaced the valve", viewModel().loaded().noteDraft)
    }

    @Test
    fun `edit over the limit is turned down without losing any of the note`() = runTest {
        val viewModel = viewModel()
        val fullNote = "a".repeat(MAX_NOTE_LENGTH - 1) + "z"
        viewModel.onNoteChange(fullNote)
        assertFalse(viewModel.loaded().isNoteLimitHit)

        viewModel.onNoteChange("b$fullNote")
        viewModel.onNoteChange(fullNote)
        assertEquals(fullNote, viewModel.loaded().noteDraft)
        assertTrue(viewModel.loaded().isNoteLimitHit)

        viewModel.onNoteChange("Short")
        assertEquals("Short", viewModel.loaded().noteDraft)
        assertFalse(viewModel.loaded().isNoteLimitHit)
    }

    @Test
    fun `says when the visit doesn't exist`() = runTest {
        storedVisit.value = null

        assertEquals(VisitDetailsUiState.NotFound, viewModel().uiState.value)
    }

    @Test
    fun `shows a failure when the visit can't be loaded`() = runTest {
        every { visitRepository.observeVisit(5) } returns flow { throw IOException() }

        assertEquals(VisitDetailsUiState.LoadFailed, viewModel().uiState.value)
    }

    private companion object {
        const val SAVED_STATE_HANDLE_EXTENSIONS = "androidx.navigation.SavedStateHandleKt"
    }
}
