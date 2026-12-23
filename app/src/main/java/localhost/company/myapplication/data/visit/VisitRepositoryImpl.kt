package localhost.company.myapplication.data.visit

import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import localhost.company.myapplication.data.visit.dao.VisitDao
import localhost.company.myapplication.data.visit.entities.VisitEntity
import localhost.company.myapplication.data.visit.mappers.toDomain
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.VisitRepository
import localhost.company.myapplication.domain.visit.models.Visit

class VisitRepositoryImpl @Inject constructor(
    private val visitDao: VisitDao,
    private val customerRepository: CustomerRepository,
    private val clock: Clock,
) : VisitRepository {
    override fun observeActiveVisit(): Flow<Visit?> =
        visitDao.observeActive().map { it?.toDomain(customerRepository.getCustomers()) }

    override fun observeFinishedVisits(): Flow<List<Visit>> =
        visitDao.observeFinished().map { visits ->
            val customers = customerRepository.getCustomers()
            visits.map { it.toDomain(customers) }
        }

    override fun observeVisit(visitId: Long): Flow<Visit?> =
        visitDao.observeById(visitId).map { it?.toDomain(customerRepository.getCustomers()) }

    override suspend fun startVisit(customer: Customer, jobName: String) {
        visitDao.insertIfNoneActive(
            VisitEntity(
                customerId = customer.id,
                jobName = jobName.trim(),
                startedAt = clock.instant(),
            ),
        )
    }

    override suspend fun pauseVisit(visitId: Long) {
        visitDao.startBreak(visitId, clock.instant())
    }

    override suspend fun resumeVisit(visitId: Long) {
        visitDao.endBreak(visitId, clock.instant())
    }

    override suspend fun finishVisit(visitId: Long) {
        visitDao.finish(visitId, clock.instant())
    }

    override suspend fun updateNote(visitId: Long, note: String) {
        visitDao.updateNote(visitId, note.trim().ifEmpty { null })
    }
}
