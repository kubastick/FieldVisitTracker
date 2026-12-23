package localhost.company.myapplication.domain.visit.models

import java.time.Duration
import java.time.Instant

data class TimePeriod(
    val start: Instant,
    val end: Instant,
) {
    /** Never negative, even if the phone's clock was moved back between [start] and [end]. */
    val duration: Duration
        get() = Duration.between(start, end).coerceAtLeast(Duration.ZERO)
}
