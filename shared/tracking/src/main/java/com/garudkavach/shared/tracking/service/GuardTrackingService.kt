package com.garudkavach.shared.tracking.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.garudkavach.shared.tracking.R
import com.garudkavach.shared.tracking.duty.GuardDutyController
import com.garudkavach.shared.tracking.location.LocationTracker
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/**
 * Foreground service alive only while the guard is clocked in. Replaces the Guard PWA's 60s
 * `getCurrentPosition` poll with continuous fused updates that survive backgrounding
 * (IMPLEMENTATION_PLAN.md §9, §11) — starts/stops are owned by [GuardDutyController], never
 * called directly from UI.
 */
@AndroidEntryPoint
class GuardTrackingService : Service() {

    @Inject lateinit var locationTracker: LocationTracker
    @Inject lateinit var dutyController: GuardDutyController

    private var serviceJob: Job? = null
    private lateinit var serviceScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob())
        startForeground(NOTIFICATION_ID, buildNotification())
        serviceJob = locationTracker.locationUpdates()
            .onEach(dutyController::onLocationUpdate)
            .launchIn(serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "On-duty tracking", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "Shows while you're clocked in and your location is being shared."
                    },
                )
            }
        }

        val contentIntent = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("On duty")
            .setContentText("Your location is being shared while clocked in.")
            .setSmallIcon(R.drawable.ic_tracking_notification)
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "guard_tracking"
        private const val NOTIFICATION_ID = 4201
    }
}
