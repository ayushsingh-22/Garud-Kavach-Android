package com.garudkavach.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * `notifications.type` is a free-form Go string column (helpers/notify.go's `CreateNotification`
 * accepts any caller-supplied value — "shift", "info", "warning", "success", "error", "sos" have
 * all been observed). [AppNotification.type] defaults to [INFO] and `NetworkModule`'s
 * `coerceInputValues = true` maps any value not listed here to that default instead of throwing
 * and breaking the whole notification list.
 */
@Serializable
enum class NotificationType {
    @SerialName("info") INFO,
    @SerialName("warning") WARNING,
    @SerialName("success") SUCCESS,
    @SerialName("error") ERROR,
    @SerialName("sos") SOS,
}

@Serializable
data class AppNotification(
    val id: Int,
    val message: String,
    val type: NotificationType = NotificationType.INFO,
    val read: Boolean,
    val createdAt: String,
)

/** Matches `handlers/notifications.go`'s `MarkNotificationsRead` — field is `ids`, not `notification_ids`. */
@Serializable
data class MarkReadRequest(
    val ids: List<Int>,
)
