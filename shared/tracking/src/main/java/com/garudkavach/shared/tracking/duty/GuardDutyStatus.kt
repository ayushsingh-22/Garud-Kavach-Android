package com.garudkavach.shared.tracking.duty

import com.garudkavach.core.network.ws.WsConnectionState
import com.garudkavach.shared.tracking.location.GeoPoint

data class GuardDutyStatus(
    val isOnDuty: Boolean = false,
    val lastLocation: GeoPoint? = null,
    val sosState: SosState = SosState.Idle,
    val connectionState: WsConnectionState = WsConnectionState.Disconnected(0, "not connected"),
    /** Set when clock-in/out couldn't get a location fix or the socket failed to send. */
    val actionError: String? = null,
)
