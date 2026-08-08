package com.garudkavach.core.network.di

import com.garudkavach.core.common.dispatcher.DefaultDispatcherProvider
import com.garudkavach.core.common.dispatcher.DispatcherProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Lives here (not in `core:common`, which stays a pure Kotlin/no-Hilt module by design)
 * so `core:common` remains trivially unit-testable and reusable without pulling in Dagger.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class CommonBindsModule {

    @Binds
    @Singleton
    abstract fun bindDispatcherProvider(impl: DefaultDispatcherProvider): DispatcherProvider
}
