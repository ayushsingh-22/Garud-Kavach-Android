package com.garudkavach.core.network.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalSerializationApi::class)
class GuardContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun `guard response decodes backend nullable and assignment fields`() {
        val guard = json.decodeFromString<Guard>(
            """
            {
              "id": 17,
              "name": "Anaya Singh",
              "phone": null,
              "email": "anaya@example.com",
              "address": null,
              "license_no": "LIC-17",
              "license_expiry": "2027-08-10T00:00:00Z",
              "status": "on_leave",
              "hourly_rate": 275.5,
              "photo_url": null,
              "assigned_query_id": 81,
              "assigned_at": "2026-07-25T12:00:00Z",
              "created_at": "2026-01-01T09:00:00Z"
            }
            """.trimIndent(),
        )

        assertEquals(17, guard.id)
        assertEquals(GuardStatus.ON_LEAVE, guard.status)
        assertEquals(81, guard.assignedQueryId)
        assertEquals(275.5, guard.hourlyRate, 0.0)
        assertNull(guard.phone)
    }

    @Test
    fun `guard status encodes lowercase backend value`() {
        assertEquals("\"active\"", json.encodeToString(GuardStatus.ACTIVE))
        assertEquals("\"on_leave\"", json.encodeToString(GuardStatus.ON_LEAVE))
    }
}
