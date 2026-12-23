package localhost.company.myapplication

import java.time.Instant
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.VisitBreak

val bakery = Customer(id = 1, name = "Larkfield Bakery")
val apartments = Customer(id = 2, name = "Osprey Court Apartments")

/** An instant on the day of the test visits, such as at("09:30"). */
fun at(time: String): Instant = Instant.parse("2026-01-05T$time:00Z")

fun visit(
    id: Long = 1,
    customer: Customer = bakery,
    startedAt: Instant = at("08:00"),
    finishedAt: Instant? = null,
    breaks: List<VisitBreak> = emptyList(),
    note: String? = null,
) = Visit(
    id = id,
    customer = customer,
    jobName = "Boiler service",
    startedAt = startedAt,
    finishedAt = finishedAt,
    breaks = breaks,
    note = note,
)
