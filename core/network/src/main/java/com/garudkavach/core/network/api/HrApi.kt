package com.garudkavach.core.network.api

import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.LeaveStatusRequest
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.CreateShiftRequest
import com.garudkavach.core.network.model.UpdateShiftRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** HR + SuperAdmin — `RequireRole("superadmin", "hr")`. */
interface HrApi {
    @GET("api/hr/shifts")
    suspend fun getShifts(@Query("month") month: String): List<Shift>

    @POST("api/hr/shifts")
    suspend fun createShift(@Body body: CreateShiftRequest): Shift

    @PUT("api/hr/shifts/{id}")
    suspend fun updateShift(@Path("id") id: Int, @Body body: UpdateShiftRequest)

    @GET("api/hr/payroll")
    suspend fun getPayroll(@Query("month") month: String): List<Payroll>

    @POST("api/hr/payroll/finalize")
    suspend fun finalizePayroll(@Query("month") month: String)

    @GET("api/hr/leaves")
    suspend fun getLeaves(): List<LeaveRequest>

    @PUT("api/hr/leaves/{id}")
    suspend fun updateLeaveStatus(@Path("id") id: Int, @Body body: LeaveStatusRequest)

    @GET("api/hr/guards/expiring")
    suspend fun expiringGuards(): List<Guard>
}
