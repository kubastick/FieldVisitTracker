package localhost.company.myapplication.data.visit.dao

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import localhost.company.myapplication.data.core.database.AppDatabase
import localhost.company.myapplication.data.visit.entities.VisitEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the queries for real, because they are what keeps a visit's times consistent. */
@RunWith(AndroidJUnit4::class)
class VisitDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var visitDao: VisitDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java,
        ).build()
        visitDao = database.visitDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun onlyOneVisitCanBeActive() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))

        assertThrows(IllegalStateException::class.java) {
            runBlocking { visitDao.insertIfNoneActive(visit(startedAt = at(1))) }
        }
        assertEquals(at(0), active().visit.startedAt)
    }

    @Test
    fun pausingTwiceKeepsTheFirstBreak() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))
        val id = active().visit.id

        visitDao.startBreak(id, at(10))
        visitDao.startBreak(id, at(11))

        assertEquals(listOf(at(10)), active().breaks.map { it.startedAt })
    }

    @Test
    fun resumingEndsOnlyTheCurrentBreak() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))
        val id = active().visit.id

        visitDao.startBreak(id, at(10))
        visitDao.endBreak(id, at(15))
        visitDao.startBreak(id, at(20))
        visitDao.endBreak(id, at(30))
        visitDao.endBreak(id, at(40))

        assertEquals(listOf(at(15), at(30)), active().breaks.map { it.endedAt })
    }

    @Test
    fun finishingDuringABreakEndsBoth() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))
        val id = active().visit.id
        visitDao.startBreak(id, at(10))

        visitDao.finish(id, at(20))

        assertNull(visitDao.observeActive().first())
        val finished = visitDao.observeFinished().first().single()
        assertEquals(at(20), finished.visit.finishedAt)
        assertEquals(at(20), finished.breaks.single().endedAt)
    }

    @Test
    fun finishedVisitStaysAsItIs() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))
        val id = active().visit.id
        visitDao.finish(id, at(20))

        visitDao.finish(id, at(30))
        visitDao.startBreak(id, at(30))

        val finished = visitDao.observeById(id).first()
        assertEquals(at(20), finished?.visit?.finishedAt)
        assertEquals(0, finished?.breaks?.size)
    }

    @Test
    fun repeatJobsAreKeptMostRecentFirst() = runBlocking {
        listOf(0L, 60L).forEach { minute ->
            visitDao.insertIfNoneActive(visit(startedAt = at(minute)))
            visitDao.finish(active().visit.id, at(minute + 30))
        }

        assertEquals(
            listOf(at(60), at(0)),
            visitDao.observeFinished().first().map { it.visit.startedAt },
        )
    }

    @Test
    fun noteCanBeSavedAndRemoved() = runBlocking {
        visitDao.insertIfNoneActive(visit(startedAt = at(0)))
        val id = active().visit.id

        visitDao.updateNote(id, "Valve is stiff")
        assertEquals("Valve is stiff", active().visit.note)

        visitDao.updateNote(id, null)
        assertNull(active().visit.note)
    }

    private suspend fun active() =
        visitDao.observeActive().first().also { assertNotNull(it) }!!

    private fun at(minute: Long): Instant =
        Instant.parse("2026-01-05T08:00:00Z").plusSeconds(minute * 60)

    private fun visit(startedAt: Instant) = VisitEntity(
        customerId = 1,
        jobName = "Boiler service",
        startedAt = startedAt,
    )
}
