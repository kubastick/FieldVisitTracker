package localhost.company.myapplication.presentation.screens.history

import java.time.LocalDate
import java.time.ZoneId
import localhost.company.myapplication.domain.visit.models.Visit

/** Groups visits by the day they started on in [zone], keeping their order. */
fun List<Visit>.groupByDay(zone: ZoneId): Map<LocalDate, List<Visit>> =
    groupBy { it.startedAt.atZone(zone).toLocalDate() }
