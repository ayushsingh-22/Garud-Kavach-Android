package com.garudkavach.feature.guard.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GuardShiftScheduleRoute(
    modifier: Modifier = Modifier,
    viewModel: GuardShiftsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when {
        state.loading -> GkLoadingState(modifier)
        state.error != null -> GuardRetry(state.error!!, viewModel::retry, modifier)
        state.shifts.isEmpty() -> GkEmptyState("No shifts assigned.", modifier)
        else -> {
            val now = Instant.now()
            val groups = state.shifts.groupBy { groupShift(it, now) }
            LazyColumn(
                modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { Text("Shift Schedule", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
                GuardShiftGroup.entries.forEach { group ->
                    val shifts = groups[group].orEmpty().sortedBy { parseShiftInstant(it.startTime) }
                    if (shifts.isNotEmpty()) {
                        item {
                            Text(
                                when (group) {
                                    GuardShiftGroup.ACTIVE_NOW -> "Active now"
                                    GuardShiftGroup.UPCOMING -> "Upcoming"
                                    GuardShiftGroup.COMPLETED -> "Completed / past"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (group == GuardShiftGroup.ACTIVE_NOW) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        items(shifts, key = { it.id }) { shift -> GuardShiftCard(shift, group == GuardShiftGroup.ACTIVE_NOW) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuardShiftCard(shift: Shift, highlighted: Boolean) {
    GkCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(shift.clientName ?: "Client #${shift.queryId ?: "—"}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            val (container, content) = if (highlighted) {
                StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
            } else {
                shiftStatusColors(shift.status)
            }
            Surface(shape = RoundedCornerShape(50), color = container) {
                Text(
                    if (highlighted) "ON DUTY" else shift.status.displayName,
                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content,
                )
            }
        }
        Text("${formatShiftTime(shift.startTime)} – ${formatShiftTime(shift.endTime)}")
        shiftDuration(shift)?.let { duration ->
            val hours = duration.toMinutes() / 60.0
            Text("${String.format(Locale.US, "%.1f", hours)} hours", style = MaterialTheme.typography.bodySmall)
        }
        if (shift.actualHours > 0) Text("Actual: ${shift.actualHours} h")
    }
}

@Composable
private fun shiftStatusColors(status: ShiftStatus): Pair<Color, Color> = when (status) {
    ShiftStatus.SCHEDULED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    ShiftStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to SeverityLow
    ShiftStatus.COMPLETED -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
    ShiftStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
}

@Composable
fun GuardProfileRoute(
    modifier: Modifier = Modifier,
    viewModel: GuardProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when {
        state.loading -> GkLoadingState(modifier)
        state.error != null -> GuardRetry(state.error!!, viewModel::retry, modifier)
        state.profile == null -> GkEmptyState("Profile unavailable.", modifier)
        else -> GuardProfileContent(state.profile!!, modifier)
    }
}

@Composable
private fun GuardProfileContent(guard: Guard, modifier: Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Guard Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(guard.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Guard #${guard.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val (container, content) = guardStatusColors(guard.status)
                Surface(shape = RoundedCornerShape(50), color = container) {
                    Text(
                        guard.status.displayName,
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = content,
                    )
                }
            }
            ProfileLine("License", guard.licenseNo ?: "Not provided")
            ProfileLine("License expiry", guard.licenseExpiry?.take(10) ?: "Not provided")
            ProfileLine("Hourly rate", NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(guard.hourlyRate))
        }
        GkCard(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Contact", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            ProfileLine("Phone", guard.phone ?: "Not provided")
            ProfileLine("Email", guard.email ?: "Not provided")
            ProfileLine("Address", guard.address ?: "Not provided")
        }
        GkCard {
            com.garudkavach.core.designsystem.theme.GkThemeModePicker()
        }
    }
}

@Composable
private fun guardStatusColors(status: GuardStatus): Pair<Color, Color> = when (status) {
    GuardStatus.ACTIVE -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
    GuardStatus.INACTIVE -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    GuardStatus.ON_LEAVE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(0.42f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(0.58f))
    }
}

@Composable
private fun GuardRetry(message: String, retry: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = retry) { Text("Retry") }
        }
    }
}

private fun formatShiftTime(value: String?): String {
    val instant = parseShiftInstant(value) ?: return "Not set"
    return DateTimeFormatter.ofPattern("dd MMM, hh:mm a").withZone(ZoneId.systemDefault()).format(instant)
}
