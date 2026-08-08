package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class AuditLogEntry(
    val id: Int,
    val userId: Int? = null,
    val action: String,
    val target: String,
    val details: JsonElement? = null,
    val createdAt: String,
    val userName: String? = null,
    val userEmail: String? = null,
)
