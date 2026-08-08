package com.garudkavach.shared.tracking.duty

import com.garudkavach.core.auth.di.ApplicationScope
import com.garudkavach.core.network.ws.GuardSocketClient
import com.garudkavach.shared.tracking.location.GeoPoint
import com.garudkavach.shared.tracking.location.LocationTracker
import com.garudkavach.shared.tracking.service.TrackingServiceController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for the guard's on/off-duty + SOS state, shared between the Guard
 * Home UI and [com.garudkavach.shared.tracking.service.GuardTrackingService] (both live in the
 * same process, so a Hilt singleton is simpler and just as correct as service binding here).
 */
@Singleton
class GuardDutyController @Inject constructor(
    private val guardSocketClient: GuardSocketClient,
    private val locationTracker: LocationTracker,
    private val trackingServiceController: TrackingServiceController,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    private val _status = MutableStateFlow(GuardDutyStatus())
    val status: StateFlow<GuardDutyStatus> = _status.asStateFlow()

    private var sosTimerJob: Job? = null

    init {
        guardSocketClient.connectionState
            .onEach { state -> _status.update { it.copy(connectionState = state) } }
            .launchIn(appScope)
    }

    /** Called by the UI on Clock In. Requires a location fix — the server persists it as the shift start point. */
    suspend fun clockIn(): Boolean {
        val location = locationTracker.getCurrentLocation()
        if (location == null) {
            _status.update { it.copy(actionError = "Couldn't get your location. Enable GPS and try again.") }
            return false
        }
        guardSocketClient.connect(appScope)
        guardSocketClient.sendClockIn(location.lat, location.lng)
        trackingServiceController.start()
        _status.update { it.copy(isOnDuty = true, lastLocation = location, actionError = null) }
        return true
    }

    suspend fun clockOut() {
        val location = locationTracker.getCurrentLocation() ?: _status.value.lastLocation
        if (location != null) guardSocketClient.sendClockOut(location.lat, location.lng)
        trackingServiceController.stop()
        guardSocketClient.disconnect()
        _status.update { it.copy(isOnDuty = false, lastLocation = location) }
    }

    /** Called by [com.garudkavach.shared.tracking.service.GuardTrackingService] on each fused location tick. */
    fun onLocationUpdate(point: GeoPoint) {
        guardSocketClient.sendLocation(point.lat, point.lng)
        _status.update { it.copy(lastLocation = point) }
    }

    /** First SOS tap — arms a countdown; a second [confirmSos] within the window actually sends it. */
    fun armSos() {
        if (_status.value.sosState !is SosState.Idle) return
        sosTimerJob?.cancel()
        sosTimerJob = appScope.launch {
            for (remaining in SOS_ARM_WINDOW_SECONDS downTo 1) {
                _status.update { it.copy(sosState = SosState.Armed(remaining)) }
                delay(1_000)
            }
            _status.update { it.copy(sosState = SosState.Idle) }
        }
    }

    fun cancelSos() {
        sosTimerJob?.cancel()
        _status.update { it.copy(sosState = SosState.Idle) }
    }

    /** Second tap while [SosState.Armed] — sends immediately regardless of seconds remaining. */
    suspend fun confirmSos() {
        if (_status.value.sosState !is SosState.Armed) return
        sosTimerJob?.cancel()
        _status.update { it.copy(sosState = SosState.Sending) }
        val location = locationTracker.getCurrentLocation() ?: _status.value.lastLocation
        if (location != null) {
            guardSocketClient.sendSos(location.lat, location.lng)
            _status.update { it.copy(sosState = SosState.Sent, lastLocation = location) }
        } else {
            _status.update { it.copy(sosState = SosState.Idle, actionError = "Couldn't get your location to send SOS.") }
        }
    }

    fun acknowledgeSosSent() {
        _status.update { it.copy(sosState = SosState.Idle) }
    }

    fun clearError() {
        _status.update { it.copy(actionError = null) }
    }
}
