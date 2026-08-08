package com.garudkavach.feature.guard.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.Shift
import com.garudkavach.feature.guard.data.GuardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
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

data class GuardHomeSnapshot(
    val profile: Guard?,
    val currentShift: Shift?,
    val upcomingShifts: List<Shift>,
    val completedShifts: Int,
    val workedHours: Double,
)

internal fun buildGuardHome(profile: Guard?, shifts: List<Shift>, now: Instant): GuardHomeSnapshot {
    val current = shifts.firstOrNull { groupShift(it, now) == GuardShiftGroup.ACTIVE_NOW }
    val upcoming = shifts.filter { groupShift(it, now) == GuardShiftGroup.UPCOMING }.sortedBy { parseShiftInstant(it.startTime) }
    return GuardHomeSnapshot(
        profile = profile,
        currentShift = current,
        upcomingShifts = upcoming,
        completedShifts = shifts.count { groupShift(it, now) == GuardShiftGroup.COMPLETED },
        workedHours = shifts.sumOf { it.actualHours },
    )
}

data class GuardHomeState(
    val snapshot: GuardHomeSnapshot? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val warning: String? = null,
)

@HiltViewModel
class GuardHomeViewModel @Inject constructor(private val repository: GuardRepository) : ViewModel() {
    private val _state = MutableStateFlow(GuardHomeState())
    val state = _state.asStateFlow()
    init { refresh() }

    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null, warning = null) }
        coroutineScope {
            val profile = async { repository.getProfile() }
            val shifts = async { repository.getShifts() }
            val profileResult = profile.await()
            val shiftResult = shifts.await()
            if (profileResult is AppResult.Error && shiftResult is AppResult.Error) {
                _state.update { it.copy(loading = false, error = shiftResult.error.toUserMessage()) }
            } else {
                _state.update {
                    it.copy(
                        snapshot = buildGuardHome(
                            (profileResult as? AppResult.Success)?.data,
                            (shiftResult as? AppResult.Success)?.data.orEmpty(),
                            Instant.now(),
                        ),
                        loading = false,
                        warning = if (profileResult is AppResult.Error || shiftResult is AppResult.Error) "Some duty data could not be refreshed." else null,
                    )
                }
            }
        }
    }
}

@Composable
fun GuardHomeRoute(
    onOpenShifts: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GuardHomeViewModel = hiltViewModel(),
    dutyViewModel: GuardDutyViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dutyStatus by dutyViewModel.status.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val backgroundLocationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        dutyViewModel.toggleDuty()
    }
    val foregroundPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val locationGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!locationGranted) return@rememberLauncherForActivityResult
        val needsBackground = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
        if (needsBackground) {
            backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            dutyViewModel.toggleDuty()
        }
    }

    fun requestDutyToggle() {
        val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasLocation || dutyStatus.isOnDuty) {
            dutyViewModel.toggleDuty()
        } else {
            val permissions = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
            }
            foregroundPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            GuardDutyCard(
                status = dutyStatus,
                onToggleDuty = ::requestDutyToggle,
                onOpenInMaps = {
                    dutyStatus.lastLocation?.let { loc ->
                        val uri = Uri.parse("geo:${loc.lat},${loc.lng}?q=${loc.lat},${loc.lng}")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                },
            )
        }
        item {
            GuardSosCard(
                sosState = dutyStatus.sosState,
                onTap = dutyViewModel::onSosButtonTap,
                onCancel = dutyViewModel::cancelSos,
                onAcknowledgeSent = dutyViewModel::acknowledgeSosSent,
            )
        }
        item {
            val firstName = state.snapshot?.profile?.name?.substringBefore(' ')
            OverviewHeader(if (firstName.isNullOrBlank()) "Duty Overview" else "Hello, $firstName", "Your current duty status and upcoming assignments", viewModel::refresh)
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
                val current = snapshot.currentShift
                val next = snapshot.upcomingShifts.firstOrNull()
                item {
                    AttentionPanel(
                        title = when {
                            current != null -> "You are scheduled now"
                            next != null -> "Next assignment"
                            else -> "No upcoming assignment"
                        },
                        message = when {
                            current != null -> "${current.clientName ?: "Client request #${current.queryId ?: "Not assigned"}"}, until ${dutyTime(current.endTime)}."
                            next != null -> "${next.clientName ?: "Client request #${next.queryId ?: "Not assigned"}"}, ${dutyTime(next.startTime)}."
                            else -> "Your schedule is clear. Refresh later for new assignments."
                        },
                        icon = when {
                            current != null -> Icons.Filled.Shield
                            next != null -> Icons.Filled.Schedule
                            else -> Icons.Filled.CheckCircle
                        },
                        actionLabel = if (current != null || next != null) "Open schedule" else null,
                        onAction = if (current != null || next != null) onOpenShifts else null,
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Upcoming", snapshot.upcomingShifts.size.toString(), "Assigned shifts", accentColor = SeverityLow),
                            OverviewMetric("Completed", snapshot.completedShifts.toString(), "Recent history", accentColor = StatusOnDuty),
                        ),
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Worked hours", String.format(Locale.US, "%.1f", snapshot.workedHours), "Recorded by HR", accentColor = AccentTeal),
                            OverviewMetric("Account", snapshot.profile?.status?.displayName ?: "Unavailable", "Guard status"),
                        ),
                    )
                }
                item { OverviewSectionHeader("Upcoming schedule", "View all", onOpenShifts) }
                if (snapshot.upcomingShifts.isEmpty()) {
                    item { Text("No upcoming shifts assigned.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(snapshot.upcomingShifts.take(4), key = { it.id }) { shift ->
                        OverviewListItem(
                            title = shift.clientName ?: "Client request #${shift.queryId ?: "Not assigned"}",
                            supporting = shiftDuration(shift)?.let { "${it.toMinutes() / 60.0} hours" } ?: "Duration unavailable",
                            trailing = dutyTime(shift.startTime),
                            icon = Icons.Filled.Schedule,
                        )
                        OverviewDivider()
                    }
                }
                snapshot.profile?.licenseExpiry?.let { expiry ->
                    item {
                        AttentionPanel(
                            title = "License record",
                            message = "License ${snapshot.profile.licenseNo ?: "not provided"}, expires ${expiry.take(10)}.",
                            icon = Icons.Filled.WarningAmber,
                            actionLabel = "View profile",
                            onAction = onOpenProfile,
                        )
                    }
                }
            }
        }
    }
}

private fun dutyTime(value: String?): String = parseShiftInstant(value)?.let {
    DateTimeFormatter.ofPattern("dd MMM, hh:mm a").withZone(ZoneId.systemDefault()).format(it)
} ?: "Time not set"
