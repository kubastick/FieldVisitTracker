package localhost.company.myapplication.data.visit.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import localhost.company.myapplication.data.visit.entities.VisitEntity
import localhost.company.myapplication.data.visit.entities.VisitWithBreaks

@Dao
interface VisitDao {
    @Transaction
    @Query("SELECT * FROM visits WHERE finished_at IS NULL LIMIT 1")
    fun observeActive(): Flow<VisitWithBreaks?>

    @Transaction
    @Query("SELECT * FROM visits WHERE finished_at IS NOT NULL ORDER BY started_at DESC, id DESC")
    fun observeFinished(): Flow<List<VisitWithBreaks>>

    @Transaction
    @Query("SELECT * FROM visits WHERE id = :visitId")
    fun observeById(visitId: Long): Flow<VisitWithBreaks?>

    /** Checks and inserts in one transaction, so two visits can never be active at once. */
    @Transaction
    suspend fun insertIfNoneActive(visit: VisitEntity) {
        check(!hasActive()) { "Another visit has not been finished yet" }
        insert(visit)
    }

    @Query("SELECT EXISTS(SELECT 1 FROM visits WHERE finished_at IS NULL)")
    suspend fun hasActive(): Boolean

    @Insert
    suspend fun insert(visit: VisitEntity): Long

    @Query(
        """
        INSERT INTO visit_breaks (visit_id, started_at)
        SELECT id, :startedAt FROM visits
        WHERE id = :visitId AND finished_at IS NULL AND NOT EXISTS (
            SELECT 1 FROM visit_breaks WHERE visit_id = :visitId AND ended_at IS NULL
        )
        """,
    )
    suspend fun startBreak(visitId: Long, startedAt: Instant)

    @Query("UPDATE visit_breaks SET ended_at = :endedAt WHERE visit_id = :visitId AND ended_at IS NULL")
    suspend fun endBreak(visitId: Long, endedAt: Instant)

    @Transaction
    suspend fun finish(visitId: Long, finishedAt: Instant) {
        endBreak(visitId, finishedAt)
        setFinishedAt(visitId, finishedAt)
    }

    @Query("UPDATE visits SET finished_at = :finishedAt WHERE id = :visitId AND finished_at IS NULL")
    suspend fun setFinishedAt(visitId: Long, finishedAt: Instant)

    @Query("UPDATE visits SET note = :note WHERE id = :visitId")
    suspend fun updateNote(visitId: Long, note: String?)
}
