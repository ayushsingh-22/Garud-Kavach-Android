package com.garudkavach.core.network.ws

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies decoding of the Go server's actual `/ws/admin` wire format (handlers/websocket.go). */
class AdminSocketEventParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `guard_list decodes snapshot array`() {
        val text = """
            {"type":"guard_list","guards":[
                {"type":"guard_update","guardId":7,"guardName":"Ravi","lat":12.9,"lng":77.6,"clockedIn":true,"timestamp":"2026-07-28T10:00:00Z"}
            ]}
        """.trimIndent()

        val event = parseAdminSocketEvent(json, text)

        assertTrue(event is AdminSocketEvent.GuardList)
        val guards = (event as AdminSocketEvent.GuardList).guards
        assertEquals(1, guards.size)
        assertEquals(7, guards[0].guardId)
        assertEquals("Ravi", guards[0].guardName)
        assertTrue(guards[0].clockedIn)
    }

    @Test
    fun `guard_update decodes flat message`() {
        val text = """{"type":"guard_update","guardId":3,"guardName":"Asha","lat":1.0,"lng":2.0,"clockedIn":true,"inGeofence":false,"timestamp":"t"}"""

        val event = parseAdminSocketEvent(json, text) as AdminSocketEvent.GuardUpdate

        assertEquals(3, event.guard.guardId)
        assertEquals(false, event.guard.inGeofence)
    }

    @Test
    fun `guard_update with sos severity is preserved`() {
        val text = """{"type":"guard_update","guardId":9,"guardName":"Vikram","lat":1.0,"lng":2.0,"severity":"sos","timestamp":"t"}"""

        val event = parseAdminSocketEvent(json, text) as AdminSocketEvent.GuardUpdate

        assertEquals("sos", event.guard.severity)
    }

    @Test
    fun `guard_disconnect decodes guard id and name`() {
        val text = """{"type":"guard_disconnect","guardId":5,"guardName":"Meera","timestamp":"t"}"""

        val event = parseAdminSocketEvent(json, text) as AdminSocketEvent.GuardDisconnect

        assertEquals(5, event.guardId)
        assertEquals("Meera", event.guardName)
    }

    @Test
    fun `incident decodes severity and location`() {
        val text = """{"type":"incident","guardId":2,"guardName":"Deepak","severity":"high","lat":10.0,"lng":20.0,"timestamp":"t"}"""

        val event = parseAdminSocketEvent(json, text) as AdminSocketEvent.IncidentAlert

        assertEquals(2, event.guardId)
        assertEquals("high", event.severity)
        assertEquals(10.0, event.lat)
    }

    @Test
    fun `unknown type returns null`() {
        assertNull(parseAdminSocketEvent(json, """{"type":"something_else"}"""))
    }

    @Test
    fun `malformed json returns null instead of throwing`() {
        assertNull(parseAdminSocketEvent(json, "not json at all"))
    }
}
