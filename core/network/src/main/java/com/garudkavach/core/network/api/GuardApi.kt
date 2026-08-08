package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.IncidentCreateResponse
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.TokenPair
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import kotlinx.serialization.Serializable

@Serializable
data class ValidateLicenseRequest(val license: String)

/**
 * Guard persona. Post-migration (IMPLEMENTATION_PLAN.md §6.1), `validateLicense` issues a
 * normal JWT token pair and every other guard call flows through the same
 * AuthInterceptor/AuthAuthenticator as the other 5 roles — no separate license-header scheme.
 */
interface GuardApi {
    @POST("api/guard/validate-license")
    suspend fun validateLicense(@Body body: ValidateLicenseRequest): TokenPair

    @GET("api/guard/profile")
    suspend fun getProfile(): Guard

    @GET("api/guard/shifts")
    suspend fun getShifts(): List<Shift>

    @Multipart
    @POST("api/guard/incidents")
    suspend fun createIncident(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photo: MultipartBody.Part?,
    ): IncidentCreateResponse
}
