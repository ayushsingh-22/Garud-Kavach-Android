package com.garudkavach.core.network.model

import kotlinx.serialization.Serializable

@Serializable
data class ChatRequest(
    val message: String,
    val history: List<ChatHistoryTurn> = emptyList(),
)

@Serializable
data class ChatHistoryTurn(
    val role: String,
    val content: String,
)

@Serializable
data class ChatResponse(
    val reply: String,
    val actions: List<ChatAction> = emptyList(),
)

@Serializable
data class ChatAction(
    val type: String, // "book_service" | "contact_request"
    val payload: Map<String, String> = emptyMap(),
)
