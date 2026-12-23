package localhost.company.myapplication.presentation.screens.visit_details

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import localhost.company.myapplication.R
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.startedVisit
import localhost.company.myapplication.string
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme
import org.junit.Assert.assertEquals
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

    private fun show(state: VisitDetailsUiState) = composeRule.setContent {
        FieldVisitTimeTrackerTheme {
            VisitDetailsContent(
                state = state,
                onBack = { actions += "back" },
                onNoteChange = { actions += "note $it" },
                onSaveNoteClick = { actions += "save" },
            )
        }
    }

    @Test
    fun showsTimeWorkedWithoutBreaks() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))

        composeRule.onNodeWithText(string(R.string.duration_minutes, 45)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.break_label), substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun noteCanBeWrittenButNotSavedUntilItChanges() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = ""))

        composeRule.onNodeWithText(string(R.string.save_note)).performScrollTo().assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.note_label)).performTextInput("Valve")

        assertEquals(listOf("note Valve"), actions)
    }

    @Test
    fun changedNoteCanBeSaved() {
        show(VisitDetailsUiState.Loaded(visit, noteDraft = "Valve"))

        composeRule.onNodeWithText(string(R.string.save_note)).performScrollTo().performClick()

        assertEquals(listOf("save"), actions)
    }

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
