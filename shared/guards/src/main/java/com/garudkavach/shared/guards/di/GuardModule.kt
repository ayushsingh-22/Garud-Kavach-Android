package com.garudkavach.shared.guards.di

import com.garudkavach.shared.guards.data.DefaultGuardRepository
import com.garudkavach.shared.guards.data.DefaultGuardTrackingRepository
import com.garudkavach.shared.guards.data.GuardRepository
import com.garudkavach.shared.guards.data.GuardTrackingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class GuardModule {
    @Binds
    abstract fun bindGuardRepository(implementation: DefaultGuardRepository): GuardRepository

    @Binds
    abstract fun bindGuardTrackingRepository(implementation: DefaultGuardTrackingRepository): GuardTrackingRepository
}
