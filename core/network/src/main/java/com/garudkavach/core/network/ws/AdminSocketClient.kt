package com.garudkavach.core.network.ws

import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.di.ApiClient
import com.garudkavach.core.network.model.GuardLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * `/ws/admin` client for SuperAdmin/Manager — Guard Tracking live list + Live Map.
 * Server only pushes (`guard_list` on connect, then `guard_update`/`guard_disconnect`/
 * `incident`); nothing is ever sent up this socket.
 */
@Singleton
class AdminSocketClient @Inject constructor(
    @ApiClient okHttpClient: OkHttpClient,
    tokenManager: TokenManager,
    authApiProvider: Provider<AuthApi>,
) : SocketClientBase(okHttpClient, tokenManager, authApiProvider) {

    /** No naming-strategy — the server's WS payloads are camelCase, unlike the REST API. */
    private val wsJson = Json { ignoreUnknownKeys = true }

    private val _events = MutableSharedFlow<AdminSocketEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<AdminSocketEvent> = _events.asSharedFlow()

    /**
     * Guard Tracking and Live Map are separate destinations that each want this same live
     * connection. Reference-counted so the socket stays open as long as at least one of them
     * is on screen, and only actually disconnects once the last one goes away.
     */
    private var refCount = 0
    private val refLock = Any()

    fun acquire(scope: CoroutineScope) {
        synchronized(refLock) {
            refCount++
            if (refCount == 1) connect(scope)
        }
    }

    fun release() {
        synchronized(refLock) {
            refCount = (refCount - 1).coerceAtLeast(0)
            if (refCount == 0) disconnect()
        }
    }

    override fun path() = "ws/admin"

    override fun onMessage(text: String) {
        val event = parseAdminSocketEvent(wsJson, text) ?: return
        _events.tryEmit(event)
    }
}

/** Split out from [AdminSocketClient] so the wire-format parsing is unit-testable without a socket. */
internal fun parseAdminSocketEvent(json: Json, text: String): AdminSocketEvent? = try {
    val root = json.parseToJsonElement(text).jsonObject
    when (root["type"]?.jsonPrimitive?.content) {
        "guard_list" -> {
            val guards = root["guards"]
                ?.let { json.decodeFromJsonElement(ListSerializer(GuardLocation.serializer()), it) }
                ?: emptyList()
            AdminSocketEvent.GuardList(guards)
        }
        "guard_update" -> AdminSocketEvent.GuardUpdate(json.decodeFromString(GuardLocation.serializer(), text))
        "guard_disconnect" -> {
            val loc = json.decodeFromString(GuardLocation.serializer(), text)
            AdminSocketEvent.GuardDisconnect(loc.guardId, loc.guardName)
        }
        "incident" -> {
            val loc = json.decodeFromString(GuardLocation.serializer(), text)
            AdminSocketEvent.IncidentAlert(
                guardId = loc.guardId,
                guardName = loc.guardName,
                severity = loc.severity ?: "low",
                lat = loc.lat,
                lng = loc.lng,
                timestamp = loc.timestamp.orEmpty(),
            )
        }
        else -> null
    }
} catch (_: Exception) {
    null
}
