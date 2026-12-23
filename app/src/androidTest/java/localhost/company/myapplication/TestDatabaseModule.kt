package localhost.company.myapplication

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton
import localhost.company.myapplication.data.core.database.AppDatabase
import localhost.company.myapplication.data.core.database.DatabaseModule
import localhost.company.myapplication.data.visit.dao.VisitDao

/** Keeps tests that open the whole app away from the visits saved on the device. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

    @Provides
    fun provideVisitDao(database: AppDatabase): VisitDao = database.visitDao()
}
