package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Mirrors the Go server's `OutgoingMsg` struct (handlers/websocket.go) — used both for the
 * `GET /api/guards/live` REST snapshot and every `/ws/admin` push (`guard_update`,
 * `guard_disconnect`, entries inside `guard_list`). That struct's JSON tags are camelCase
 * (not the snake_case the rest of the REST API uses). The REST call goes through
 * `NetworkModule`'s shared `Json`, which has `JsonNamingStrategy.SnakeCase` applied — every
 * field below needs an explicit `@SerialName` to escape that strategy, otherwise required
 * fields like `guardId` never get populated (the strategy expects `guard_id`) and decoding
 * throws `MissingFieldException`, which `SafeApiCall` then reports as a generic error.
 */
@Serializable
data class GuardLocation(
    @SerialName("guardId") val guardId: Int,
    @SerialName("guardName") val guardName: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    @SerialName("clockedIn") val clockedIn: Boolean = false,
    val severity: String? = null, // "sos" | null (also carries other incident severities on `incident` events)
    val timestamp: String? = null,
    @SerialName("inGeofence") val inGeofence: Boolean? = null,
)
