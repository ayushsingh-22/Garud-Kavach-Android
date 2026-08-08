package com.garudkavach.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.garudkavach.core.database.entity.IncidentQueueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncidentQueueDao {
    @Insert
    suspend fun enqueue(entity: IncidentQueueEntity): Long

    @Query("SELECT * FROM incident_queue ORDER BY createdAtMillis ASC")
    suspend fun all(): List<IncidentQueueEntity>

    @Query("SELECT COUNT(*) FROM incident_queue")
    fun countFlow(): Flow<Int>

    @Delete
    suspend fun delete(entity: IncidentQueueEntity)
}
