package com.garudkavach.core.network.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalSerializationApi::class)
class QueryContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun `query response decodes mixed backend field names`() {
        val payload = """
            {
              "id": 42,
              "name": "Aarav Sharma",
              "email": "aarav@example.com",
              "phone": "9999999999",
              "service": "Event Security",
              "message": "Evening event",
              "submitted_at": "2026-07-27T08:30:00Z",
              "numGuards": "3",
              "durationType": "hours",
              "durationValue": "8",
              "cameraRequired": true,
              "vehicleRequired": false,
              "firstAid": true,
              "walkieTalkie": true,
              "bulletProof": false,
              "fireSafety": false,
              "status": "In Progress",
              "cost": 18500,
              "assignedGuards": [{"guardId": 7, "guardName": "Vikram"}]
            }
        """.trimIndent()

        val query = json.decodeFromString<BookingQuery>(payload)

        assertEquals(42, query.id)
        assertEquals("Event Security", query.serviceType)
        assertEquals("3", query.guardCount)
        assertEquals(QueryStatus.IN_PROGRESS, query.status)
        assertTrue(query.cameraRequired)
        assertEquals(7, query.assignedGuards.single().guardId)
    }

    @Test
    fun `status update encodes exact backend contract`() {
        val encoded = json.encodeToString(
            UpdateStatusRequest(queryId = 42, status = QueryStatus.IN_PROGRESS),
        )
        val body = json.parseToJsonElement(encoded).jsonObject

        assertEquals("42", body.getValue("id").jsonPrimitive.content)
        assertEquals("In Progress", body.getValue("status").jsonPrimitive.content)
        assertEquals(setOf("id", "status"), body.keys)
    }

    @Test
    fun `auto assign response decodes guard objects`() {
        val response = json.decodeFromString<AutoAssignResult>(
            """{"assignedGuards":[{"guardId":5,"guardName":"Meera","shiftId":91}],"message":"Assigned"}""",
        )

        assertEquals("Assigned", response.message)
        assertEquals(91, response.assignedGuards.single().shiftId)
    }
}
