package com.garudkavach.shared.chat.di

import com.garudkavach.shared.chat.data.ChatRepository
import com.garudkavach.shared.chat.data.DefaultChatRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ChatModule {
    @Binds
    abstract fun bindChatRepository(implementation: DefaultChatRepository): ChatRepository
}
