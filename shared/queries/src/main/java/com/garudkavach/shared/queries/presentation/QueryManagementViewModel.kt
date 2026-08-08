package com.garudkavach.shared.queries.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.shared.queries.data.QueryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QueryManagementUiState(
    val queries: List<BookingQuery> = emptyList(),
    val searchText: String = "",
    val statusFilter: QueryStatus? = null,
    val selectedQueryId: Int? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val mutatingQueryId: Int? = null,
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
) {
    val visibleQueries: List<BookingQuery>
        get() = filterQueries(queries, searchText, statusFilter)

    val selectedQuery: BookingQuery?
        get() = queries.firstOrNull { it.id == selectedQueryId }
}

internal fun filterQueries(
    queries: List<BookingQuery>,
    searchText: String,
    status: QueryStatus?,
): List<BookingQuery> {
    val search = searchText.trim()
    return queries.filter { query ->
        val matchesStatus = status == null || query.status == status
        val matchesSearch = search.isEmpty() || listOf(
            query.id.toString(),
            query.name,
            query.email,
            query.phone,
            query.serviceType,
        ).any { it.contains(search, ignoreCase = true) }
        matchesStatus && matchesSearch
    }
}

@HiltViewModel
class QueryManagementViewModel @Inject constructor(
    private val repository: QueryRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(QueryManagementUiState())
    val uiState: StateFlow<QueryManagementUiState> = _uiState.asStateFlow()

    init {
        loadQueries(initialLoad = true)
    }

    fun retry() = loadQueries(initialLoad = true)

    fun refresh() = loadQueries(initialLoad = false)

    fun setSearchText(value: String) {
        _uiState.update { it.copy(searchText = value) }
    }

    fun setStatusFilter(value: QueryStatus?) {
        _uiState.update { it.copy(statusFilter = value) }
    }

    fun selectQuery(queryId: Int) {
        _uiState.update { it.copy(selectedQueryId = queryId) }
    }

    fun dismissQuery() {
        _uiState.update { it.copy(selectedQueryId = null) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    fun updateStatus(queryId: Int, status: QueryStatus) {
        if (_uiState.value.mutatingQueryId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingQueryId = queryId) }
            when (val result = repository.updateStatus(queryId, status)) {
                is AppResult.Success -> {
                    val response = result.data
                    _uiState.update { current ->
                        current.copy(
                            queries = current.queries.map { query ->
                                if (query.id != queryId) query else query.copy(
                                    status = status,
                                    assignedGuards = when {
                                        response.guardsRemoved -> emptyList()
                                        response.assignedGuards.isNotEmpty() -> response.assignedGuards
                                        else -> query.assignedGuards
                                    },
                                )
                            },
                            mutatingQueryId = null,
                            noticeMessage = response.autoAssignWarning
                                ?: response.assignMessage
                                ?: "Query #$queryId updated to ${status.displayName}.",
                        )
                    }
                }

                is AppResult.Error -> _uiState.update {
                    it.copy(
                        mutatingQueryId = null,
                        noticeMessage = result.error.toUserMessage(),
                    )
                }

                AppResult.Loading -> Unit
            }
        }
    }

    fun autoAssign(queryId: Int) {
        if (_uiState.value.mutatingQueryId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(mutatingQueryId = queryId) }
            when (val result = repository.autoAssign(queryId)) {
                is AppResult.Success -> _uiState.update { current ->
                    current.copy(
                        queries = current.queries.map { query ->
                            if (query.id == queryId) {
                                query.copy(
                                    status = QueryStatus.RESOLVED,
                                    assignedGuards = result.data.assignedGuards,
                                )
                            } else {
                                query
                            }
                        },
                        mutatingQueryId = null,
                        noticeMessage = result.data.message,
                    )
                }

                is AppResult.Error -> _uiState.update {
                    it.copy(
                        mutatingQueryId = null,
                        noticeMessage = result.error.toUserMessage(),
                    )
                }

                AppResult.Loading -> Unit
            }
        }
    }

    private fun loadQueries(initialLoad: Boolean) {
        if (_uiState.value.isRefreshing || (initialLoad && _uiState.value.isLoading.not() && _uiState.value.queries.isNotEmpty())) {
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initialLoad,
                    isRefreshing = !initialLoad,
                    errorMessage = null,
                )
            }
            when (val result = repository.getQueries()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        queries = result.data,
                        isLoading = false,
                        isRefreshing = false,
                    )
                }

                is AppResult.Error -> _uiState.update {
                    val message = result.error.toUserMessage()
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = message.takeIf { _ -> it.queries.isEmpty() },
                        noticeMessage = message.takeIf { _ -> it.queries.isNotEmpty() },
                    )
                }

                AppResult.Loading -> Unit
            }
        }
    }
}
