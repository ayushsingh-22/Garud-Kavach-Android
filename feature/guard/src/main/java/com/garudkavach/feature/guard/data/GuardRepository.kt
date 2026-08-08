package com.garudkavach.feature.guard.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.GuardApi
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.IncidentCreateResponse
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.util.safeApiCall
import com.garudkavach.feature.guard.presentation.IncidentDraft
import com.garudkavach.feature.guard.presentation.IncidentPhoto
import com.garudkavach.feature.guard.presentation.apiValue
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

interface GuardRepository {
    suspend fun getShifts(): AppResult<List<Shift>>
    suspend fun getProfile(): AppResult<Guard>
    suspend fun createIncident(draft: IncidentDraft, location: com.garudkavach.shared.tracking.location.GeoPoint?, photo: IncidentPhoto?): AppResult<IncidentCreateResponse>
}

@Singleton
class DefaultGuardRepository @Inject constructor(
    private val api: GuardApi,
    private val dispatchers: DispatcherProvider,
) : GuardRepository {
    override suspend fun getShifts() = safeApiCall(dispatchers) { api.getShifts() }
    override suspend fun getProfile() = safeApiCall(dispatchers) { api.getProfile() }

    override suspend fun createIncident(
        draft: IncidentDraft,
        location: com.garudkavach.shared.tracking.location.GeoPoint?,
        photo: IncidentPhoto?,
    ): AppResult<IncidentCreateResponse> = safeApiCall(dispatchers) {
        api.createIncident(draft.toParts(location), photo?.toPartOrNull())
    }
}

private fun IncidentDraft.toParts(location: com.garudkavach.shared.tracking.location.GeoPoint?): Map<String, RequestBody> = buildMap {
    fun add(name: String, value: String) {
        put(name, value.toRequestBody("text/plain".toMediaType()))
    }
    add("title", title.trim())
    add("description", description.trim())
    add("severity", severity.apiValue())
    if (location != null) {
        add("lat", location.lat.toString())
        add("lng", location.lng.toString())
    }
}

private fun IncidentPhoto.toPartOrNull(): MultipartBody.Part {
    val body = jpegBytes.toRequestBody("image/jpeg".toMediaType())
    return MultipartBody.Part.createFormData("photo", "incident_${System.currentTimeMillis()}.jpg", body)
}
