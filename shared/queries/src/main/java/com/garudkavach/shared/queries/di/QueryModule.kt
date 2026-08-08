package com.garudkavach.shared.queries.di

import com.garudkavach.shared.queries.data.DefaultQueryRepository
import com.garudkavach.shared.queries.data.QueryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class QueryModule {
    @Binds
    abstract fun bindQueryRepository(implementation: DefaultQueryRepository): QueryRepository
}
