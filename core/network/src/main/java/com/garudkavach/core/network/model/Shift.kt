package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ShiftStatus(val apiValue: String, val displayName: String) {
    @SerialName("scheduled") SCHEDULED("scheduled", "Scheduled"),
    @SerialName("in_progress") IN_PROGRESS("in_progress", "In progress"),
    @SerialName("completed") COMPLETED("completed", "Completed"),
    @SerialName("cancelled") CANCELLED("cancelled", "Cancelled"),
}

@Serializable
data class Shift(
    val id: Int,
    val guardId: Int,
    val guardName: String? = null,
    val queryId: Int? = null,
    val clientName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val actualHours: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val paidHours: Double = 0.0,
    val status: ShiftStatus,
)

@Serializable
data class CreateShiftRequest(
    val guardId: Int,
    val queryId: Int,
    val startTime: String,
    val endTime: String,
)

@Serializable
data class UpdateShiftRequest(
    val startTime: String,
    val endTime: String,
    val actualHours: Double,
    val status: ShiftStatus,
)
