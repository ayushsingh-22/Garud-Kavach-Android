package com.garudkavach.core.network.ws

import kotlinx.serialization.Serializable

/**
 * Mirrors the Go server's `IncomingMsg` struct (handlers/websocket.go) sent over `/ws/guard`.
 * `guardId`/`timestamp` are set server-side from the JWT/receive-time, but the struct still
 * accepts them — left null here since the server ignores/overwrites both.
 */
@Serializable
internal data class WsIncomingMsg(
    val type: String, // "location" | "clockin" | "clockout" | "sos"
    val lat: Double,
    val lng: Double,
)
