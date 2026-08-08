package com.garudkavach.shared.guards.data

import com.garudkavach.core.network.model.GuardStatus
import java.time.LocalDate
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardDraftTest {
    private val today = LocalDate.of(2026, 7, 27)

    @Test
    fun `valid draft passes validation`() {
        val errors = validateGuardDraft(
            validDraft(),
            GuardPhoto("guard.jpg", "image/jpeg", byteArrayOf(1, 2, 3)),
            today,
        )

        assertTrue(errors.isValid)
        assertNull(errors.firstMessage)
    }

    @Test
    fun `invalid form reports all backend boundary errors`() {
        val errors = validateGuardDraft(
            GuardDraft(
                name = " ",
                phone = "no digits",
                email = "wrong@",
                licenseExpiry = "2026-07-27",
                hourlyRate = "-1",
            ),
            GuardPhoto("guard.txt", "text/plain", byteArrayOf(1)),
            today,
        )

        assertFalse(errors.isValid)
        assertEquals("Guard name is required.", errors.name)
        assertEquals("Phone number must contain digits.", errors.phone)
        assertEquals("Enter a valid email address.", errors.email)
        assertEquals("License expiry must be a future date.", errors.licenseExpiry)
        assertEquals("Hourly rate cannot be negative.", errors.hourlyRate)
        assertEquals("Select an image file.", errors.photo)
    }

    @Test
    fun `multipart fields use exact backend names and normalized values`() {
        val fields = validDraft().copy(status = GuardStatus.ON_LEAVE, hourlyRate = "250.00").toParts()

        assertEquals(
            setOf("name", "phone", "email", "address", "license_no", "license_expiry", "status", "hourly_rate"),
            fields.keys,
        )
        assertEquals("on_leave", fields.getValue("status").readText())
        assertEquals("250.0", fields.getValue("hourly_rate").readText())
        assertEquals("LIC-101", fields.getValue("license_no").readText())
    }

    private fun validDraft() = GuardDraft(
        name = "Anaya Singh",
        phone = "+91 99999 99999",
        email = "anaya@example.com",
        address = "Pune",
        licenseNo = "LIC-101",
        licenseExpiry = "2027-07-27",
        status = GuardStatus.ACTIVE,
        hourlyRate = "250",
    )
}

private fun okhttp3.RequestBody.readText(): String {
    val buffer = Buffer()
    writeTo(buffer)
    return buffer.readUtf8()
}
