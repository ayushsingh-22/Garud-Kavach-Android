package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Matches the Go server's lowercase `severity` string column (handlers/websocket.go). */
@Serializable
enum class IncidentSeverity {
    @SerialName("low") LOW,
    @SerialName("medium") MEDIUM,
    @SerialName("high") HIGH,
    @SerialName("sos") SOS,
}

/**
 * Matches `handlers/websocket.go`'s `GetIncidents` response shape exactly — `guardId`/`lat`/`lng`
 * are nullable there. Its JSON tags are camelCase, but this model goes through NetworkModule's
 * shared `Json` (`JsonNamingStrategy.SnakeCase`), so every multi-word field needs an explicit
 * `@SerialName` — otherwise required fields (e.g. `createdAt`) never get populated and decoding
 * throws `MissingFieldException`, which surfaces as a generic "Something went wrong" error.
 */
@Serializable
data class Incident(
    val id: Int,
    @SerialName("guardId") val guardId: Int? = null,
    @SerialName("guardName") val guardName: String? = null,
    val title: String,
    val description: String? = null,
    @SerialName("photoUrl") val photoUrl: String? = null,
    val severity: IncidentSeverity,
    val lat: Double? = null,
    val lng: Double? = null,
    @SerialName("createdAt") val createdAt: String,
)

/**
 * `POST /api/guard/incidents` only echoes back `{"id": .., "ok": true}` (see
 * `GuardCreateIncident` in handlers/websocket.go) — it does NOT return a full [Incident].
 */
@Serializable
data class IncidentCreateResponse(val id: Int, val ok: Boolean = true)
