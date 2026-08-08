package com.garudkavach.core.notifications

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.CommonApi
import com.garudkavach.core.network.model.DeviceTokenRegistration
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps `POST /api/devices/register`. Deliberately independent of Firebase — call
 * [registerToken] with whatever FCM token a future `GkFirebaseMessagingService` obtains
 * (`onNewToken`, or `FirebaseMessaging.getInstance().token` right after login) once that half
 * of Phase 3 lands (see core/notifications/build.gradle.kts for why it isn't wired yet).
 */
@Singleton
class DeviceTokenRegistrar @Inject constructor(
    private val api: CommonApi,
    private val dispatchers: DispatcherProvider,
) {
    suspend fun registerToken(fcmToken: String, platform: String = "android"): AppResult<Unit> =
        safeApiCall(dispatchers) { api.registerDevice(DeviceTokenRegistration(fcmToken, platform)) }
}
