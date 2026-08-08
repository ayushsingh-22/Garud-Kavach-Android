package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

/** Backend addition, see IMPLEMENTATION_PLAN.md §6.2 — `POST /api/devices/register`. */
@Serializable
data class DeviceTokenRegistration(
    val fcmToken: String,
    val platform: String = "android",
)
