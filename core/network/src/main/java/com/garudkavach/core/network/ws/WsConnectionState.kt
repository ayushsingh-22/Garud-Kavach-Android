package com.garudkavach.core.network.ws

/** Connection lifecycle for [AdminSocketClient]/[GuardSocketClient], surfaced to UI for a status dot/banner. */
sealed interface WsConnectionState {
    data object Connecting : WsConnectionState
    data object Connected : WsConnectionState
    data class Reconnecting(val attempt: Int) : WsConnectionState
    data class Disconnected(val code: Int, val reason: String) : WsConnectionState
}
