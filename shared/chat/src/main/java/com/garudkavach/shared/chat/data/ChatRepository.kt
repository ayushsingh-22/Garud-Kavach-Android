package com.garudkavach.shared.chat.data

import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.network.api.CommonApi
import com.garudkavach.core.network.model.ChatHistoryTurn
import com.garudkavach.core.network.model.ChatRequest
import com.garudkavach.core.network.model.ChatResponse
import com.garudkavach.core.network.util.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

interface ChatRepository {
    suspend fun sendMessage(message: String, history: List<ChatHistoryTurn>): AppResult<ChatResponse>
}

@Singleton
class DefaultChatRepository @Inject constructor(
    private val api: CommonApi,
    private val dispatchers: DispatcherProvider,
) : ChatRepository {
    override suspend fun sendMessage(message: String, history: List<ChatHistoryTurn>): AppResult<ChatResponse> =
        safeApiCall(dispatchers) { api.chat(ChatRequest(message = message, history = history)) }
}
