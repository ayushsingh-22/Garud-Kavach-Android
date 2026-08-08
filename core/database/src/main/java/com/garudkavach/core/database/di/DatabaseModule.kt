package com.garudkavach.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.garudkavach.core.database.GarudKavachDatabase
import com.garudkavach.core.database.dao.IncidentQueueDao
import com.garudkavach.core.database.dao.LocationQueueDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GarudKavachDatabase =
        Room.databaseBuilder(context, GarudKavachDatabase::class.java, "garud_kavach.db").build()

    @Provides
    fun provideIncidentQueueDao(database: GarudKavachDatabase): IncidentQueueDao = database.incidentQueueDao()

    @Provides
    fun provideLocationQueueDao(database: GarudKavachDatabase): LocationQueueDao = database.locationQueueDao()

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
}
