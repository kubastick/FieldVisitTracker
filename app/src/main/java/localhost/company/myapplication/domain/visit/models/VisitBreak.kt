package localhost.company.myapplication.domain.visit.models

import java.time.Instant

data class VisitBreak(
    val startedAt: Instant,
    /** Null while the break is still going on. */
    val endedAt: Instant?,
) {
    val isInProgress: Boolean
        get() = endedAt == null
}
