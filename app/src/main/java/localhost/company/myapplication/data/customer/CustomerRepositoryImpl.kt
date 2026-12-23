package localhost.company.myapplication.data.customer

import javax.inject.Inject
import localhost.company.myapplication.domain.customer.CustomerRepository
import localhost.company.myapplication.domain.customer.models.Customer

/**
 * Hardcoded, fictional customers. Saved visits refer to them by id, so never remove a customer or
 * change or reuse an id.
 */
class CustomerRepositoryImpl @Inject constructor() : CustomerRepository {
    override suspend fun getCustomers(): List<Customer> = listOf(
        Customer(id = 1, name = "Larkfield Bakery"),
        Customer(id = 2, name = "Osprey Court Apartments"),
    )
}
