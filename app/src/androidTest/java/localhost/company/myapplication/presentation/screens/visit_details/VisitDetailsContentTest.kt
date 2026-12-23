package localhost.company.myapplication.presentation.screens.visit_details

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.espresso.Espresso
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.startedVisit
import localhost.company.myapplication.string
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.AssumptionViolatedException
import org.junit.Rule
import org.junit.Test

class VisitDetailsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val actions = mutableListOf<String>()

    private val visit = startedVisit.copy(
        finishedAt = startedVisit.startedAt.plusSeconds(60 * 60),
        breaks = listOf(
            VisitBreak(
                startedAt = startedVisit.startedAt.plusSeconds(20 * 60),
                endedAt = startedVisit.startedAt.plusSeconds(35 * 60),
            ),
        ),
    )

    private lateinit var view: View

    private val noteField get() = composeRule.onNodeWithText(string(R.string.note_label))

    private fun show(state: VisitDetailsUiState) = composeRule.setContent { Content(state) }

    @Composable
    private fun Content(state: VisitDetailsUiState) = FieldVisitTimeTrackerTheme {
        VisitDetailsContent(
            state = state,
            onBack = { actions += "back" },
            onNoteChange = { actions += "note $it" },
            onSaveNoteClick = { actions += "save" },
        )
    }

    @Test
    fun showsTimeWorkedWithoutBreaks() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))

        composeRule.onNodeWithText(string(R.string.duration_minutes, 45)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.break_label), substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun saveButtonIsHiddenUntilTheNoteIsEdited() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))

        composeRule.onNodeWithText(string(R.string.save_note)).assertDoesNotExist()
        noteField.performScrollTo().performClick()

        composeRule.onNodeWithText(string(R.string.save_note)).assertIsNotEnabled()
        noteField.performTextInput("Valve")
        assertEquals(listOf("note Valve"), actions)
    }

    @Test
    fun changedNoteCanBeSavedWithoutScrolling() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))

        composeRule.onNodeWithText(string(R.string.save_note)).assertIsDisplayed().performClick()

        assertEquals(listOf("save"), actions)
    }

    @Test
    fun shortWindowStillHasASaveButton() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalWindowInfo provides ShortWindow(LocalWindowInfo.current),
            ) {
                Content(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))
            }
        }
        val saveButton = composeRule.onNodeWithText(string(R.string.save_note))
        val title = composeRule.onNodeWithText(string(R.string.visit_title))

        assertTrue(
            "The save button is not in the top bar",
            saveButton.getBoundsInRoot().top < title.getBoundsInRoot().bottom,
        )
        saveButton.performClick()

        assertEquals(listOf("save"), actions)
    }

    @Test
    fun savingEndsEditing() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))
        noteField.performScrollTo().performClick().assertIsFocused()

        composeRule.onNodeWithText(string(R.string.save_note)).performClick()

        noteField.assertIsNotFocused()
        assertEquals(listOf("save"), actions)
    }

    @Test
    fun tappingOutsideTheNoteEndsEditing() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))
        noteField.performScrollTo().performClick().assertIsFocused()

        composeRule.onNodeWithText(string(R.string.visit_title)).performClick()

        noteField.assertIsNotFocused()
        composeRule.onNodeWithText(string(R.string.save_note)).assertDoesNotExist()
    }

    @Test
    fun closingTheKeyboardEndsEditing() {
        composeRule.setContent {
            view = LocalView.current
            Content(VisitDetailsUiState.Loaded(visit, noteDraft = ""))
        }
        openKeyboard()

        closeKeyboard()

        noteField.assertIsNotFocused()
        composeRule.onNodeWithText(string(R.string.save_note)).assertDoesNotExist()
    }

    @Test
    fun editingGoesOnWhenAnotherWindowHidesTheKeyboard() {
        composeRule.setContent {
            view = LocalView.current
            CompositionLocalProvider(
                LocalWindowInfo provides CoveredWindow(LocalWindowInfo.current),
            ) {
                Content(VisitDetailsUiState.Loaded(visit, noteDraft = ""))
            }
        }
        openKeyboard()

        closeKeyboard()

        noteField.assertIsFocused()
    }

    private fun openKeyboard() {
        noteField.performScrollTo().performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 10_000) { isKeyboardVisible() }
        } catch (e: ComposeTimeoutException) {
            throw AssumptionViolatedException("This device has no on-screen keyboard", e)
        }
        noteField.assertIsFocused()
    }

    private fun closeKeyboard() {
        Espresso.closeSoftKeyboard()
        composeRule.waitUntil(timeoutMillis = 10_000) { !isKeyboardVisible() }
        composeRule.waitForIdle()
    }

    private fun isKeyboardVisible() = ViewCompat.getRootWindowInsets(view)
        ?.isVisible(WindowInsetsCompat.Type.ime()) == true

    @Test
    fun leavingWithAnUnsavedNoteIsConfirmed() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))

        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()
        assertEquals(emptyList<String>(), actions)

        composeRule.onNodeWithText(string(R.string.discard_note)).performClick()
        assertEquals(listOf("back"), actions)
    }

    @Test
    fun systemBackWithAnUnsavedNoteCanBeCancelled() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))

        composeRule.waitForIdle()
        Espresso.pressBack()
        composeRule.onNodeWithText(string(R.string.discard_note_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.keep_editing)).performClick()

        composeRule.onNodeWithText(string(R.string.discard_note_title)).assertDoesNotExist()
        assertEquals(emptyList<String>(), actions)
    }

    @Test
    fun leavingWithoutChangesIsImmediate() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))

        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        assertEquals(listOf("back"), actions)
    }

    @Test
    fun noteLimitIsExplainedNextToALongNote() {
        val fullNote = "Valve ".repeat(MAX_NOTE_LENGTH / 6)
        show(VisitDetailsUiState.Loaded(visit, noteDraft = fullNote, isNoteLimitHit = true))

        composeRule.onNodeWithText(string(R.string.note_label)).performScrollTo()

        composeRule.onNodeWithText(
            string(R.string.note_limit_reached, MAX_NOTE_LENGTH),
            useUnmergedTree = true,
        ).assertIsDisplayed()
    }

    @Test
    fun missingVisitIsExplained() {
        show(VisitDetailsUiState.NotFound)

        composeRule.onNodeWithText(string(R.string.visit_not_found)).assertIsDisplayed()
    }
}

private class ShortWindow(window: WindowInfo) : WindowInfo by window {
    override val containerDpSize = DpSize(width = 800.dp, height = 360.dp)
}

private class CoveredWindow(window: WindowInfo) : WindowInfo by window {
    override val isWindowFocused = false
}
