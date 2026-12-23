package localhost.company.myapplication.data.visit.entities

import androidx.room.Embedded
import androidx.room.Relation

data class VisitWithBreaks(
    @Embedded val visit: VisitEntity,
    @Relation(parentColumn = "id", entityColumn = "visit_id")
    val breaks: List<VisitBreakEntity>,
)
