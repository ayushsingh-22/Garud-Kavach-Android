package com.garudkavach.core.auth.repository

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.map
import com.garudkavach.core.network.api.AuthApi
import com.garudkavach.core.network.api.GuardApi
import com.garudkavach.core.network.api.ValidateLicenseRequest
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.demo.DemoStore
import com.garudkavach.core.network.model.Role
import com.garudkavach.core.network.model.LoginRequest
import com.garudkavach.core.network.model.LoginResponse
import com.garudkavach.core.network.model.RegisterRequest
import com.garudkavach.core.network.model.SignupRequest
import com.garudkavach.core.network.model.SignupResponse
import com.garudkavach.core.network.model.TokenPair
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val guardApi: GuardApi,
    private val tokenManager: TokenManager,
    private val dispatchers: DispatcherProvider,
    private val demoStore: DemoStore,
) {
    /**
     * Starts (or switches to) an offline demo session as [role] — no network call. Refuses to
     * replace a real signed-in session, so a demo link can never sign a real user out.
     */
    fun startDemo(role: Role): Boolean {
        if (role !in DemoMode.ROLES) return false
        val current = tokenManager.accessToken
        if (current != null && !DemoMode.isDemoToken(current)) return false
        if (current == null) demoStore.reset() // fresh data per demo; keep edits when only switching role
        tokenManager.saveTokens(DemoMode.accessTokenFor(role), DemoMode.REFRESH_TOKEN)
        return true
    }

    val isDemoSession: Boolean get() = DemoMode.isDemoToken(tokenManager.accessToken)

    suspend fun login(email: String, password: String): AppResult<LoginResponse> =
        safeApiCall(dispatchers) { authApi.login(LoginRequest(email, password)) }
            .map { response ->
                tokenManager.saveTokens(response.accessToken, response.refreshToken)
                response
            }

    suspend fun signupCustomer(name: String, email: String, password: String): AppResult<SignupResponse> =
        safeApiCall(dispatchers) {
            authApi.signup(SignupRequest(name = name, email = email, password = password, accountType = "customer"))
        }

    /**
     * Probes the security code the same way `SignUpScreen.jsx` does: attempt a signup call
     * with a dummy admin payload and inspect whether the server rejects it as an invalid
     * code (401) vs. proceeding to a different validation failure. Callers should not treat
     * this as a real account-creation attempt.
     */
    suspend fun verifyAdminSecurityCode(securityCode: String): AppResult<Unit> =
        safeApiCall(dispatchers) {
            authApi.signup(
                SignupRequest(
                    name = "",
                    email = "",
                    password = "",
                    accountType = "admin",
                    securityCode = securityCode,
                    adminRole = "manager",
                ),
            )
        }.map { }

    suspend fun signupAdmin(
        name: String,
        email: String,
        password: String,
        securityCode: String,
        adminRole: String,
    ): AppResult<SignupResponse> =
        safeApiCall(dispatchers) {
            authApi.signup(
                SignupRequest(
                    name = name,
                    email = email,
                    password = password,
                    accountType = "admin",
                    securityCode = securityCode,
                    adminRole = adminRole,
                ),
            )
        }

    suspend fun registerCustomer(name: String, email: String, password: String, phone: String?): AppResult<SignupResponse> =
        safeApiCall(dispatchers) { authApi.registerCustomer(RegisterRequest(name, email, password, phone)) }

    suspend fun guardLogin(licenseNumber: String): AppResult<TokenPair> =
        safeApiCall(dispatchers) { guardApi.validateLicense(ValidateLicenseRequest(licenseNumber)) }
            .map { tokens ->
                tokenManager.saveTokens(tokens.accessToken, tokens.refreshToken)
                tokens
            }

    suspend fun logout(): AppResult<Unit> =
        safeApiCall(dispatchers) { authApi.logout() }
            .also { tokenManager.clear() } // clear locally regardless of server response
}
