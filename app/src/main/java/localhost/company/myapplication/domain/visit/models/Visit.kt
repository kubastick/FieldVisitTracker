package localhost.company.myapplication.domain.visit.models

import java.time.Duration
import java.time.Instant
import localhost.company.myapplication.domain.customer.models.Customer

data class Visit(
    val id: Long,
    val customer: Customer,
    val jobName: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    /** In the order they were taken. */
    val breaks: List<VisitBreak>,
    val note: String?,
) {
    /** The break the technician is on right now, or null if they are working or the visit is over. */
    val currentBreak: VisitBreak?
        get() = if (finishedAt == null) breaks.lastOrNull { it.isInProgress } else null

    val isPaused: Boolean
        get() = currentBreak != null

    /** The visit so far, breaks included. Ends at [now] unless the visit is finished. */
    fun periodAt(now: Instant): TimePeriod = TimePeriod(startedAt, finishedAt ?: now)

    /** The stretches of work between breaks. */
    fun workPeriodsAt(now: Instant): List<TimePeriod> = buildList {
        var workStart = startedAt
        for (visitBreak in breaks) {
            add(TimePeriod(workStart, visitBreak.startedAt))
            workStart = visitBreak.endedAt ?: return@buildList
        }
        add(TimePeriod(workStart, finishedAt ?: now))
    }

    fun workedAt(now: Instant): Duration =
        workPeriodsAt(now).fold(Duration.ZERO) { total, period -> total + period.duration }

    fun breakTimeAt(now: Instant): Duration =
        breaks.fold(Duration.ZERO) { total, visitBreak ->
            total + TimePeriod(visitBreak.startedAt, visitBreak.endedAt ?: finishedAt ?: now).duration
        }
}
