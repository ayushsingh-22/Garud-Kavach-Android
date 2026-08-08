package com.garudkavach.core.network.ws

import com.garudkavach.core.network.model.GuardLocation

/** Decoded `/ws/admin` push, per IMPLEMENTATION_PLAN.md §4.3. */
sealed interface AdminSocketEvent {
    data class GuardList(val guards: List<GuardLocation>) : AdminSocketEvent
    data class GuardUpdate(val guard: GuardLocation) : AdminSocketEvent
    data class GuardDisconnect(val guardId: Int, val guardName: String) : AdminSocketEvent
    data class IncidentAlert(
        val guardId: Int,
        val guardName: String,
        val severity: String,
        val lat: Double?,
        val lng: Double?,
        val timestamp: String,
    ) : AdminSocketEvent
}
