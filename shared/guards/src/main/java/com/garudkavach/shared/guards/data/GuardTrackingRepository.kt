package com.garudkavach.shared.guards.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.AdminApi
import com.garudkavach.core.network.api.GuardManagementApi
import com.garudkavach.core.network.model.GuardLocation
import com.garudkavach.core.network.model.Incident
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface GuardTrackingRepository {
    /** Snapshot of currently-connected guards — the live socket then keeps this current in real time. */
    suspend fun getConnectedGuards(): AppResult<List<GuardLocation>>
    suspend fun getIncidents(): AppResult<List<Incident>>
    suspend fun clearSos(guardId: Int): AppResult<Unit>
}

@Singleton
class DefaultGuardTrackingRepository @Inject constructor(
    private val guardManagementApi: GuardManagementApi,
    private val adminApi: AdminApi,
    private val dispatchers: DispatcherProvider,
) : GuardTrackingRepository {
    override suspend fun getConnectedGuards() = safeApiCall(dispatchers) { guardManagementApi.connectedGuards() }
    override suspend fun getIncidents() = safeApiCall(dispatchers) { adminApi.getIncidents() }
    override suspend fun clearSos(guardId: Int) = safeApiCall(dispatchers) { guardManagementApi.clearSos(guardId) }
}
