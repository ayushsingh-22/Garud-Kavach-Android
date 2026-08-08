package com.garudkavach.feature.superadmin.staff

import com.garudkavach.core.network.model.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StaffValidationTest {
    @Test
    fun `valid staff account passes`() {
        assertNull(validateStaff(StaffDraft("Admin", "admin@example.com", "password123", Role.MANAGER), editing = false))
    }

    @Test
    fun `short create password is rejected`() {
        assertEquals(
            "Password must be at least 8 characters.",
            validateStaff(StaffDraft("Admin", "admin@example.com", "short", Role.HR), editing = false),
        )
    }

    @Test
    fun `editing allows unchanged password`() {
        assertNull(validateStaff(StaffDraft("Admin", "admin@example.com", "", Role.FINANCE), editing = true))
    }
}
