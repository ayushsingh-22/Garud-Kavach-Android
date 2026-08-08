package com.garudkavach.feature.hr.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import com.garudkavach.feature.hr.data.HrRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.NumberFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HrOverviewSnapshot(
    val totalGuards: Int,
    val activeShifts: Int,
    val upcomingShifts: List<Shift>,
    val pendingLeaves: Int,
    val expiringGuards: List<Guard>,
    val payrollTotal: Double,
    val payrollFinalized: Boolean,
)

private fun hrInstant(value: String?): Instant? = value?.let { timestamp ->
    runCatching { Instant.parse(timestamp) }.getOrElse { runCatching { OffsetDateTime.parse(timestamp).toInstant() }.getOrNull() }
}

internal fun buildHrOverview(
    shifts: List<Shift>,
    guards: List<Guard>,
    payroll: List<Payroll>,
    leaves: List<LeaveRequest>,
    expiring: List<Guard>,
    now: Instant,
): HrOverviewSnapshot {
    val active = shifts.count { shift ->
        shift.status == ShiftStatus.IN_PROGRESS ||
            (shift.status == ShiftStatus.SCHEDULED && hrInstant(shift.startTime)?.let { !now.isBefore(it) } == true && hrInstant(shift.endTime)?.let(now::isBefore) == true)
    }
    val upcoming = shifts.filter { it.status == ShiftStatus.SCHEDULED && hrInstant(it.startTime)?.let(now::isBefore) == true }
        .sortedBy { hrInstant(it.startTime) }
        .take(5)
    return HrOverviewSnapshot(
        totalGuards = guards.size,
        activeShifts = active,
        upcomingShifts = upcoming,
        pendingLeaves = leaves.count { it.status.equals("pending", ignoreCase = true) },
        expiringGuards = expiring,
        payrollTotal = payroll.sumOf { it.totalPay },
        payrollFinalized = payroll.isNotEmpty() && payroll.all { it.id != null },
    )
}

data class HrOverviewState(
    val snapshot: HrOverviewSnapshot? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val warning: String? = null,
)

@HiltViewModel
class HrOverviewViewModel @Inject constructor(private val repository: HrRepository) : ViewModel() {
    private val _state = MutableStateFlow(HrOverviewState())
    val state = _state.asStateFlow()
    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null, warning = null) }
        coroutineScope {
            val month = YearMonth.now().toString()
            val shifts = async { repository.getShifts(month) }
            val guards = async { repository.getGuards() }
            val payroll = async { repository.getPayroll(month) }
            val leaves = async { repository.getLeaves() }
            val expiring = async { repository.getExpiringGuards() }
            val shiftResult = shifts.await()
            val guardResult = guards.await()
            val payrollResult = payroll.await()
            val leaveResult = leaves.await()
            val expiringResult = expiring.await()
            val results: List<AppResult<*>> = listOf(shiftResult, guardResult, payrollResult, leaveResult, expiringResult)
            val successes = results.count { it is AppResult.Success }
            if (successes == 0) {
                val message = results.filterIsInstance<AppResult.Error>().firstOrNull()?.error?.toUserMessage() ?: "HR overview unavailable."
                _state.update { it.copy(loading = false, error = message) }
            } else {
                _state.update {
                    it.copy(
                        snapshot = buildHrOverview(
                            (shiftResult as? AppResult.Success)?.data.orEmpty(),
                            (guardResult as? AppResult.Success)?.data.orEmpty(),
                            (payrollResult as? AppResult.Success)?.data.orEmpty(),
                            (leaveResult as? AppResult.Success)?.data.orEmpty(),
                            (expiringResult as? AppResult.Success)?.data.orEmpty(),
                            Instant.now(),
                        ),
                        loading = false,
                        warning = if (successes < results.size) "Some workforce data could not be refreshed." else null,
                    )
                }
            }
        }
    }
}

@Composable
fun HrOverviewRoute(
    onOpenShifts: () -> Unit,
    onOpenLeaves: () -> Unit,
    onOpenPayroll: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HrOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { OverviewHeader("Workforce Overview", "Today’s staffing, leave, and payroll readiness", viewModel::refresh) }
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
                val attention = snapshot.pendingLeaves + snapshot.expiringGuards.size
                item {
                    AttentionPanel(
                        title = if (attention > 0) "Workforce attention" else "Workforce records are current",
                        message = if (attention > 0) "${snapshot.pendingLeaves} leave request(s) pending and ${snapshot.expiringGuards.size} license(s) nearing expiry." else "No pending leave or license-expiry actions.",
                        icon = if (attention > 0) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                        actionLabel = if (snapshot.pendingLeaves > 0) "Review leave requests" else null,
                        onAction = if (snapshot.pendingLeaves > 0) onOpenLeaves else null,
                        urgent = attention > 0,
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Guards", snapshot.totalGuards.toString(), "In directory", accentColor = SeverityLow),
                            OverviewMetric("Active shifts", snapshot.activeShifts.toString(), "Right now", accentColor = StatusOnDuty),
                        ),
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Upcoming", snapshot.upcomingShifts.size.toString(), "Next scheduled shifts", accentColor = AccentTeal),
                            OverviewMetric(
                                "Monthly payroll",
                                money(snapshot.payrollTotal),
                                if (snapshot.payrollFinalized) "Finalized" else "Not finalized",
                                accentColor = AccentViolet,
                            ),
                        ),
                    )
                }
                item { OverviewSectionHeader("Upcoming shifts", "Open schedule", onOpenShifts) }
                if (snapshot.upcomingShifts.isEmpty()) item { Text("No upcoming shifts this month.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(snapshot.upcomingShifts, key = { it.id }) { shift ->
                    OverviewListItem(
                        title = shift.guardName ?: "Guard #${shift.guardId}",
                        supporting = shift.clientName ?: "Client request #${shift.queryId ?: "Not assigned"}",
                        trailing = formatHrTime(shift.startTime),
                        icon = Icons.Filled.Schedule,
                    )
                    OverviewDivider()
                }
                if (snapshot.expiringGuards.isNotEmpty()) {
                    item { OverviewSectionHeader("License expiry") }
                    items(snapshot.expiringGuards.take(4), key = { it.id }) { guard ->
                        OverviewListItem(guard.name, guard.licenseNo ?: "License not provided", guard.licenseExpiry?.take(10) ?: "Unknown", Icons.Filled.EventBusy)
                        OverviewDivider()
                    }
                }
                item { OutlinedButton(onClick = onOpenPayroll, modifier = Modifier.fillMaxWidth()) { Text("Review payroll") } }
            }
        }
    }
}

private fun formatHrTime(value: String?): String = hrInstant(value)?.let {
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a").withZone(ZoneId.systemDefault()).format(it)
} ?: "Not set"

private fun money(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
