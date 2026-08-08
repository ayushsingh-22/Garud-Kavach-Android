package com.garudkavach.feature.customer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.designsystem.component.AttentionPanel
import com.garudkavach.core.designsystem.component.MetricStrip
import com.garudkavach.core.designsystem.component.OverviewDivider
import com.garudkavach.core.designsystem.component.OverviewHeader
import com.garudkavach.core.designsystem.component.OverviewListItem
import com.garudkavach.core.designsystem.component.OverviewLoading
import com.garudkavach.core.designsystem.component.OverviewMetric
import com.garudkavach.core.designsystem.component.OverviewPartialWarning
import com.garudkavach.core.designsystem.component.OverviewSectionHeader
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.CustomerProfile
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.feature.customer.data.CustomerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerOverviewSnapshot(
    val profile: CustomerProfile?,
    val totalBookings: Int,
    val pendingBookings: Int,
    val activeBookings: Int,
    val completedBookings: Int,
    val committedSpend: Double,
    val recentBookings: List<BookingQuery>,
)

internal fun buildCustomerOverview(profile: CustomerProfile?, bookings: List<BookingQuery>) = CustomerOverviewSnapshot(
    profile = profile,
    totalBookings = bookings.size,
    pendingBookings = bookings.count { it.status == QueryStatus.PENDING },
    activeBookings = bookings.count { it.status == QueryStatus.IN_PROGRESS },
    completedBookings = bookings.count { it.status == QueryStatus.RESOLVED },
    committedSpend = bookings.filterNot { it.status == QueryStatus.REJECTED }.sumOf { it.cost },
    recentBookings = bookings.sortedByDescending { it.submittedAt }.take(4),
)

data class CustomerOverviewState(
    val snapshot: CustomerOverviewSnapshot? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val warning: String? = null,
)

@HiltViewModel
class CustomerOverviewViewModel @Inject constructor(private val repository: CustomerRepository) : ViewModel() {
    private val _state = MutableStateFlow(CustomerOverviewState())
    val state = _state.asStateFlow()
    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null, warning = null) }
        coroutineScope {
            val profile = async { repository.getProfile() }
            val bookings = async { repository.getBookings() }
            val profileResult = profile.await()
            val bookingResult = bookings.await()
            if (profileResult is AppResult.Error && bookingResult is AppResult.Error) {
                _state.update { it.copy(loading = false, error = bookingResult.error.toUserMessage()) }
            } else {
                _state.update {
                    it.copy(
                        snapshot = buildCustomerOverview(
                            (profileResult as? AppResult.Success)?.data,
                            (bookingResult as? AppResult.Success)?.data.orEmpty(),
                        ),
                        loading = false,
                        warning = if (profileResult is AppResult.Error || bookingResult is AppResult.Error) "Some account data could not be refreshed." else null,
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerOverviewRoute(
    onNewBooking: () -> Unit,
    onOpenBookings: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomerOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedBooking by remember { mutableStateOf<BookingQuery?>(null) }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            val name = state.snapshot?.profile?.name?.substringBefore(' ')?.takeIf(String::isNotBlank)
            OverviewHeader(if (name == null) "Service Overview" else "Welcome, $name", "Your security requests and current service status", viewModel::refresh)
        }
        if (state.loading && state.snapshot == null) {
            item { OverviewLoading() }
        } else if (state.error != null && state.snapshot == null) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = viewModel::refresh) { Text("Try again") }
                }
            }
        } else {
            state.warning?.let { item { OverviewPartialWarning(it) } }
            state.snapshot?.let { snapshot ->
                item {
                    val message = when {
                        snapshot.activeBookings > 0 -> "${snapshot.activeBookings} security service(s) are currently in progress."
                        snapshot.pendingBookings > 0 -> "${snapshot.pendingBookings} request(s) are waiting for review."
                        else -> "Request trained security personnel whenever you need coverage."
                    }
                    AttentionPanel(
                        title = when {
                            snapshot.activeBookings > 0 -> "Protection in progress"
                            snapshot.pendingBookings > 0 -> "Request under review"
                            else -> "Ready when you are"
                        },
                        message = message,
                        icon = when {
                            snapshot.activeBookings > 0 -> Icons.Filled.CheckCircle
                            snapshot.pendingBookings > 0 -> Icons.Filled.HourglassTop
                            else -> Icons.Filled.AddCircle
                        },
                        actionLabel = if (snapshot.activeBookings + snapshot.pendingBookings > 0) "Track bookings" else "New booking",
                        onAction = if (snapshot.activeBookings + snapshot.pendingBookings > 0) onOpenBookings else onNewBooking,
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Active", snapshot.activeBookings.toString(), "Services in progress", accentColor = SeverityLow),
                            OverviewMetric("Pending", snapshot.pendingBookings.toString(), "Awaiting review", accentColor = MaterialTheme.colorScheme.tertiary),
                        ),
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Completed", snapshot.completedBookings.toString(), "Resolved services", accentColor = StatusOnDuty),
                            OverviewMetric("Committed", money(snapshot.committedSpend), "Excludes rejected requests", accentColor = AccentViolet),
                        ),
                    )
                }
                item { OverviewSectionHeader("Recent bookings", "View all", onOpenBookings) }
                if (snapshot.recentBookings.isEmpty()) {
                    item { Text("No bookings yet. Start with a new security request.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(snapshot.recentBookings, key = { it.id }) { booking ->
                        val (accentColor, serviceIcon) = serviceAccent(booking.serviceType)
                        OverviewListItem(
                            title = booking.serviceType,
                            supporting = "Reference #${booking.id} · ${booking.guardCount} guard(s)",
                            trailing = booking.status.displayName,
                            icon = serviceIcon,
                            iconTint = accentColor,
                            trailingColor = statusColor(booking.status),
                            onClick = { selectedBooking = booking },
                        )
                        OverviewDivider()
                    }
                }
                item { OutlinedButton(onClick = onOpenProfile, modifier = Modifier.fillMaxWidth()) { Text("Review contact details") } }
            }
        }
    }
    selectedBooking?.let { booking -> BookingDetailSheet(booking, onDismiss = { selectedBooking = null }) }
}

private fun money(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)

@Composable
private fun statusColor(status: QueryStatus): Color = when (status) {
    QueryStatus.PENDING -> MaterialTheme.colorScheme.tertiary
    QueryStatus.IN_PROGRESS -> SeverityLow
    QueryStatus.RESOLVED -> StatusOnDuty
    QueryStatus.REJECTED -> MaterialTheme.colorScheme.error
}
