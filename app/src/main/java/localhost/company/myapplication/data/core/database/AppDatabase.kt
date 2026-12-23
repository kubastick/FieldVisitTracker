package localhost.company.myapplication.data.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import localhost.company.myapplication.data.visit.dao.VisitDao
import localhost.company.myapplication.data.visit.entities.VisitBreakEntity
import localhost.company.myapplication.data.visit.entities.VisitEntity

@Database(entities = [VisitEntity::class, VisitBreakEntity::class], version = 1)
@TypeConverters(InstantConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun visitDao(): VisitDao
}
