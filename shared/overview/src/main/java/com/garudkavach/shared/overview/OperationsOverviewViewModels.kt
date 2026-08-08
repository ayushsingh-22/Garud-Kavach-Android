package com.garudkavach.shared.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.api.AdminApi
import com.garudkavach.core.network.api.FinanceApi
import com.garudkavach.core.network.api.GuardManagementApi
import com.garudkavach.core.network.api.QueryApi
import com.garudkavach.core.network.model.AnalyticsResponse
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.FinanceOverview
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.core.network.model.UserDto
import com.garudkavach.core.network.util.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OperationsSnapshot(
    val totalQueries: Int,
    val pendingQueries: Int,
    val inProgressQueries: Int,
    val resolvedQueries: Int,
    val rejectedQueries: Int,
    val totalGuards: Int,
    val activeGuards: Int,
    val inactiveGuards: Int,
    val onLeaveGuards: Int,
    val recentQueries: List<BookingQuery>,
    val analytics: AnalyticsResponse?,
    val totalStaff: Int? = null,
    val finance: FinanceOverview? = null,
)

internal fun buildOperationsSnapshot(
    queries: List<BookingQuery>,
    guards: List<Guard>,
    analytics: AnalyticsResponse? = null,
    staff: List<UserDto>? = null,
    finance: FinanceOverview? = null,
): OperationsSnapshot = OperationsSnapshot(
    totalQueries = queries.size,
    pendingQueries = queries.count { it.status == QueryStatus.PENDING },
    inProgressQueries = queries.count { it.status == QueryStatus.IN_PROGRESS },
    resolvedQueries = queries.count { it.status == QueryStatus.RESOLVED },
    rejectedQueries = queries.count { it.status == QueryStatus.REJECTED },
    totalGuards = guards.size,
    activeGuards = guards.count { it.status == GuardStatus.ACTIVE },
    inactiveGuards = guards.count { it.status == GuardStatus.INACTIVE },
    onLeaveGuards = guards.count { it.status == GuardStatus.ON_LEAVE },
    recentQueries = queries.sortedByDescending { it.submittedAt }.take(5),
    analytics = analytics,
    totalStaff = staff?.size,
    finance = finance,
)

data class OperationsOverviewState(
    val snapshot: OperationsSnapshot? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val warning: String? = null,
)

private fun <T> AppResult<T>.valueOrNull(): T? = (this as? AppResult.Success)?.data
private fun AppResult<*>.errorOrNull(): String? = (this as? AppResult.Error)?.error?.toUserMessage()

@HiltViewModel
class ManagerOverviewViewModel @Inject constructor(
    private val queryApi: QueryApi,
    private val guardApi: GuardManagementApi,
    private val adminApi: AdminApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(OperationsOverviewState())
    val state = _state.asStateFlow()
    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null, warning = null) }
        coroutineScope {
            val queries = async { safeApiCall(dispatchers) { queryApi.getAllQueries() } }
            val guards = async { safeApiCall(dispatchers) { guardApi.listGuards() } }
            val analytics = async { safeApiCall(dispatchers) { adminApi.getAnalytics() } }
            val queryResult = queries.await()
            val guardResult = guards.await()
            val analyticsResult = analytics.await()
            val results: List<AppResult<*>> = listOf(queryResult, guardResult, analyticsResult)
            val successes = results.count { it is AppResult.Success }
            if (successes == 0) {
                _state.update { it.copy(loading = false, error = results.firstNotNullOfOrNull { result -> result.errorOrNull() } ?: "Overview unavailable.") }
            } else {
                _state.update {
                    it.copy(
                        snapshot = buildOperationsSnapshot(queryResult.valueOrNull().orEmpty(), guardResult.valueOrNull().orEmpty(), analyticsResult.valueOrNull()),
                        loading = false,
                        warning = if (successes < results.size) "Some overview data could not be refreshed." else null,
                    )
                }
            }
        }
    }
}

@HiltViewModel
class SuperAdminOverviewViewModel @Inject constructor(
    private val queryApi: QueryApi,
    private val guardApi: GuardManagementApi,
    private val adminApi: AdminApi,
    private val financeApi: FinanceApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(OperationsOverviewState())
    val state = _state.asStateFlow()
    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null, warning = null) }
        coroutineScope {
            val queries = async { safeApiCall(dispatchers) { queryApi.getAllQueries() } }
            val guards = async { safeApiCall(dispatchers) { guardApi.listGuards() } }
            val analytics = async { safeApiCall(dispatchers) { adminApi.getAnalytics() } }
            val staff = async { safeApiCall(dispatchers) { adminApi.getAdminUsers() } }
            val finance = async { safeApiCall(dispatchers) { financeApi.getOverview(YearMonth.now().toString()) } }
            val queryResult = queries.await()
            val guardResult = guards.await()
            val analyticsResult = analytics.await()
            val staffResult = staff.await()
            val financeResult = finance.await()
            val results: List<AppResult<*>> = listOf(queryResult, guardResult, analyticsResult, staffResult, financeResult)
            val successes = results.count { it is AppResult.Success }
            if (successes == 0) {
                _state.update { it.copy(loading = false, error = results.firstNotNullOfOrNull { result -> result.errorOrNull() } ?: "Overview unavailable.") }
            } else {
                _state.update {
                    it.copy(
                        snapshot = buildOperationsSnapshot(
                            queries = queryResult.valueOrNull().orEmpty(),
                            guards = guardResult.valueOrNull().orEmpty(),
                            analytics = analyticsResult.valueOrNull(),
                            staff = staffResult.valueOrNull(),
                            finance = financeResult.valueOrNull(),
                        ),
                        loading = false,
                        warning = if (successes < results.size) "Some overview data could not be refreshed." else null,
                    )
                }
            }
        }
    }
}
