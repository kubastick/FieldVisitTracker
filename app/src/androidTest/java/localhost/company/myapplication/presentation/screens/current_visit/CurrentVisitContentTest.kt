package localhost.company.myapplication.presentation.screens.current_visit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import localhost.company.myapplication.R
import localhost.company.myapplication.apartments
import localhost.company.myapplication.bakery
import localhost.company.myapplication.domain.visit.models.VisitBreak
import localhost.company.myapplication.startedVisit
import localhost.company.myapplication.string
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CurrentVisitContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf<CurrentVisitUiState>(CurrentVisitUiState.Loading)
    private val actions = mutableListOf<String>()
    private var loadedCount = 0

    private fun show(initialState: CurrentVisitUiState) {
        state = initialState
        composeRule.setContent {
            FieldVisitTimeTrackerTheme {
                CurrentVisitContent(
                    state = state,
                    onHistoryClick = { actions += "history" },
                    onCustomerSelect = { actions += "customer ${it.id}" },
                    onJobNameChange = { actions += "job $it" },
                    onStartClick = { actions += "start" },
                    onPauseClick = { actions += "pause" },
                    onResumeClick = { actions += "resume" },
                    onFinishClick = { actions += "finish" },
                    onFinishConfirm = { actions += "confirm" },
                    onFinishDismiss = { actions += "dismiss" },
                    onLoaded = { loadedCount++ },
                )
            }
        }
    }

    @Test
    fun reportsOnceWhenLoadingIsOver() {
        show(CurrentVisitUiState.Loading)
        composeRule.runOnIdle { assertEquals(0, loadedCount) }

        state = CurrentVisitUiState.InProgress(startedVisit, now = startedVisit.startedAt)
        composeRule.waitForIdle()
        state = CurrentVisitUiState.NotStarted(listOf(bakery))

        composeRule.runOnIdle { assertEquals(1, loadedCount) }
    }

    @Test
    fun reportsWhenLoadingFails() {
        show(CurrentVisitUiState.LoadFailed)

        composeRule.runOnIdle { assertEquals(1, loadedCount) }
    }

    @Test
    fun formReportsWhatWasEntered() {
        show(CurrentVisitUiState.NotStarted(listOf(bakery, apartments)))
        composeRule.onNodeWithText(string(R.string.start_visit)).assertIsNotEnabled()

        composeRule.onNodeWithText(apartments.name).performClick()
        composeRule.onNodeWithText(string(R.string.job_name_label)).performTextInput("Boiler")

        assertEquals(listOf("customer 2", "job Boiler"), actions)
    }

    @Test
    fun completeFormCanBeStarted() {
        show(CurrentVisitUiState.NotStarted(listOf(bakery, apartments), bakery, "Boiler service"))

        composeRule.onNodeWithText(bakery.name).assertIsSelected()
        composeRule.onNodeWithText(string(R.string.start_visit)).assertIsEnabled().performClick()

        assertEquals(listOf("start"), actions)
    }

    @Test
    fun jobNameLimitIsExplained() {
        show(CurrentVisitUiState.NotStarted(listOf(bakery), isJobNameLimitHit = true))

        composeRule.onNodeWithText(
            string(R.string.job_name_limit_reached, MAX_JOB_NAME_LENGTH),
            useUnmergedTree = true,
        ).assertIsDisplayed()
    }

    @Test
    fun workingVisitCanBePausedAndFinished() {
        show(
            CurrentVisitUiState.InProgress(
                visit = startedVisit,
                now = startedVisit.startedAt.plusSeconds(3_849),
            ),
        )

        composeRule.onNodeWithText("1:04:09").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.working)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.pause)).performClick()
        composeRule.onNodeWithText(string(R.string.finish)).performClick()

        assertEquals(listOf("pause", "finish"), actions)
    }

    @Test
    fun pausedVisitShowsTimeWithoutTheBreakAndCanBeResumed() {
        show(
            CurrentVisitUiState.InProgress(
                visit = startedVisit.copy(
                    breaks = listOf(
                        VisitBreak(startedVisit.startedAt.plusSeconds(60), endedAt = null),
                    ),
                ),
                now = startedVisit.startedAt.plusSeconds(660),
            ),
        )

        composeRule.onNodeWithText("0:01:00").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.duration_minutes, 10), useUnmergedTree = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.resume)).performClick()

        assertEquals(listOf("resume"), actions)
    }

    @Test
    fun finishingIsConfirmedInADialog() {
        show(
            CurrentVisitUiState.InProgress(
                visit = startedVisit,
                now = startedVisit.startedAt,
                isConfirmingFinish = true,
            ),
        )

        composeRule.onNodeWithText(string(R.string.keep_tracking)).performClick()
        composeRule.onNodeWithText(string(R.string.finish_visit)).performClick()

        assertEquals(listOf("dismiss", "confirm"), actions)
    }

    @Test
    fun loadFailureIsExplained() {
        show(CurrentVisitUiState.LoadFailed)

        composeRule.onNodeWithText(string(R.string.load_failed)).assertIsDisplayed()
    }
}
