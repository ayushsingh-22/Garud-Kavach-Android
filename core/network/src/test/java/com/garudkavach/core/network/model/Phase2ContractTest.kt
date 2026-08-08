package com.garudkavach.core.network.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalSerializationApi::class)
class Phase2ContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun `customer profile matches joined backend response`() {
        val profile = json.decodeFromString<CustomerProfile>(
            """{"id":9,"name":"Asha","email":"asha@example.com","phone":null,"company":"GK","address":"Pune"}""",
        )
        assertEquals(9, profile.id)
        assertEquals("asha@example.com", profile.email)
        assertEquals("GK", profile.company)
    }

    @Test
    fun `booking submission response matches add query endpoint`() {
        val response = json.decodeFromString<BookingSubmissionResponse>(
            """{"message":"Query submitted successfully","id":73}""",
        )
        assertEquals(73, response.id)
    }

    @Test
    fun `guard shift decodes nullable joins and lowercase status`() {
        val shift = json.decodeFromString<Shift>(
            """{"id":3,"guard_id":2,"guard_name":"Vikram","query_id":7,"client_name":"Acme","start_time":"2026-07-27T09:00:00Z","end_time":"2026-07-27T17:00:00Z","actual_hours":8,"overtime_hours":0,"paid_hours":8,"status":"scheduled"}""",
        )
        assertEquals(ShiftStatus.SCHEDULED, shift.status)
        assertEquals("Acme", shift.clientName)
        assertEquals(8.0, shift.actualHours, 0.0)
    }

    @Test
    fun `finance overview and payroll match backend snake case`() {
        val overview = json.decodeFromString<FinanceOverview>(
            """{"current_month":"2026-07","revenue":10000,"expenses":2500,"profit":7500,"trends":[],"trend_months":6,"recent_transactions":[],"category_breakdown":[],"cat_scope":"month","outstanding_amount":500,"outstanding_count":1,"total_collected":9500}""",
        )
        val payroll = json.decodeFromString<Payroll>(
            """{"id":12,"guard_id":3,"guard_name":"Vikram","month":"2026-07","total_hours":160,"overtime_hours":8,"paid_hours":160,"rate_per_hour":250,"total_pay":42000,"status":"finalized","shifts":[]}""",
        )
        assertEquals(7_500.0, overview.profit, 0.0)
        assertEquals(42_000.0, payroll.totalPay, 0.0)
    }

    @Test
    fun `staff role and audit details decode backend values`() {
        val user = json.decodeFromString<UserDto>(
            """{"id":4,"name":"Manager","email":"manager@example.com","role":"manager","created_at":"2026-07-20T10:00:00Z"}""",
        )
        val audit = json.decodeFromString<AuditLogEntry>(
            """{"id":8,"user_id":4,"action":"update_query","target":"query:7","details":{"status":"Resolved"},"created_at":"2026-07-27T10:00:00Z","user_name":"Manager","user_email":"manager@example.com"}""",
        )
        assertEquals(Role.MANAGER, user.role)
        assertNotNull(audit.details)
        assertEquals(4, audit.userId)
    }

    @Test
    fun `expense request encodes expense date for backend`() {
        val body = json.parseToJsonElement(
            json.encodeToString(ExpenseRequest("Travel", "Fuel", 1200.0, "2026-07-27")),
        ).jsonObject
        assertTrue("expense_date" in body)
        assertEquals(setOf("category", "description", "amount", "expense_date"), body.keys)
    }
}
