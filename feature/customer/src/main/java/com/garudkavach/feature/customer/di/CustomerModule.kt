package com.garudkavach.feature.customer.di

import com.garudkavach.feature.customer.data.CustomerRepository
import com.garudkavach.feature.customer.data.DefaultCustomerRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CustomerModule {
    @Binds abstract fun bindCustomerRepository(implementation: DefaultCustomerRepository): CustomerRepository
}
