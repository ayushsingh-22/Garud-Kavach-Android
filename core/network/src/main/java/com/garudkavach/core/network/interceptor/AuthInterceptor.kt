package com.garudkavach.core.network.interceptor

import com.garudkavach.core.network.auth.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/** Attaches `Authorization: Bearer <token>` to every request that isn't a public auth endpoint. */
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath

        if (PUBLIC_PATHS.any { path.endsWith(it) }) {
            return chain.proceed(original)
        }

        val token = tokenManager.accessToken ?: return chain.proceed(original)
        val authenticated = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authenticated)
    }

    private companion object {
        val PUBLIC_PATHS = listOf(
            "api/login",
            "api/signup",
            "api/register",
            "api/auth/refresh",
            "api/health",
            "api/guard/validate-license",
        )
    }
}
