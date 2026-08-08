package com.garudkavach.core.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.AppNotification
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationCenterState(
    val notifications: List<AppNotification> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
) {
    val unreadCount: Int get() = notifications.size
}

@HiltViewModel
class NotificationCenterViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(NotificationCenterState())
    val state: StateFlow<NotificationCenterState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val result = repository.getUnread()) {
                is AppResult.Success -> _state.update { it.copy(notifications = result.data, loading = false) }
                is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
                AppResult.Loading -> Unit
            }
        }
    }

    /** Optimistically removes the item(s) from the (unread-only) list, then confirms with the server. */
    fun markRead(vararg ids: Int) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        _state.update { it.copy(notifications = it.notifications.filterNot { n -> n.id in idSet }) }
        viewModelScope.launch { repository.markRead(ids.toList()) }
    }

    fun markAllRead() {
        val ids = _state.value.notifications.map { it.id }
        if (ids.isNotEmpty()) markRead(*ids.toIntArray())
    }
}
