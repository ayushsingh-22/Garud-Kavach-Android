package com.garudkavach.core.network.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalSerializationApi::class)
class AnalyticsContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun `analytics decodes backend camel case collections and service fields`() {
        val response = json.decodeFromString<AnalyticsResponse>(
            """{"topServices":[{"service":"Event Security","revenue":12500}],"pieChartData":[{"name":"Event Security","value":12500}],"monthlyRevenue":[{"month":"Jul 2026","revenue":12500,"growth":8.4}]}""",
        )

        assertEquals("Event Security", response.topServices.single().service)
        assertEquals(12_500.0, response.pieChartData.single().value, 0.0)
        assertEquals(8.4, response.monthlyRevenue.single().growth, 0.0)
    }
}
