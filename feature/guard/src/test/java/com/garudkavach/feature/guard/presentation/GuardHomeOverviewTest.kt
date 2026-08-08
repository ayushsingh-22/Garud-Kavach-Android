package com.garudkavach.feature.guard.presentation

import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class GuardHomeOverviewTest {
    @Test
    fun `home selects current shift and orders upcoming shifts`() {
        val shifts = listOf(
            shift(3, "2026-07-30T09:00:00Z", "2026-07-30T17:00:00Z", 0.0),
            shift(1, "2026-07-28T09:00:00Z", "2026-07-28T17:00:00Z", 4.0),
            shift(2, "2026-07-29T09:00:00Z", "2026-07-29T17:00:00Z", 8.0),
        )

        val result = buildGuardHome(null, shifts, Instant.parse("2026-07-28T10:00:00Z"))

        assertNotNull(result.currentShift)
        assertEquals(2, result.upcomingShifts.first().id)
        assertEquals(12.0, result.workedHours, 0.0)
    }

    private fun shift(id: Int, start: String, end: String, actual: Double) = Shift(
        id = id,
        guardId = 1,
        startTime = start,
        endTime = end,
        actualHours = actual,
        status = ShiftStatus.SCHEDULED,
    )
}
