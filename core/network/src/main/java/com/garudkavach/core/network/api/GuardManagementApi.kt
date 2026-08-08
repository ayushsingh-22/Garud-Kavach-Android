package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.AssignRequest
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardLocation
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.POST
import retrofit2.http.Path

/** SuperAdmin + Manager + HR — `RequireRole("superadmin", "manager", "hr")`. */
interface GuardManagementApi {
    @GET("api/guards")
    suspend fun listGuards(): List<Guard>

    @Multipart
    @POST("api/guards")
    suspend fun createGuard(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photo: MultipartBody.Part?,
    ): Guard

    @GET("api/guards/{id}")
    suspend fun getGuard(@Path("id") id: Int): Guard

    @Multipart
    @PUT("api/guards/{id}")
    suspend fun updateGuard(
        @Path("id") id: Int,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part photo: MultipartBody.Part?,
    ): Guard

    @DELETE("api/guards/{id}")
    suspend fun deleteGuard(@Path("id") id: Int)

    @GET("api/guards/expiring")
    suspend fun expiringGuards(): List<Guard>

    @POST("api/guards/{id}/assign")
    suspend fun assignGuard(@Path("id") id: Int, @retrofit2.http.Body body: AssignRequest)

    @GET("api/guards/live")
    suspend fun connectedGuards(): List<GuardLocation>

    @GET("api/guards/{id}/token")
    suspend fun getGuardToken(@Path("id") id: Int): Map<String, String>

    @POST("api/guards/{id}/sos/clear")
    suspend fun clearSos(@Path("id") id: Int)
}
