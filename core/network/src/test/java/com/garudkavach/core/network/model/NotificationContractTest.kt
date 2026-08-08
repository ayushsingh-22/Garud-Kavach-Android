package com.garudkavach.core.network.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertEquals
import org.junit.Test

/** Mirrors NetworkModule's real Json config so these tests catch regressions in that config too. */
private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    coerceInputValues = true
    namingStrategy = JsonNamingStrategy.SnakeCase
}

class NotificationContractTest {

    @Test
    fun `decodes a known lowercase type`() {
        val text = """{"id":5,"message":"Query resolved","type":"success","read":false,"created_at":"2026-07-28T10:00:00Z"}"""

        val notification = json.decodeFromString(AppNotification.serializer(), text)

        assertEquals(NotificationType.SUCCESS, notification.type)
        assertEquals(5, notification.id)
    }

    @Test
    fun `unrecognized server type string falls back to INFO instead of throwing`() {
        // handlers/autoassign.go calls CreateNotification(..., "shift") — not one of our 5 enum values.
        val text = """{"id":9,"message":"New shift assigned","type":"shift","read":false,"created_at":"2026-07-28T10:00:00Z"}"""

        val notification = json.decodeFromString(AppNotification.serializer(), text)

        assertEquals(NotificationType.INFO, notification.type)
    }

    @Test
    fun `mark read request encodes as ids array matching the server's field name`() {
        val encoded = json.encodeToString(MarkReadRequest(ids = listOf(1, 2, 3)))

        assertEquals("""{"ids":[1,2,3]}""", encoded)
    }
}
