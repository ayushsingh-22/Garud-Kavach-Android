package com.garudkavach.core.network.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalSerializationApi::class)
class ChatContractTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun `response matches shared backend contract for every role`() {
        val response = json.decodeFromString<ChatResponse>(
            """{"reply":"Here is the current status.","actions":[{"type":"book_service","payload":{"serviceId":"armed-guard"}}]}""",
        )

        assertEquals("Here is the current status.", response.reply)
        assertEquals(1, response.actions.size)
        assertEquals("book_service", response.actions.single().type)
        assertEquals("armed-guard", response.actions.single().payload["serviceId"])
    }

    @Test
    fun `response accepts omitted actions`() {
        val response = json.decodeFromString<ChatResponse>("""{"reply":"No action is needed."}""")

        assertEquals(emptyList<ChatAction>(), response.actions)
    }

    @Test
    fun `request sends backend history instead of unsupported conversation id`() {
        val request = ChatRequest(
            message = "What changed?",
            history = listOf(
                ChatHistoryTurn(role = "user", content = "Show my status"),
                ChatHistoryTurn(role = "assistant", content = "Everything is operational."),
            ),
        )
        val body = json.parseToJsonElement(json.encodeToString(request)).jsonObject

        assertFalse("conversation_id" in body)
        assertEquals("What changed?", body.getValue("message").jsonPrimitive.content)
        assertEquals(2, body.getValue("history").jsonArray.size)
        assertEquals(
            "assistant",
            body.getValue("history").jsonArray[1].jsonObject.getValue("role").jsonPrimitive.content,
        )
    }
}
