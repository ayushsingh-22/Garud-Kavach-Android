package com.garudkavach.feature.hr.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShiftValidationTest {
    private val valid = ShiftDraft(
        guardId = "4",
        queryId = "8",
        startTime = "2026-07-27T09:00",
        endTime = "2026-07-27T17:00",
        actualHours = "8",
    )

    @Test fun `valid shift passes`() = assertNull(validateShiftDraft(valid, editing = false))

    @Test
    fun `shift over hard cap is rejected`() {
        assertEquals(
            "Shift duration cannot exceed 10 hours.",
            validateShiftDraft(valid.copy(endTime = "2026-07-27T20:00"), editing = false),
        )
    }

    @Test
    fun `actual hours over hard cap is rejected`() {
        assertEquals(
            "Actual hours must be between 0 and 10.",
            validateShiftDraft(valid.copy(actualHours = "10.5"), editing = true),
        )
    }
}
