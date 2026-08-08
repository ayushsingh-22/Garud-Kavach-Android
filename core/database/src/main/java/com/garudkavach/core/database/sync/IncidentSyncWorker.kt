package com.garudkavach.core.database.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.garudkavach.core.database.dao.IncidentQueueDao
import com.garudkavach.core.database.entity.IncidentQueueEntity
import com.garudkavach.core.network.api.GuardApi
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Drains [IncidentQueueDao] — runs only when [androidx.work.NetworkType.CONNECTED] (see
 * [IncidentSyncScheduler]), so a failure here is a real API/server error, not "still offline".
 * WorkManager's own retry/backoff policy (set at enqueue time) handles that case; rows are only
 * deleted once the server confirms the incident was created.
 */
@HiltWorker
class IncidentSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dao: IncidentQueueDao,
    private val guardApi: GuardApi,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val pending = dao.all()
        if (pending.isEmpty()) return Result.success()

        var anyFailed = false
        for (entity in pending) {
            try {
                guardApi.createIncident(entity.toParts(), entity.toPhotoPart())
                dao.delete(entity)
            } catch (e: Exception) {
                anyFailed = true
            }
        }
        return if (anyFailed) Result.retry() else Result.success()
    }
}

private fun IncidentQueueEntity.toParts(): Map<String, RequestBody> = buildMap {
    fun add(name: String, value: String) = put(name, value.toRequestBody("text/plain".toMediaType()))
    add("title", title)
    add("description", description.orEmpty())
    add("severity", severity)
    lat?.let { add("lat", it.toString()) }
    lng?.let { add("lng", it.toString()) }
}

private fun IncidentQueueEntity.toPhotoPart(): MultipartBody.Part? {
    val bytes = photoBytes ?: return null
    return MultipartBody.Part.createFormData("photo", "incident_$id.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
}
