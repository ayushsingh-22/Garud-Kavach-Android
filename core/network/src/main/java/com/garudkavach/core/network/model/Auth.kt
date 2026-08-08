package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

/**
 * NOTE: field names here follow the kotlinx.serialization JsonNamingStrategy.SnakeCase
 * configuration set up in NetworkModule (camelCase Kotlin <-> snake_case JSON), matching
 * Garud-Kavach-Server's Go json tags. Verify exact tag names against the server during
 * Phase 1 integration testing and adjust with @SerialName where they diverge.
 */
@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class TokenPair(
    val accessToken: String,
    val refreshToken: String,
)

@Serializable
data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
    // Current LoginHandler returns the token pair and message only. Keep this
    // optional for compatibility if a deployed backend also embeds the user.
    val user: UserDto? = null,
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
)

@Serializable
data class SignupRequest(
    val name: String,
    val email: String,
    val password: String,
    val accountType: String, // "customer" | "admin"
    val securityCode: String? = null, // required when accountType == "admin"
    val adminRole: String? = null,    // "manager" | "hr" | "finance" — required when accountType == "admin"
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val phone: String? = null,
)

@Serializable
data class SignupResponse(
    val id: String,
    val email: String,
)

@Serializable
data class PasswordUpdateRequest(
    val currentPassword: String,
    val newPassword: String,
)
