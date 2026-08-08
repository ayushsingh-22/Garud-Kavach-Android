package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.AutoAssignResult
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.UpdateStatusRequest
import com.garudkavach.core.network.model.UpdateStatusResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Manager + SuperAdmin — `RequireRole("superadmin", "manager")`. */
interface QueryApi {
    @GET("api/getAllQueries")
    suspend fun getAllQueries(): List<BookingQuery>

    @POST("api/updateStatus")
    suspend fun updateStatus(@Body body: UpdateStatusRequest): UpdateStatusResponse

    @POST("api/queries/{id}/auto-assign")
    suspend fun autoAssign(@Path("id") queryId: Int): AutoAssignResult
}
