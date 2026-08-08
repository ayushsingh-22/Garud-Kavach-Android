package com.garudkavach.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.garudkavach.core.database.entity.LocationQueueEntity

@Dao
interface LocationQueueDao {
    @Insert
    suspend fun enqueue(entity: LocationQueueEntity): Long

    @Query("SELECT * FROM location_queue ORDER BY createdAtMillis ASC")
    suspend fun all(): List<LocationQueueEntity>

    @Delete
    suspend fun delete(entity: LocationQueueEntity)
}
