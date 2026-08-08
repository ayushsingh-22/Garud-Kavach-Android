package com.garudkavach.feature.customer.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookingRulesTest {
    @Test
    fun `estimate matches web formula with service fee addons and GST`() {
        val draft = BookingDraft(
            guardCount = "3",
            cameraRequired = true,
            vehicleRequired = true,
            firstAid = true,
            walkieTalkie = true,
            bulletProof = true,
            fireSafety = true,
        )

        assertEquals(12_272, estimateBookingCost(draft))
    }

    @Test
    fun `minimum booking uses one guard and service fee`() {
        assertEquals(2_360, estimateBookingCost(BookingDraft(guardCount = "0")))
    }

    @Test
    fun `booking body preserves backend camel case keys`() {
        val body = bookingJson(
            BookingDraft(
                name = "Asha",
                email = "ASHA@EXAMPLE.COM",
                service = "Event Security",
                guardCount = "2",
                durationValue = "8",
                cameraRequired = true,
            ),
        )

        assertTrue("numGuards" in body)
        assertTrue("cameraRequired" in body)
        assertTrue("num_guards" !in body)
        assertEquals("asha@example.com", body.getValue("email").toString().trim('"'))
    }

    @Test
    fun `valid booking passes and invalid duration is rejected`() {
        val valid = BookingDraft(name = "Asha", service = "Event Security", durationValue = "4")
        assertNull(validateBooking(valid))
        assertEquals("Enter a valid duration.", validateBooking(valid.copy(durationValue = "0")))
    }
}
