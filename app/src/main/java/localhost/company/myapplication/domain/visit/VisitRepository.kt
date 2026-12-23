package localhost.company.myapplication.domain.visit

import kotlinx.coroutines.flow.Flow
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit

interface VisitRepository {
    /** The visit being tracked, paused or not, or null if there is none. */
    fun observeActiveVisit(): Flow<Visit?>

    /** Most recent first. */
    fun observeFinishedVisits(): Flow<List<Visit>>

    fun observeVisit(visitId: Long): Flow<Visit?>

    /** @throws IllegalStateException if another visit has not been finished yet. */
    suspend fun startVisit(customer: Customer, jobName: String)

    /** Does nothing if the visit is already paused or finished. */
    suspend fun pauseVisit(visitId: Long)

    /** Does nothing if the visit is not paused. */
    suspend fun resumeVisit(visitId: Long)

    /** Ends the current break too, if there is one. Does nothing if already finished. */
    suspend fun finishVisit(visitId: Long)

    /** A blank [note] removes it. */
    suspend fun updateNote(visitId: Long, note: String)
}
