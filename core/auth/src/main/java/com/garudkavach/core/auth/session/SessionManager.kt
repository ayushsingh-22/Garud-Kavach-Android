package com.garudkavach.core.auth.session

import com.garudkavach.core.auth.di.ApplicationScope
import com.garudkavach.core.network.auth.TokenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide session observable. `app/navigation/RootNavGraph` collects [sessionState] and
 * swaps its attached nav graph whenever the role changes (login, logout, or a forced
 * logout from [com.garudkavach.core.network.interceptor.AuthAuthenticator] on refresh failure).
 */
@Singleton
class SessionManager @Inject constructor(
    tokenManager: TokenManager,
    @ApplicationScope scope: CoroutineScope,
) {
    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    init {
        scope.launch {
            tokenManager.sessionFlow.collect { authSession ->
                _sessionState.value = authSession
                    ?.let { SessionState.LoggedIn(userId = it.userId, role = it.role, isDemo = it.isDemo) }
                    ?: SessionState.LoggedOut
            }
        }
    }
}
