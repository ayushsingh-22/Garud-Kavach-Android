package com.garudkavach.shared.queries.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.QueryApi
import com.garudkavach.core.network.model.AutoAssignResult
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.core.network.model.UpdateStatusRequest
import com.garudkavach.core.network.model.UpdateStatusResponse
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface QueryRepository {
    suspend fun getQueries(): AppResult<List<BookingQuery>>
    suspend fun updateStatus(queryId: Int, status: QueryStatus): AppResult<UpdateStatusResponse>
    suspend fun autoAssign(queryId: Int): AppResult<AutoAssignResult>
}

@Singleton
class DefaultQueryRepository @Inject constructor(
    private val api: QueryApi,
    private val dispatchers: DispatcherProvider,
) : QueryRepository {
    override suspend fun getQueries(): AppResult<List<BookingQuery>> =
        safeApiCall(dispatchers) { api.getAllQueries() }

    override suspend fun updateStatus(
        queryId: Int,
        status: QueryStatus,
    ): AppResult<UpdateStatusResponse> = safeApiCall(dispatchers) {
        api.updateStatus(UpdateStatusRequest(queryId = queryId, status = status))
    }

    override suspend fun autoAssign(queryId: Int): AppResult<AutoAssignResult> =
        safeApiCall(dispatchers) { api.autoAssign(queryId) }
}
