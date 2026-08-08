package com.garudkavach.feature.guard.presentation

import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class GuardShiftRulesTest {
    private val now = Instant.parse("2026-07-27T10:00:00Z")

    @Test
    fun `scheduled shift spanning now is active`() {
        assertEquals(
            GuardShiftGroup.ACTIVE_NOW,
            groupShift(shift("2026-07-27T09:00:00Z", "2026-07-27T17:00:00Z"), now),
        )
    }

    @Test
    fun `future scheduled shift is upcoming`() {
        assertEquals(
            GuardShiftGroup.UPCOMING,
            groupShift(shift("2026-07-28T09:00:00Z", "2026-07-28T17:00:00Z"), now),
        )
    }

    @Test
    fun `duration is computed from server timestamps`() {
        assertEquals(8L * 60L, shiftDuration(shift("2026-07-27T09:00:00Z", "2026-07-27T17:00:00Z"))?.toMinutes())
    }

    private fun shift(start: String, end: String) = Shift(
        id = 1,
        guardId = 2,
        startTime = start,
        endTime = end,
        status = ShiftStatus.SCHEDULED,
    )
}
