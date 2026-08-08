package com.garudkavach.shared.chat.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.auth.session.SessionManager
import com.garudkavach.core.auth.session.SessionState
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.ChatAction
import com.garudkavach.core.network.model.ChatHistoryTurn
import com.garudkavach.shared.chat.data.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    val actions: List<ChatAction> = emptyList(),
    val timestamp: Long = 0L,
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val error: String? = null,
) {
    val canSend: Boolean get() = input.isNotBlank() && !sending
}

/**
 * Backs the floating chatbot widget shared across every role's dashboard (§8.7). The server
 * derives the role-aware persona/quick-replies from the caller's JWT, so this ViewModel just
 * relays messages — no role parameter is sent from the client.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val repository: ChatRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var nextId = 0L

    init {
        // This widget's ViewModel outlives login/logout (it's hosted outside the NavHost, scoped
        // to the single Activity), so the chat cache must be cleared explicitly on every logout —
        // including a forced one from a failed token refresh — rather than relying on recreation.
        viewModelScope.launch {
            sessionManager.sessionState.collectLatest { session ->
                if (session is SessionState.LoggedOut) startNewChat()
            }
        }
    }

    fun updateInput(value: String) = _state.update { it.copy(input = value, error = null) }

    /** Clears cached messages and resets the widget to a fresh conversation. */
    fun startNewChat() {
        nextId = 0L
        _state.value = ChatUiState()
    }

    /** [explicitText] lets a quick-reply chip send its own text without going through the input field. */
    fun send(explicitText: String? = null) {
        val text = (explicitText ?: _state.value.input).trim()
        if (text.isEmpty() || _state.value.sending) return
        val history = _state.value.messages.takeLast(MAX_HISTORY_TURNS).map { message ->
            ChatHistoryTurn(
                role = if (message.fromUser) "user" else "assistant",
                content = message.text,
            )
        }

        _state.update {
            it.copy(
                messages = it.messages + ChatMessage(nextId++, fromUser = true, text = text, timestamp = System.currentTimeMillis()),
                input = "",
                sending = true,
                error = null,
            )
        }

        viewModelScope.launch {
            when (val result = repository.sendMessage(text, history)) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        messages = it.messages + ChatMessage(
                            nextId++,
                            fromUser = false,
                            text = result.data.reply,
                            actions = result.data.actions,
                            timestamp = System.currentTimeMillis(),
                        ),
                        sending = false,
                    )
                }
                is AppResult.Error -> _state.update {
                    it.copy(sending = false, error = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private companion object {
        const val MAX_HISTORY_TURNS = 10
    }
}
