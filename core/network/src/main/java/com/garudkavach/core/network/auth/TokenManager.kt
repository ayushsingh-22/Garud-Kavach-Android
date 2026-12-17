package com.garudkavach.core.network.auth

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.model.Role
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class AuthSession(
    val userId: String?,
    val role: Role,
    val accessToken: String,
    /** True for a locally minted demo session — see [DemoMode]. */
    val isDemo: Boolean = false,
)

/**
 * Single source of truth for persisted auth tokens. Deliberately lives in `core:network`
 * (not `core:auth`) so `AuthInterceptor`/`AuthAuthenticator` in this same module can read
 * tokens synchronously without depending on `core:auth`, which itself depends on
 * `core:network` for `AuthApi` — see android/README.md "Note on core:auth / core:network split".
 *
 * Reads/writes are blocking (EncryptedSharedPreferences is local disk I/O, not network),
 * which is required anyway since OkHttp's [okhttp3.Interceptor] and [okhttp3.Authenticator]
 * are synchronous, non-suspend APIs.
 */
@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "gk_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private val _sessionFlow = MutableStateFlow(loadSessionFromPrefs())
    val sessionFlow: StateFlow<AuthSession?> = _sessionFlow.asStateFlow()

    val accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)

    val refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .apply()
        _sessionFlow.value = sessionFromToken(accessToken)
    }

    /** Called by [com.garudkavach.core.network.interceptor.AuthAuthenticator] after a silent refresh. */
    fun saveAccessToken(accessToken: String) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, accessToken).apply()
        _sessionFlow.value = sessionFromToken(accessToken)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _sessionFlow.value = null
    }

    private fun loadSessionFromPrefs(): AuthSession? =
        accessToken?.let { sessionFromToken(it) }

    private fun sessionFromToken(token: String): AuthSession? {
        val claims = JwtUtils.decode(token) ?: return null
        val role = claims.role ?: return null
        return AuthSession(userId = claims.userId, role = role, accessToken = token, isDemo = DemoMode.isDemoToken(token))
    }

    private companion object {
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
    }
}
