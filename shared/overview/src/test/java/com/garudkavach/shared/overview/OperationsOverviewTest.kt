package com.garudkavach.shared.overview

import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.model.QueryStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class OperationsOverviewTest {
    @Test
    fun `snapshot counts operational statuses and sorts recent requests`() {
        val queries = listOf(
            query(1, QueryStatus.RESOLVED, "2026-07-20T10:00:00Z"),
            query(2, QueryStatus.PENDING, "2026-07-28T10:00:00Z"),
            query(3, QueryStatus.IN_PROGRESS, "2026-07-27T10:00:00Z"),
        )
        val guards = listOf(
            Guard(1, "A", status = GuardStatus.ACTIVE),
            Guard(2, "B", status = GuardStatus.ON_LEAVE),
        )

        val result = buildOperationsSnapshot(queries, guards)

        assertEquals(1, result.pendingQueries)
        assertEquals(1, result.inProgressQueries)
        assertEquals(1, result.activeGuards)
        assertEquals(2, result.recentQueries.first().id)
    }

    private fun query(id: Int, status: QueryStatus, date: String) = BookingQuery(
        id = id,
        name = "Client $id",
        serviceType = "Event Security",
        submittedAt = date,
        status = status,
    )
}
