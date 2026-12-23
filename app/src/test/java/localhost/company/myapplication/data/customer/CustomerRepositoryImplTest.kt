package localhost.company.myapplication.data.customer

import kotlinx.coroutines.test.runTest
import localhost.company.myapplication.apartments
import localhost.company.myapplication.bakery
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerRepositoryImplTest {
    /** Saved visits hold only these ids, so a changed id would show the wrong customer. */
    @Test
    fun `customers keep their ids`() = runTest {
        assertEquals(listOf(bakery, apartments), CustomerRepositoryImpl().getCustomers())
    }
}
