package com.garudkavach.core.network.interceptor

import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.model.RefreshRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider

/**
 * Fires on any 401. Replaces `apiFetch.js`'s manual refresh-and-queue logic — OkHttp
 * serializes concurrent 401s through this single call per connection, so no manual
 * request-queueing is needed here.
 *
 * [authApiProvider] is a `Provider` (not a direct `AuthApi` field) so Dagger can resolve
 * the dependency graph lazily; `AuthApi` itself is built from a plain OkHttpClient with
 * no [AuthInterceptor]/[AuthAuthenticator] attached (see NetworkModule) to avoid a
 * construction cycle.
 */
class AuthAuthenticator @Inject constructor(
    private val tokenManager: TokenManager,
    private val authApiProvider: Provider<AuthApi>,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // Never retry more than twice — avoids an infinite loop if the server keeps 401'ing
        // even after a "successful" refresh (e.g. refresh token itself revoked).
        if (responseCount(response) >= 2) return null

        val refreshToken = tokenManager.refreshToken ?: return null

        val newTokens = try {
            runBlocking { authApiProvider.get().refresh(RefreshRequest(refreshToken)) }
        } catch (e: HttpException) {
            // The server explicitly rejected the refresh token — it's genuinely invalid or
            // revoked server-side, so this is the one case where ending the session is correct.
            if (e.code() == 401 || e.code() == 403) tokenManager.clear()
            return null
        } catch (e: IOException) {
            // No connectivity, a timeout, or a DNS failure — not a verdict on the refresh
            // token. Fail just this request and keep the session so the next request (or a
            // pull-to-refresh) can retry once connectivity is back, instead of logging the
            // user out over a network blip.
            return null
        } catch (e: Exception) {
            // Anything unexpected (e.g. a malformed response body) — fail safe: drop this
            // request without touching the session rather than risk crashing here or logging
            // the user out for a reason unrelated to the refresh token's validity.
            return null
        }

        tokenManager.saveAccessToken(newTokens.accessToken)

        return response.request.newBuilder()
            .header("Authorization", "Bearer ${newTokens.accessToken}")
            .build()
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }
}
