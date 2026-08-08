package com.garudkavach.core.notifications.di

import com.garudkavach.core.notifications.DefaultNotificationRepository
import com.garudkavach.core.notifications.NotificationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {
    @Binds
    abstract fun bindNotificationRepository(implementation: DefaultNotificationRepository): NotificationRepository
}
