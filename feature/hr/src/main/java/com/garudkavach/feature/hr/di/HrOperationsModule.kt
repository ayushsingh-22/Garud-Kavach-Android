package com.garudkavach.feature.hr.di

import com.garudkavach.feature.hr.data.DefaultHrRepository
import com.garudkavach.feature.hr.data.HrRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class HrOperationsModule {
    @Binds abstract fun bindHrRepository(implementation: DefaultHrRepository): HrRepository
}
