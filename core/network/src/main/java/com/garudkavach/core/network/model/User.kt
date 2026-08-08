package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

/**
 * Mirrors the `role` CHECK constraint on the `users` table
 * (Garud-Kavach-Server migrations/001_initial_schema.sql) plus the guard persona,
 * which is being migrated onto the same JWT role claim (see backend §6.1 of the plan).
 */
@Serializable
enum class Role {
    @SerialName("superadmin") SUPERADMIN,
    @SerialName("manager") MANAGER,
    @SerialName("finance") FINANCE,
    @SerialName("hr") HR,
    @SerialName("customer") CUSTOMER,
    @SerialName("guard") GUARD;

    companion object {
        fun fromWire(value: String): Role? = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

@Serializable
data class UserDto(
    val id: Int,
    val name: String? = null,
    val email: String,
    val role: Role,
    val createdAt: String? = null,
)

@Serializable
data class CreateStaffRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String, // "manager" | "finance" | "hr"
)

@Serializable
data class UpdateStaffRequest(
    val name: String,
    val email: String,
    val password: String = "",
    val role: String,
)

@Serializable data class CreateStaffResponse(val id: Int)
