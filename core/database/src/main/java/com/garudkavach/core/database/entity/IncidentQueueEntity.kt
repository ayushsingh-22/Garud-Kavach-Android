package com.garudkavach.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An incident report captured while offline (or after a failed live submit). Drained by
 * [com.garudkavach.core.database.sync.IncidentSyncWorker] once connectivity returns —
 * IMPLEMENTATION_PLAN.md §10's guard offline queue, the PWA had none of this.
 */
@Entity(tableName = "incident_queue")
data class IncidentQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String?,
    /** Lowercase API value ("low"/"medium"/"high"/"sos"), not the Kotlin enum name. */
    val severity: String,
    val lat: Double?,
    val lng: Double?,
    val photoBytes: ByteArray?,
    val createdAtMillis: Long,
)
