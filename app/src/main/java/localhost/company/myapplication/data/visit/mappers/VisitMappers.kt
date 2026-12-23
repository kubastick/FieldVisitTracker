package localhost.company.myapplication.data.visit.mappers

import localhost.company.myapplication.data.visit.entities.VisitBreakEntity
import localhost.company.myapplication.data.visit.entities.VisitWithBreaks
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit
import localhost.company.myapplication.domain.visit.models.VisitBreak

fun VisitWithBreaks.toDomain(customers: List<Customer>) = Visit(
    id = visit.id,
    customer = customers.find { it.id == visit.customerId }
        ?: error("Visit ${visit.id} has an unknown customer ${visit.customerId}"),
    jobName = visit.jobName,
    startedAt = visit.startedAt,
    finishedAt = visit.finishedAt,
    // By id, not by time: the phone's clock may have been changed between breaks.
    breaks = breaks.sortedBy { it.id }.map { it.toDomain() },
    note = visit.note,
)

fun VisitBreakEntity.toDomain() = VisitBreak(startedAt = startedAt, endedAt = endedAt)
