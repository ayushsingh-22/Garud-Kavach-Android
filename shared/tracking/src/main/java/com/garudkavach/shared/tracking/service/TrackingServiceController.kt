package com.garudkavach.shared.tracking.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Starts/stops [GuardTrackingService] — kept separate from [GuardDutyController] so the duty state machine doesn't touch `Context` directly. */
@Singleton
class TrackingServiceController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun start() {
        ContextCompat.startForegroundService(context, Intent(context, GuardTrackingService::class.java))
    }

    fun stop() {
        context.stopService(Intent(context, GuardTrackingService::class.java))
    }
}
