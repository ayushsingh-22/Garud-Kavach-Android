package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.LoginRequest
import com.garudkavach.core.network.model.LoginResponse
import com.garudkavach.core.network.model.RefreshRequest
import com.garudkavach.core.network.model.RegisterRequest
import com.garudkavach.core.network.model.SignupRequest
import com.garudkavach.core.network.model.SignupResponse
import com.garudkavach.core.network.model.TokenPair
import com.garudkavach.core.network.model.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Public/no-auth endpoints — `main.go` root router. */
interface AuthApi {
    @POST("api/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/signup")
    suspend fun signup(@Body body: SignupRequest): SignupResponse

    @POST("api/register")
    suspend fun registerCustomer(@Body body: RegisterRequest): SignupResponse

    @POST("api/logout")
    suspend fun logout()

    @POST("api/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): TokenPair

    @GET("api/check-login")
    suspend fun checkLogin(): UserDto
}
