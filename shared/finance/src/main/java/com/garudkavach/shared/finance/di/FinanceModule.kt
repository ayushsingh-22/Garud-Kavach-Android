package com.garudkavach.shared.finance.di
import com.garudkavach.shared.finance.data.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
@Module @InstallIn(SingletonComponent::class)
abstract class FinanceModule { @Binds abstract fun bindFinanceRepository(implementation: DefaultFinanceRepository): FinanceRepository }
