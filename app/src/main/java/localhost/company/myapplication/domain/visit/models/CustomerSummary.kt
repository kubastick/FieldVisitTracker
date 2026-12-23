package localhost.company.myapplication.domain.visit.models

import java.time.Duration
import java.time.Instant
import localhost.company.myapplication.domain.customer.models.Customer

/**
 * The completed visits of one customer, to be shared outside the app. Leaves out private notes, so
 * never add them here.
 */
data class CustomerSummary(
    val customer: Customer,
    val visits: List<SummarizedVisit>,
) {
    /** The sum of the durations as they are listed, so that the customer can check it. */
    val totalWorked: Duration
        get() = visits.fold(Duration.ZERO) { total, visit -> total + visit.worked }
}

data class SummarizedVisit(
    val jobName: String,
    val startedAt: Instant,
    /** Without breaks. In whole minutes, or in whole seconds if it is shorter than a minute. */
    val worked: Duration,
)

/** Keeps the order of the visits. */
fun List<Visit>.summarizeFor(customer: Customer) = CustomerSummary(
    customer = customer,
    visits = filter { it.customer.id == customer.id }.mapNotNull { it.summarize() },
)

private fun Visit.summarize(): SummarizedVisit? {
    val worked = workedAt(finishedAt ?: return null)
    return SummarizedVisit(
        jobName = jobName,
        startedAt = startedAt,
        worked = if (worked.toMinutes() > 0) {
            Duration.ofMinutes(worked.toMinutes())
        } else {
            Duration.ofSeconds(worked.seconds)
        },
    )
}
