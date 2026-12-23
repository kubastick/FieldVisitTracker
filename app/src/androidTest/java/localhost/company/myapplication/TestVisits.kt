package localhost.company.myapplication

import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import localhost.company.myapplication.domain.customer.models.Customer
import localhost.company.myapplication.domain.visit.models.Visit

val bakery = Customer(id = 1, name = "Larkfield Bakery")
val apartments = Customer(id = 2, name = "Osprey Court Apartments")

val startedVisit = Visit(
    id = 1,
    customer = bakery,
    jobName = "Boiler service",
    startedAt = Instant.parse("2026-01-05T08:00:00Z"),
    finishedAt = null,
    breaks = emptyList(),
    note = null,
)

fun string(@StringRes id: Int, vararg args: Any): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)
