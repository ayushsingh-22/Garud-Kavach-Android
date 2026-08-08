package com.garudkavach.feature.customer.presentation

import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class CustomerOverviewTest {
    @Test
    fun `rejected bookings are excluded from committed spend`() {
        val bookings = listOf(
            booking(1, QueryStatus.IN_PROGRESS, 5000.0),
            booking(2, QueryStatus.REJECTED, 7000.0),
            booking(3, QueryStatus.RESOLVED, 3000.0),
        )

        val result = buildCustomerOverview(null, bookings)

        assertEquals(1, result.activeBookings)
        assertEquals(1, result.completedBookings)
        assertEquals(8000.0, result.committedSpend, 0.0)
    }

    private fun booking(id: Int, status: QueryStatus, cost: Double) = BookingQuery(
        id = id,
        name = "Client",
        serviceType = "Bodyguard Services",
        submittedAt = "2026-07-${20 + id}T10:00:00Z",
        status = status,
        cost = cost,
    )
}
