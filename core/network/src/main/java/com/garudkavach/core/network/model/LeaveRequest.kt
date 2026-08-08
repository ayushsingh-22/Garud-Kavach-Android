package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class LeaveRequest(
    val id: Int,
    val guardId: Int,
    val guardName: String? = null,
    val startDate: String,
    val endDate: String,
    val reason: String? = null,
    val status: String,
    val reviewedBy: Int? = null,
    val createdAt: String,
)

@Serializable
data class LeaveStatusRequest(val status: String)
