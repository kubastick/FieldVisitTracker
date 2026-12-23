package localhost.company.myapplication.core

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import localhost.company.myapplication.data.customer.CustomerRepositoryImpl
import localhost.company.myapplication.data.visit.VisitRepositoryImpl
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.domain.visit.VisitRepository

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {
    @Binds
    @Singleton
    fun bindCustomerRepository(impl: CustomerRepositoryImpl): CustomerRepository

    @Binds
    @Singleton
    fun bindVisitRepository(impl: VisitRepositoryImpl): VisitRepository
}

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()
}
