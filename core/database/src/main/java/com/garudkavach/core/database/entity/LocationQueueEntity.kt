package com.garudkavach.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** An outbound guard location/duty ping that couldn't be sent live over `/ws/guard`. */
@Entity(tableName = "location_queue")
data class LocationQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "location" | "clockin" | "clockout" | "sos"
    val lat: Double,
    val lng: Double,
    val createdAtMillis: Long,
)
