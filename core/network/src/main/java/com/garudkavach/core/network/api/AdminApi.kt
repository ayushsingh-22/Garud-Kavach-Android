package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.AnalyticsResponse
import com.garudkavach.core.network.model.AuditLogEntry
import com.garudkavach.core.network.model.CreateStaffRequest
import com.garudkavach.core.network.model.CreateStaffResponse
import com.garudkavach.core.network.model.Incident
import com.garudkavach.core.network.model.UpdateStaffRequest
import com.garudkavach.core.network.model.UserDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AdminApi {
    /** SuperAdmin-only — `RequireRole("superadmin")`. */
    @GET("api/admin/users")
    suspend fun getAdminUsers(): List<UserDto>

    @POST("api/admin/users")
    suspend fun createAdminUser(@Body body: CreateStaffRequest): CreateStaffResponse

    @PUT("api/admin/users/{id}")
    suspend fun updateAdminUser(@Path("id") id: Int, @Body body: UpdateStaffRequest)

    @DELETE("api/admin/users/{id}")
    suspend fun deleteAdminUser(@Path("id") id: Int)

    /** Manager + SuperAdmin — registered on the manager router server-side despite the `/admin/` path. */
    @GET("api/admin/audit-logs")
    suspend fun getAuditLogs(): List<AuditLogEntry>

    @GET("api/analytics")
    suspend fun getAnalytics(): AnalyticsResponse

    @GET("api/incidents")
    suspend fun getIncidents(@Query("guard_id") guardId: String? = null): List<Incident>
}
