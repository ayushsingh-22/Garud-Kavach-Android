package com.garudkavach.feature.hr.presentation

import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HrOverviewTest {
    @Test
    fun `overview identifies active upcoming leave and finalized payroll`() {
        val shifts = listOf(
            shift(1, "2026-07-28T09:00:00Z", "2026-07-28T17:00:00Z"),
            shift(2, "2026-07-29T09:00:00Z", "2026-07-29T17:00:00Z"),
        )
        val payroll = listOf(Payroll(4, 1, month = "2026-07", totalHours = 8.0, overtimeHours = 0.0, paidHours = 8.0, ratePerHour = 200.0, totalPay = 1600.0, status = "finalized"))
        val leave = LeaveRequest(1, 1, startDate = "2026-08-01", endDate = "2026-08-02", status = "pending", createdAt = "2026-07-28T00:00:00Z")
        val guard = Guard(1, "A", status = GuardStatus.ACTIVE)

        val result = buildHrOverview(shifts, listOf(guard), payroll, listOf(leave), listOf(guard), Instant.parse("2026-07-28T10:00:00Z"))

        assertEquals(1, result.activeShifts)
        assertEquals(1, result.upcomingShifts.size)
        assertEquals(1, result.pendingLeaves)
        assertTrue(result.payrollFinalized)
    }

    private fun shift(id: Int, start: String, end: String) = Shift(id, 1, startTime = start, endTime = end, status = ShiftStatus.SCHEDULED)
}
