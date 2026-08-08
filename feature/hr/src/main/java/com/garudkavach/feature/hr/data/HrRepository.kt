package com.garudkavach.feature.hr.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.GuardManagementApi
import com.garudkavach.core.network.api.HrApi
import com.garudkavach.core.network.model.CreateShiftRequest
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.LeaveStatusRequest
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.UpdateShiftRequest
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface HrRepository {
    suspend fun getShifts(month: String): AppResult<List<Shift>>
    suspend fun getGuards(): AppResult<List<Guard>>
    suspend fun createShift(request: CreateShiftRequest): AppResult<Shift>
    suspend fun updateShift(id: Int, request: UpdateShiftRequest): AppResult<Unit>
    suspend fun getPayroll(month: String): AppResult<List<Payroll>>
    suspend fun finalizePayroll(month: String): AppResult<Unit>
    suspend fun getLeaves(): AppResult<List<LeaveRequest>>
    suspend fun updateLeave(id: Int, status: String): AppResult<Unit>
    suspend fun getExpiringGuards(): AppResult<List<Guard>>
}

@Singleton
class DefaultHrRepository @Inject constructor(
    private val api: HrApi,
    private val guardApi: GuardManagementApi,
    private val dispatchers: DispatcherProvider,
) : HrRepository {
    override suspend fun getShifts(month: String) = safeApiCall(dispatchers) { api.getShifts(month) }
    override suspend fun getGuards() = safeApiCall(dispatchers) { guardApi.listGuards() }
    override suspend fun createShift(request: CreateShiftRequest) = safeApiCall(dispatchers) { api.createShift(request) }
    override suspend fun updateShift(id: Int, request: UpdateShiftRequest) = safeApiCall(dispatchers) { api.updateShift(id, request) }
    override suspend fun getPayroll(month: String) = safeApiCall(dispatchers) { api.getPayroll(month) }
    override suspend fun finalizePayroll(month: String) = safeApiCall(dispatchers) { api.finalizePayroll(month) }
    override suspend fun getLeaves() = safeApiCall(dispatchers) { api.getLeaves() }
    override suspend fun updateLeave(id: Int, status: String) =
        safeApiCall(dispatchers) { api.updateLeaveStatus(id, LeaveStatusRequest(status)) }
    override suspend fun getExpiringGuards() = safeApiCall(dispatchers) { api.expiringGuards() }
}
