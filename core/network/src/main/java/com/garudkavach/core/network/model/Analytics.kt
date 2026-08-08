@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonNames

@Serializable
data class AnalyticsResponse(
    @JsonNames("topServices") @SerialName("topServices") val topServices: List<TopService> = emptyList(),
    @JsonNames("pieChartData") @SerialName("pieChartData") val pieChartData: List<ServiceRevenue> = emptyList(),
    @JsonNames("monthlyRevenue") @SerialName("monthlyRevenue") val monthlyRevenue: List<MonthlyRevenue> = emptyList(),
)

@Serializable
data class TopService(
    val service: String,
    val revenue: Double,
)

@Serializable
data class ServiceRevenue(val name: String, val value: Double)

@Serializable
data class MonthlyRevenue(
    val month: String,
    val revenue: Double,
    val growth: Double = 0.0,
)
