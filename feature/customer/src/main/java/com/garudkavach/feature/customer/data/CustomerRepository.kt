package com.garudkavach.feature.customer.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.CustomerApi
import com.garudkavach.core.network.model.ApiMessage
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.BookingSubmissionResponse
import com.garudkavach.core.network.model.CustomerProfile
import com.garudkavach.core.network.model.CustomerProfileUpdate
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonObject

interface CustomerRepository {
    suspend fun getBookings(): AppResult<List<BookingQuery>>
    suspend fun submitBooking(body: JsonObject): AppResult<BookingSubmissionResponse>
    suspend fun getProfile(): AppResult<CustomerProfile>
    suspend fun updateProfile(body: CustomerProfileUpdate): AppResult<ApiMessage>
    suspend fun updatePassword(body: JsonObject): AppResult<ApiMessage>
}

@Singleton
class DefaultCustomerRepository @Inject constructor(
    private val api: CustomerApi,
    private val dispatchers: DispatcherProvider,
) : CustomerRepository {
    override suspend fun getBookings() = safeApiCall(dispatchers) { api.getMyQueries() }
    override suspend fun submitBooking(body: JsonObject) = safeApiCall(dispatchers) { api.submitBooking(body) }
    override suspend fun getProfile() = safeApiCall(dispatchers) { api.getProfile() }
    override suspend fun updateProfile(body: CustomerProfileUpdate) = safeApiCall(dispatchers) { api.updateProfile(body) }
    override suspend fun updatePassword(body: JsonObject) = safeApiCall(dispatchers) { api.updatePassword(body) }
}
