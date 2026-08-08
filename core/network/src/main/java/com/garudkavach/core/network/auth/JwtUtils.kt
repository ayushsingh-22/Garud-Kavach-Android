package com.garudkavach.core.network.auth

import android.util.Base64
import com.garudkavach.core.network.model.Role
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * Reads claims out of a JWT payload WITHOUT verifying the signature — verification happens
 * server-side on every request. This is only used client-side to drive UI routing
 * (which role's nav graph to show) and to avoid an extra `/api/check-login` round trip
 * immediately after login, where the access token's claims already contain the role.
 */
object JwtUtils {
    private val json = Json { ignoreUnknownKeys = true }

    data class Claims(val userId: String?, val role: Role?, val expiresAtSeconds: Long?)

    fun decode(token: String): Claims? {
        val parts = token.split(".")
        if (parts.size != 3) return null
        return try {
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val payload = json.parseToJsonElement(String(payloadBytes, Charsets.UTF_8)).jsonObject
            val userId = payload["user_id"]?.jsonPrimitive?.content ?: payload["sub"]?.jsonPrimitive?.content
            val roleRaw = payload["role"]?.jsonPrimitive?.content
            val exp = payload["exp"]?.jsonPrimitive?.content?.toLongOrNull()
            Claims(userId = userId, role = roleRaw?.let(Role::fromWire), expiresAtSeconds = exp)
        } catch (e: Exception) {
            null
        }
    }
}
