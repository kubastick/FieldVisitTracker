package localhost.company.myapplication

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.text.format.DateFormat
import androidx.core.content.IntentCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import localhost.company.myapplication.core.TimeModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

/** Uses the whole app as a technician would. Only the clock and the database file are replaced. */
@HiltAndroidTest
@UninstallModules(TimeModule::class)
class ShareVisitsEndToEndTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    /** See [MainActivityTest]. */
    @get:Rule(order = 1)
    val timeout: Timeout = Timeout.seconds(60)

    private val testClock = AdjustableClock(at("12:00:00"))

    @BindValue
    @JvmField
    val clock: Clock = testClock

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val shareMenu = ShareMenuMonitor()

    @Before
    fun setUp() = instrumentation.addMonitor(shareMenu)

    @After
    fun tearDown() = instrumentation.removeMonitor(shareMenu)

    @Test
    fun recordedVisitReachesTheShareMenuWithExactMinutesAndUnchangedNames() {
        val jobName = "Čerpadlo \"A\" & <50%> %1\$s"
        val startedAt = at("13:00:00")

        ActivityScenario.launch(MainActivity::class.java).use {
            startVisit(apartments.name, "Lift inspection")
            testClock.now = at("12:30:00")
            finishVisit()

            // 65 min 20 s of work around a break.
            testClock.now = startedAt
            startVisit(bakery.name, jobName)
            testClock.now = at("13:30:20")
            click(string(R.string.pause))
            find(string(R.string.resume))
            testClock.now = at("13:45:50")
            click(string(R.string.resume))
            find(string(R.string.pause))
            testClock.now = at("14:20:50")
            finishVisit()

            click(string(R.string.history_title))
            click(string(R.string.share))
            // The customer is also in the list behind the dialog.
            find(string(R.string.share_title))
            click(bakery.name)

            assertEquals(
                """
                Completed visits for Larkfield Bakery

                ${dayOf(startedAt)}
                $jobName: 1 h 5 min

                Total time: 1 h 5 min
                """.trimIndent(),
                shareMenu.awaitSharedText(),
            )
        }
    }

    private fun startVisit(customerName: String, jobName: String) {
        find(string(R.string.start_visit_title))
        click(customerName)
        enterText(jobName)
        click(string(R.string.start_visit))
        find(string(R.string.pause))
    }

    /** Ends back on the form for the next visit. */
    private fun finishVisit() {
        click(string(R.string.finish))
        click(string(R.string.finish_visit))
        find(string(R.string.visit_title))
        click(string(R.string.back))
        find(string(R.string.start_visit_title))
        // The note on the screen being left is a text field too.
        waitUntilGone(string(R.string.visit_title))
    }

    /** In the device's language, as the app shows it. */
    private fun dayOf(instant: Instant): String {
        val locale = instrumentation.targetContext.resources.configuration.locales[0]
        val pattern = DateFormat.getBestDateTimePattern(locale, "yMMMMEEEEd")
        return DateTimeFormatter.ofPattern(pattern, locale)
            .format(instant.atZone(ZoneId.systemDefault()))
    }

    private fun at(time: String): Instant = Instant.parse("2026-01-05T${time}Z")
}

private class AdjustableClock(@Volatile var now: Instant) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = fixed(now, zone)
}

/** Keeps Android's Share menu from opening and remembers the text it was given. */
private class ShareMenuMonitor : Instrumentation.ActivityMonitor() {
    private val sharedTexts = LinkedBlockingQueue<String>()

    override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
        if (intent.action != Intent.ACTION_CHOOSER) return null
        val shared =
            IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        sharedTexts += shared?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
    }

    fun awaitSharedText(): String =
        sharedTexts.poll(10, TimeUnit.SECONDS) ?: throw AssertionError("Nothing was shared")
}
