package com.garudkavach.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.garudkavach.core.database.dao.IncidentQueueDao
import com.garudkavach.core.database.dao.LocationQueueDao
import com.garudkavach.core.database.entity.IncidentQueueEntity
import com.garudkavach.core.database.entity.LocationQueueEntity

@Database(
    entities = [IncidentQueueEntity::class, LocationQueueEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GarudKavachDatabase : RoomDatabase() {
    abstract fun incidentQueueDao(): IncidentQueueDao
    abstract fun locationQueueDao(): LocationQueueDao
}
