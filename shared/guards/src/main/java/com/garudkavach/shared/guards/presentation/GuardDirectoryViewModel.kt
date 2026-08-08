package com.garudkavach.shared.guards.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.shared.guards.data.GuardDraft
import com.garudkavach.shared.guards.data.GuardFormErrors
import com.garudkavach.shared.guards.data.GuardPhoto
import com.garudkavach.shared.guards.data.GuardRepository
import com.garudkavach.shared.guards.data.validateGuardDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GuardListFilter(val displayName: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    ON_LEAVE("On leave"),
    EXPIRING("Expiring soon"),
}

data class GuardDirectoryUiState(
    val guards: List<Guard> = emptyList(),
    val searchText: String = "",
    val filter: GuardListFilter = GuardListFilter.ALL,
    val selectedGuardId: Int? = null,
    val editorOpen: Boolean = false,
    val editorGuardId: Int? = null,
    val deleteGuardId: Int? = null,
    val assignGuardId: Int? = null,
    val formErrors: GuardFormErrors = GuardFormErrors(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isMutating: Boolean = false,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
) {
    val visibleGuards: List<Guard>
        get() = filterGuards(guards, searchText, filter)

    val selectedGuard: Guard?
        get() = guards.firstOrNull { it.id == selectedGuardId }

    val editorGuard: Guard?
        get() = guards.firstOrNull { it.id == editorGuardId }

    val guardPendingDelete: Guard?
        get() = guards.firstOrNull { it.id == deleteGuardId }

    val guardPendingAssignment: Guard?
        get() = guards.firstOrNull { it.id == assignGuardId }
}

internal fun filterGuards(
    guards: List<Guard>,
    searchText: String,
    filter: GuardListFilter,
    today: LocalDate = LocalDate.now(),
): List<Guard> {
    val search = searchText.trim()
    val expiryLimit = today.plusDays(30)
    return guards.filter { guard ->
        val matchesSearch = search.isEmpty() || listOfNotNull(
            guard.id.toString(),
            guard.name,
            guard.email,
            guard.phone,
            guard.licenseNo,
            guard.assignedQueryId?.toString(),
        ).any { it.contains(search, ignoreCase = true) }

        val expiry = guard.licenseExpiry?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val matchesFilter = when (filter) {
            GuardListFilter.ALL -> true
            GuardListFilter.ACTIVE -> guard.status == GuardStatus.ACTIVE
            GuardListFilter.INACTIVE -> guard.status == GuardStatus.INACTIVE
            GuardListFilter.ON_LEAVE -> guard.status == GuardStatus.ON_LEAVE
            GuardListFilter.EXPIRING -> expiry != null && !expiry.isBefore(today) && !expiry.isAfter(expiryLimit)
        }
        matchesSearch && matchesFilter
    }.sortedBy { it.name.lowercase() }
}

@HiltViewModel
class GuardDirectoryViewModel @Inject constructor(
    private val repository: GuardRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GuardDirectoryUiState())
    val uiState: StateFlow<GuardDirectoryUiState> = _uiState.asStateFlow()

    init {
        loadGuards(initialLoad = true)
    }

    fun retry() = loadGuards(initialLoad = true)

    fun refresh() = loadGuards(initialLoad = false)

    fun setSearchText(value: String) {
        _uiState.update { it.copy(searchText = value) }
    }

    fun setFilter(value: GuardListFilter) {
        _uiState.update { it.copy(filter = value) }
    }

    fun selectGuard(id: Int) {
        _uiState.update { it.copy(selectedGuardId = id) }
    }

    fun dismissGuard() {
        if (_uiState.value.isMutating) return
        _uiState.update { it.copy(selectedGuardId = null) }
    }

    fun openCreate() {
        _uiState.update {
            it.copy(editorOpen = true, editorGuardId = null, formErrors = GuardFormErrors())
        }
    }

    fun openEdit(id: Int) {
        _uiState.update {
            it.copy(editorOpen = true, editorGuardId = id, formErrors = GuardFormErrors())
        }
    }

    fun dismissEditor() {
        if (_uiState.value.isMutating) return
        _uiState.update {
            it.copy(editorOpen = false, editorGuardId = null, formErrors = GuardFormErrors())
        }
    }

    fun requestDelete(id: Int) {
        _uiState.update { it.copy(deleteGuardId = id) }
    }

    fun dismissDelete() {
        if (_uiState.value.isMutating) return
        _uiState.update { it.copy(deleteGuardId = null) }
    }

    fun requestAssignment(id: Int) {
        _uiState.update { it.copy(assignGuardId = id) }
    }

    fun dismissAssignment() {
        if (_uiState.value.isMutating) return
        _uiState.update { it.copy(assignGuardId = null) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    fun saveGuard(draft: GuardDraft, photo: GuardPhoto?) {
        if (_uiState.value.isMutating) return
        val errors = validateGuardDraft(draft, photo)
        if (!errors.isValid) {
            _uiState.update { it.copy(formErrors = errors) }
            return
        }

        val editingId = _uiState.value.editorGuardId
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true, formErrors = GuardFormErrors()) }
            val result = if (editingId == null) {
                repository.createGuard(draft, photo)
            } else {
                repository.updateGuard(editingId, draft, photo)
            }
            when (result) {
                is AppResult.Success -> _uiState.update { current ->
                    val saved = result.data
                    val updated = if (editingId == null) {
                        current.guards + saved
                    } else {
                        current.guards.map { if (it.id == saved.id) saved else it }
                    }.sortedBy { it.name.lowercase() }
                    current.copy(
                        guards = updated,
                        selectedGuardId = saved.id,
                        editorOpen = false,
                        editorGuardId = null,
                        isMutating = false,
                        noticeMessage = if (editingId == null) {
                            "${saved.name} was added."
                        } else {
                            "${saved.name} was updated."
                        },
                    )
                }

                is AppResult.Error -> _uiState.update {
                    it.copy(isMutating = false, noticeMessage = result.error.toUserMessage())
                }

                AppResult.Loading -> Unit
            }
        }
    }

    fun confirmDelete() {
        val id = _uiState.value.deleteGuardId ?: return
        if (_uiState.value.isMutating) return
        val name = _uiState.value.guards.firstOrNull { it.id == id }?.name ?: "Guard"
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            when (val result = repository.deleteGuard(id)) {
                is AppResult.Success -> _uiState.update { current ->
                    current.copy(
                        guards = current.guards.filterNot { it.id == id },
                        selectedGuardId = current.selectedGuardId.takeUnless { it == id },
                        deleteGuardId = null,
                        isMutating = false,
                        noticeMessage = "$name was deleted.",
                    )
                }

                is AppResult.Error -> _uiState.update {
                    it.copy(isMutating = false, noticeMessage = result.error.toUserMessage())
                }

                AppResult.Loading -> Unit
            }
        }
    }

    fun assignToQuery(queryId: Int) {
        val guardId = _uiState.value.assignGuardId ?: return
        if (_uiState.value.isMutating) return
        if (queryId <= 0) {
            _uiState.update { it.copy(noticeMessage = "Enter a valid query ID.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isMutating = true) }
            when (val result = repository.assignGuard(guardId, queryId)) {
                is AppResult.Success -> _uiState.update { current ->
                    current.copy(
                        guards = current.guards.map { guard ->
                            if (guard.id == guardId) guard.copy(assignedQueryId = queryId) else guard
                        },
                        assignGuardId = null,
                        isMutating = false,
                        noticeMessage = "Guard assigned to query #$queryId.",
                    )
                }

                is AppResult.Error -> _uiState.update {
                    it.copy(isMutating = false, noticeMessage = result.error.toUserMessage())
                }

                AppResult.Loading -> Unit
            }
        }
    }

    private fun loadGuards(initialLoad: Boolean) {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initialLoad,
                    isRefreshing = !initialLoad,
                    errorMessage = null,
                )
            }
            when (val result = repository.getGuards()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        guards = result.data.sortedBy { guard -> guard.name.lowercase() },
                        isLoading = false,
                        isRefreshing = false,
                    )
                }

                is AppResult.Error -> _uiState.update {
                    val message = result.error.toUserMessage()
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = message.takeIf { _ -> it.guards.isEmpty() },
                        noticeMessage = message.takeIf { _ -> it.guards.isNotEmpty() },
                    )
                }

                AppResult.Loading -> Unit
            }
        }
    }
}
