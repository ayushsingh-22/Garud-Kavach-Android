package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.BookingSubmissionResponse
import com.garudkavach.core.network.model.ApiMessage
import com.garudkavach.core.network.model.CustomerProfile
import com.garudkavach.core.network.model.CustomerProfileUpdate
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

/** Customer-only — `RequireRole("customer")`. */
interface CustomerApi {
    @GET("api/customer/profile")
    suspend fun getProfile(): CustomerProfile

    @PUT("api/customer/profile")
    suspend fun updateProfile(@Body body: CustomerProfileUpdate): ApiMessage

    @PUT("api/customer/password")
    suspend fun updatePassword(@Body body: JsonObject): ApiMessage

    @GET("api/customer/queries")
    suspend fun getMyQueries(): List<BookingQuery>

    @POST("api/add-query")
    suspend fun submitBooking(@Body body: JsonObject): BookingSubmissionResponse
}
