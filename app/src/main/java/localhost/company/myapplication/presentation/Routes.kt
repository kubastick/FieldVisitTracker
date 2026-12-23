package localhost.company.myapplication.presentation

import kotlinx.serialization.Serializable

@Serializable
data object CurrentVisitRoute

@Serializable
data object HistoryRoute

@Serializable
data class VisitDetailsRoute(val visitId: Long)
