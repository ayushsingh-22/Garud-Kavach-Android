package com.garudkavach.feature.guard.presentation

import com.garudkavach.core.network.model.IncidentSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentModelsTest {

    @Test
    fun `blank title is rejected`() {
        val errors = validateIncidentDraft(IncidentDraft(title = "   "))

        assertEquals("A short title is required.", errors.title)
        assertTrue(!errors.isValid)
    }

    @Test
    fun `title over 150 chars is rejected`() {
        val errors = validateIncidentDraft(IncidentDraft(title = "a".repeat(151)))

        assertEquals("Title must be 150 characters or fewer.", errors.title)
    }

    @Test
    fun `valid draft passes`() {
        val errors = validateIncidentDraft(IncidentDraft(title = "Suspicious vehicle at gate"))

        assertNull(errors.title)
        assertTrue(errors.isValid)
    }

    @Test
    fun `severity api values match server's lowercase strings`() {
        assertEquals("low", IncidentSeverity.LOW.apiValue())
        assertEquals("medium", IncidentSeverity.MEDIUM.apiValue())
        assertEquals("high", IncidentSeverity.HIGH.apiValue())
        assertEquals("sos", IncidentSeverity.SOS.apiValue())
    }
}
