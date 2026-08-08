package com.garudkavach.core.network.ws

import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.di.ApiClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * `/ws/guard` client — send-only (clock in/out, location pings, SOS). The server never pushes
 * anything back down this socket (see handlers/websocket.go's `GuardClient.readPump`), so there
 * is no incoming-event flow here, only [connectionState] from [SocketClientBase].
 */
@Singleton
class GuardSocketClient @Inject constructor(
    @ApiClient okHttpClient: OkHttpClient,
    tokenManager: TokenManager,
    authApiProvider: Provider<AuthApi>,
) : SocketClientBase(okHttpClient, tokenManager, authApiProvider) {

    private val wsJson = Json { ignoreUnknownKeys = true }

    override fun path() = "ws/guard"

    override fun onMessage(text: String) = Unit

    fun sendClockIn(lat: Double, lng: Double) = sendLocationMessage("clockin", lat, lng)
    fun sendClockOut(lat: Double, lng: Double) = sendLocationMessage("clockout", lat, lng)
    fun sendLocation(lat: Double, lng: Double) = sendLocationMessage("location", lat, lng)
    fun sendSos(lat: Double, lng: Double) = sendLocationMessage("sos", lat, lng)

    private fun sendLocationMessage(type: String, lat: Double, lng: Double): Boolean =
        send(wsJson.encodeToString(WsIncomingMsg.serializer(), WsIncomingMsg(type = type, lat = lat, lng = lng)))
}
