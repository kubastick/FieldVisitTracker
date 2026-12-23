package localhost.company.myapplication.presentation.screens.history

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import localhost.company.myapplication.R
import localhost.company.myapplication.bakery
import localhost.company.myapplication.data.core.database.AppDatabase
import localhost.company.myapplication.data.customer.CustomerRepositoryImpl
import localhost.company.myapplication.data.visit.VisitRepositoryImpl
import localhost.company.myapplication.data.visit.entities.VisitEntity
import localhost.company.myapplication.string
import localhost.company.myapplication.ui.theme.FieldVisitTimeTrackerTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** Runs on a real database, because the message depends on how long the whole summary gets. */
@OptIn(ExperimentalTestApi::class)
class HistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext,
        AppDatabase::class.java,
    ).build()

    @After
    fun tearDown() = database.close()

    @Test
    fun explainsThatACustomerHasTooManyVisitsToShare() {
        val startedAt = Instant.parse("2026-01-05T08:00:00Z")
        val visit = VisitEntity(
            customerId = bakery.id,
            jobName = "a".repeat(100),
            startedAt = startedAt,
            finishedAt = startedAt.plusSeconds(60),
        )
        runBlocking { repeat(1_000) { database.visitDao().insert(visit) } }
        val viewModel = HistoryViewModel(
            VisitRepositoryImpl(
                visitDao = database.visitDao(),
                customerRepository = CustomerRepositoryImpl(),
                clock = Clock.fixed(startedAt, ZoneOffset.UTC),
            ),
        )
        composeRule.setContent {
            FieldVisitTimeTrackerTheme {
                HistoryScreen(onBack = {}, onVisitClick = {}, viewModel = viewModel)
            }
        }

        composeRule.waitUntilExactlyOneExists(hasText(string(R.string.share)), TIMEOUT_MILLIS)
        composeRule.onNodeWithText(string(R.string.share)).performClick()
        composeRule.onNode(hasText(bakery.name) and hasAnyAncestor(isDialog())).performClick()

        composeRule.waitUntilExactlyOneExists(
            hasText(string(R.string.share_too_long)),
            TIMEOUT_MILLIS,
        )
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
