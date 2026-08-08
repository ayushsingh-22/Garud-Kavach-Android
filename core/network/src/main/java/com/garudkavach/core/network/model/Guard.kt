package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class GuardStatus(val apiValue: String, val displayName: String) {
    @SerialName("active")
    ACTIVE("active", "Active"),

    @SerialName("inactive")
    INACTIVE("inactive", "Inactive"),

    @SerialName("on_leave")
    ON_LEAVE("on_leave", "On leave"),
}

/** Response returned by the guard-management endpoints. */
@Serializable
data class Guard(
    val id: Int,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val licenseNo: String? = null,
    val licenseExpiry: String? = null,
    val status: GuardStatus,
    val hourlyRate: Double = 0.0,
    val photoUrl: String? = null,
    val assignedQueryId: Int? = null,
    val assignedAt: String? = null,
    val createdAt: String? = null,
)
