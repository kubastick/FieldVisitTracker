package localhost.company.myapplication.presentation.screens.history

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import localhost.company.myapplication.R
import localhost.company.myapplication.apartments
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.startedVisit
import localhost.company.myapplication.string
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HistoryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clickedVisits = mutableListOf<Long>()
    private val sharedCustomers = mutableListOf<Customer>()

    private fun show(state: HistoryUiState) = composeRule.setContent {
        FieldVisitTimeTrackerTheme {
            HistoryContent(
                state = state,
                onBack = {},
                onVisitClick = { clickedVisits += it },
                onShareClick = { sharedCustomers += it },
            )
        }
    }

    @Test
    fun repeatJobsAreListedSeparatelyWithoutShowingNotes() {
        val first = startedVisit.copy(
            id = 1,
            finishedAt = startedVisit.startedAt.plusSeconds(30 * 60),
            note = "Valve is stiff",
        )
        val second = startedVisit.copy(
            id = 2,
            finishedAt = startedVisit.startedAt.plusSeconds(90 * 60),
        )
        show(HistoryUiState.Loaded(listOf(second, first)))

        composeRule.onAllNodesWithText("Boiler service").assertCountEquals(2)
        composeRule.onNodeWithText("Valve is stiff").assertDoesNotExist()
        composeRule.onNodeWithContentDescription(string(R.string.history_has_note)).assertExists()
        composeRule.onNodeWithText(string(R.string.duration_hours_minutes, 1, 30)).performClick()

        assertEquals(listOf(2L), clickedVisits)
    }

    @Test
    fun eachDayHasItsOwnHeading() {
        val visit = startedVisit.copy(finishedAt = startedVisit.startedAt.plusSeconds(60))
        val twoDaysLater = 2 * 24 * 60 * 60L
        show(
            HistoryUiState.Loaded(
                listOf(
                    visit.copy(
                        id = 2,
                        startedAt = visit.startedAt.plusSeconds(twoDaysLater),
                        finishedAt = visit.startedAt.plusSeconds(twoDaysLater + 60),
                    ),
                    visit,
                ),
            ),
        )

        composeRule.onAllNodes(isHeading()).assertCountEquals(2)
    }

    @Test
    fun loadingIsAnnounced() {
        show(HistoryUiState.Loading)

        composeRule.onNodeWithContentDescription(string(R.string.history_loading))
            .assertIsDisplayed()
    }

    @Test
    fun emptyHistorySaysWhatWillAppear() {
        show(HistoryUiState.Loaded(emptyList()))

        composeRule.onNodeWithText(string(R.string.history_empty_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.history_empty_message)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.share)).assertDoesNotExist()
    }

    @Test
    fun loadFailureIsExplained() {
        show(HistoryUiState.LoadFailed)

        composeRule.onNodeWithText(string(R.string.load_failed)).assertIsDisplayed()
    }

    @Test
    fun sharingAsksForOneCustomer() {
        showVisitsOfBothCustomers()

        composeRule.onNodeWithText(string(R.string.share)).performClick()
        assertEquals(emptyList<Customer>(), sharedCustomers)
        dialogNode(apartments.name).performClick()

        assertEquals(listOf(apartments), sharedCustomers)
        composeRule.onNodeWithText(string(R.string.share_title)).assertDoesNotExist()
    }

    @Test
    fun cancellingSharesNothing() {
        showVisitsOfBothCustomers()

        composeRule.onNodeWithText(string(R.string.share)).performClick()
        composeRule.onNodeWithText(string(R.string.cancel)).performClick()

        assertEquals(emptyList<Customer>(), sharedCustomers)
        composeRule.onNodeWithText(string(R.string.share_title)).assertDoesNotExist()
    }

    private fun showVisitsOfBothCustomers() {
        val visit = startedVisit.copy(finishedAt = startedVisit.startedAt.plusSeconds(60))
        show(HistoryUiState.Loaded(listOf(visit, visit.copy(id = 2, customer = apartments))))
    }

    /** The names are in the list behind the dialog too. */
    private fun dialogNode(text: String) =
        composeRule.onNode(hasText(text) and hasAnyAncestor(isDialog()))
}
