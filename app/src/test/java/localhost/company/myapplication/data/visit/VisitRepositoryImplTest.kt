package localhost.company.myapplication.data.visit

import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.ZoneOffset
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.at
import localhost.company.myapplication.bakery
import localhost.company.myapplication.data.visit.dao.VisitDao
import localhost.company.myapplication.data.visit.entities.VisitEntity
import localhost.company.myapplication.data.visit.entities.VisitWithBreaks
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.visit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class VisitRepositoryImplTest {
    private val now = at("09:00")
    private val visitDao = mockk<VisitDao>(relaxUnitFun = true)
    private val customerRepository = mockk<CustomerRepository> {
        coEvery { getCustomers() } returns listOf(bakery)
    }
    private val repository =
        VisitRepositoryImpl(visitDao, customerRepository, Clock.fixed(now, ZoneOffset.UTC))

    private val entity = VisitWithBreaks(
        visit = VisitEntity(
            id = 1,
            customerId = 1,
            jobName = "Boiler service",
            startedAt = at("08:00"),
        ),
        breaks = emptyList(),
    )

    @Test
    fun `start saves the visit with the current time and a trimmed job name`() = runTest {
        repository.startVisit(bakery, "  Boiler service ")

        coVerify {
            visitDao.insertIfNoneActive(
                VisitEntity(
                    customerId = 1,
                    jobName = "Boiler service",
                    startedAt = now,
                ),
            )
        }
    }

    @Test
    fun `start passes on the failure when another visit is active`() {
        coEvery { visitDao.insertIfNoneActive(any()) } throws IllegalStateException()

        assertThrows(IllegalStateException::class.java) {
            runTest { repository.startVisit(bakery, "Boiler service") }
        }
    }

    @Test
    fun `pause, resume and finish save the current time`() = runTest {
        repository.pauseVisit(1)
        repository.resumeVisit(1)
        repository.finishVisit(1)

        coVerify {
            visitDao.startBreak(1, now)
            visitDao.endBreak(1, now)
            visitDao.finish(1, now)
        }
    }

    @Test
    fun `note is trimmed and a blank one removed`() = runTest {
        repository.updateNote(1, " Valve is stiff\n")
        repository.updateNote(1, "  ")

        coVerify {
            visitDao.updateNote(1, "Valve is stiff")
            visitDao.updateNote(1, null)
        }
    }

    @Test
    fun `observed visits are domain models`() = runTest {
        every { visitDao.observeActive() } returns flowOf(entity, null)
        every { visitDao.observeById(1) } returns flowOf(entity)
        every { visitDao.observeFinished() } returns flowOf(listOf(entity))

        repository.observeActiveVisit().test {
            assertEquals(visit(), awaitItem())
            assertEquals(null, awaitItem())
            awaitComplete()
        }
        repository.observeVisit(1).test {
            assertEquals(visit(), awaitItem())
            awaitComplete()
        }
        repository.observeFinishedVisits().test {
            assertEquals(listOf(visit()), awaitItem())
            awaitComplete()
        }
    }
}
