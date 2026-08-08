package com.garudkavach.feature.guard.di

import com.garudkavach.feature.guard.data.DefaultGuardRepository
import com.garudkavach.feature.guard.data.GuardRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class GuardModule {
    @Binds abstract fun bindGuardRepository(implementation: DefaultGuardRepository): GuardRepository
}
