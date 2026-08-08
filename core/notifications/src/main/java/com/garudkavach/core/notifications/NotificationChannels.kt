package com.garudkavach.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService

/**
 * Channel IDs shared between this module's (future) FCM handler and any locally-posted
 * notification (e.g. [com.garudkavach.shared.tracking.service.GuardTrackingService] creates its
 * own "guard_tracking" channel directly since it can run without this module's push wiring).
 */
object NotificationChannels {
    const val ALERTS = "gk_alerts" // SOS, incident escalation, license-expiry — high importance
    const val ASSIGNMENTS = "gk_assignments" // shift assignment, query status changes — default importance
    const val GENERAL = "gk_general" // notification bell / everything else — low importance

    /** Safe to call multiple times and on every app start — [NotificationManager] no-ops if a channel already exists. */
    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService<NotificationManager>() ?: return

        manager.createNotificationChannel(
            NotificationChannel(ALERTS, "Alerts & SOS", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Emergency SOS, incident escalations, and license-expiry warnings."
                enableVibration(true)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(ASSIGNMENTS, "Assignments & Shifts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Shift assignments and booking/query status changes."
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(GENERAL, "General", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Everything else shown in the notification bell."
            },
        )
    }
}
