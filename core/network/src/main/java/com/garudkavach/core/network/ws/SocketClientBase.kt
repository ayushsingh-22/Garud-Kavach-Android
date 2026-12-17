package com.garudkavach.core.network.ws

import com.garudkavach.core.network.BuildConfig
import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.model.RefreshRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import javax.inject.Provider

/**
 * Shared reconnect/backoff state machine for [AdminSocketClient] and [GuardSocketClient].
 * Policy per IMPLEMENTATION_PLAN.md §4.3/§9: 5s backoff on any close code except 4003
 * (forbidden — no retry); on 4001 (auth expired) attempt one silent token refresh first.
 */
abstract class SocketClientBase(
    baseOkHttpClient: OkHttpClient,
    private val tokenManager: TokenManager,
    private val authApiProvider: Provider<AuthApi>,
) {
    /** No read timeout (server pings every 45s per handlers/websocket.go's writePump). */
    private val wsClient = baseOkHttpClient.newBuilder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    private val _connectionState =
        MutableStateFlow<WsConnectionState>(WsConnectionState.Disconnected(0, "not connected"))
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private var webSocket: WebSocket? = null
    private var scope: CoroutineScope? = null
    private var reconnectJob: Job? = null
    private var demoJob: Job? = null
    private var shouldReconnect = false
    private var reconnectAttempt = 0

    protected abstract fun path(): String
    protected abstract fun onMessage(text: String)
    protected open fun onConnected() = Unit

    /**
     * Demo mode (see [DemoMode]): runs instead of opening a real socket, for as long as the
     * "connection" is up. Subclasses simulate their server pushes here; default does nothing.
     */
    protected open suspend fun runDemo() = Unit

    /** Starts (or restarts) the connection; safe to call again after [disconnect]. */
    fun connect(scope: CoroutineScope) {
        this.scope = scope
        shouldReconnect = true
        reconnectAttempt = 0
        openSocket()
    }

    fun disconnect() {
        shouldReconnect = false
        reconnectJob?.cancel()
        demoJob?.cancel()
        demoJob = null
        webSocket?.close(1000, "client_disconnect")
        webSocket = null
        _connectionState.value = WsConnectionState.Disconnected(1000, "client_disconnect")
    }

    protected fun send(text: String): Boolean = webSocket?.send(text) ?: false

    private fun openSocket() {
        val token = tokenManager.accessToken
        if (DemoMode.isDemoToken(token)) {
            _connectionState.value = WsConnectionState.Connected
            demoJob?.cancel()
            demoJob = scope?.launch { runDemo() }
            return
        }
        _connectionState.value =
            if (reconnectAttempt == 0) WsConnectionState.Connecting else WsConnectionState.Reconnecting(reconnectAttempt)

        val requestBuilder = Request.Builder().url(wsBaseUrl() + path())
        if (token != null) requestBuilder.header("Authorization", "Bearer $token")

        webSocket = wsClient.newWebSocket(requestBuilder.build(), listener)
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            reconnectAttempt = 0
            _connectionState.value = WsConnectionState.Connected
            onConnected()
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            this@SocketClientBase.onMessage(text)
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(code, reason)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            handleDisconnect(code, reason)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            handleDisconnect(response?.code ?: 0, t.message ?: "connection failure")
        }
    }

    private fun handleDisconnect(code: Int, reason: String) {
        webSocket = null
        _connectionState.value = WsConnectionState.Disconnected(code, reason)
        if (!shouldReconnect || code == 4003) return

        val currentScope = scope ?: return
        reconnectJob?.cancel()
        reconnectJob = currentScope.launch {
            if (code == 4001) refreshTokenSilently()
            reconnectAttempt++
            delay(5_000)
            if (shouldReconnect) openSocket()
        }
    }

    /**
     * Best-effort silent refresh before reconnecting after a 4001. If this fails, [openSocket]
     * still runs and will simply 4001 again — full session teardown is owned by
     * [com.garudkavach.core.network.interceptor.AuthAuthenticator] via the REST path, not here.
     */
    private suspend fun refreshTokenSilently() {
        val refreshToken = tokenManager.refreshToken ?: return
        try {
            val newTokens = authApiProvider.get().refresh(RefreshRequest(refreshToken))
            tokenManager.saveAccessToken(newTokens.accessToken)
        } catch (_: Exception) {
            // Swallow — see kdoc above.
        }
    }

    private fun wsBaseUrl(): String = when {
        BuildConfig.API_BASE_URL.startsWith("https://") -> "wss://" + BuildConfig.API_BASE_URL.removePrefix("https://")
        BuildConfig.API_BASE_URL.startsWith("http://") -> "ws://" + BuildConfig.API_BASE_URL.removePrefix("http://")
        else -> BuildConfig.API_BASE_URL
    }
}
