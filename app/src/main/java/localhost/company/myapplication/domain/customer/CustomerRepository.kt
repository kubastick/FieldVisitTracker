package localhost.company.myapplication.domain.customer

import localhost.company.myapplication.domain.customer.models.Customer

interface CustomerRepository {
    suspend fun getCustomers(): List<Customer>
}
