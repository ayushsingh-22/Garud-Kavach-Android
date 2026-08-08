package com.garudkavach.core.database.di

import com.garudkavach.core.database.queue.DefaultIncidentQueueRepository
import com.garudkavach.core.database.queue.IncidentQueueRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class QueueModule {
    @Binds
    abstract fun bindIncidentQueueRepository(implementation: DefaultIncidentQueueRepository): IncidentQueueRepository
}
