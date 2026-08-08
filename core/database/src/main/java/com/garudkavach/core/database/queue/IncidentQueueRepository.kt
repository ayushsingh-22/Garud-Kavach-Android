package com.garudkavach.core.database.queue

import com.garudkavach.core.database.dao.IncidentQueueDao
import com.garudkavach.core.database.entity.IncidentQueueEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class QueuedIncident(
    val title: String,
    val description: String?,
    val severity: String,
    val lat: Double?,
    val lng: Double?,
    val photoBytes: ByteArray?,
)

/**
 * Feature modules can't depend on `core:database`'s Worker/DAO internals directly for the sync
 * side, but they DO need to enqueue — this is the one thing exposed across that boundary.
 */
interface IncidentQueueRepository {
    suspend fun enqueue(incident: QueuedIncident)
    fun pendingCount(): Flow<Int>
}

@Singleton
class DefaultIncidentQueueRepository @Inject constructor(
    private val dao: IncidentQueueDao,
) : IncidentQueueRepository {
    override suspend fun enqueue(incident: QueuedIncident) {
        dao.enqueue(
            IncidentQueueEntity(
                title = incident.title,
                description = incident.description,
                severity = incident.severity,
                lat = incident.lat,
                lng = incident.lng,
                photoBytes = incident.photoBytes,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    override fun pendingCount(): Flow<Int> = dao.countFlow()
}
