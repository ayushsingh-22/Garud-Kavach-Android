package com.garudkavach.shared.guards.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.OverviewLoading
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.model.GuardLocation
import com.garudkavach.core.network.model.Incident
import com.garudkavach.core.network.ws.WsConnectionState
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

@Composable
fun GuardTrackingRoute(
    modifier: Modifier = Modifier,
    viewModel: GuardTrackingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Guard Tracking", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                ConnectionPill(state.connectionState)
            }
        }

        if (state.sosGuards.isNotEmpty()) {
            item { Text("Active SOS", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusSos) }
            items(state.sosGuards, key = { "sos-${it.guardId}" }) { guard ->
                val report = state.latestSosIncidentFor(guard.guardId)
                SosBanner(
                    guard,
                    acknowledging = state.acknowledgingGuardId == guard.guardId,
                    onAcknowledge = { viewModel.acknowledgeSos(guard.guardId) },
                    onViewReport = report?.let { { viewModel.openIncident(it.id) } },
                )
            }
        }

        item { Text("On duty (${state.onDutyGuards.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (state.isLoading && state.guards.isEmpty()) {
            item { OverviewLoading() }
        } else if (state.onDutyGuards.isEmpty()) {
            item { GkEmptyState("No guards currently on duty.") }
        } else {
            items(state.onDutyGuards, key = { "on-${it.guardId}" }) { GuardLiveRow(it) }
        }

        if (state.offDutyGuards.isNotEmpty()) {
            item { Text("Recently connected, off duty", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(state.offDutyGuards, key = { "off-${it.guardId}" }) { GuardLiveRow(it) }
        }

        if (state.incidents.isNotEmpty()) {
            item { Text("Incident feed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(state.incidents, key = { it.id }) { incident ->
                IncidentRow(incident, onClick = { viewModel.openIncident(incident.id) })
            }
        }

        state.errorMessage?.let { message ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = viewModel::retry) { Text("Try again") }
                }
            }
        }
    }

    state.selectedIncident?.let { incident ->
        IncidentDetailDialog(incident, onDismiss = viewModel::dismissIncident)
    }
}

@Composable
private fun ConnectionPill(state: WsConnectionState) {
    val (color, label) = when (state) {
        is WsConnectionState.Connected -> StatusOnDuty to "Live"
        is WsConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary to "Connecting…"
        is WsConnectionState.Reconnecting -> MaterialTheme.colorScheme.tertiary to "Reconnecting…"
        is WsConnectionState.Disconnected -> StatusOffDuty to "Offline"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SosBanner(guard: GuardLocation, acknowledging: Boolean, onAcknowledge: () -> Unit, onViewReport: (() -> Unit)?) {
    GkCard(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Assertive },
        containerColor = StatusSos.copy(alpha = 0.12f),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(guard.guardName.ifBlank { "Guard #${guard.guardId}" }, fontWeight = FontWeight.Bold, color = StatusSos)
                Text("Emergency SOS active", style = MaterialTheme.typography.bodySmall)
            }
            Button(onClick = onAcknowledge, enabled = !acknowledging, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = StatusSos)) {
                if (acknowledging) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onError)
                } else {
                    Text("Acknowledge")
                }
            }
        }
        if (onViewReport != null) {
            TextButton(onClick = onViewReport, modifier = Modifier.fillMaxWidth()) { Text("View report") }
        } else {
            Text(
                "Report syncing…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun GuardLiveRow(guard: GuardLocation) {
    GkCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val statusColor = when {
                guard.severity == "sos" -> StatusSos
                guard.clockedIn && guard.inGeofence == false -> com.garudkavach.core.designsystem.theme.StatusGeofenceBreach
                guard.clockedIn -> StatusOnDuty
                else -> StatusOffDuty
            }
            Box(Modifier.size(10.dp).background(statusColor, CircleShape))
            Column(Modifier.weight(1f)) {
                Text(guard.guardName.ifBlank { "Guard #${guard.guardId}" }, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        guard.severity == "sos" -> "On duty — SOS active"
                        guard.clockedIn && guard.inGeofence == false -> "On duty — outside geofence"
                        guard.clockedIn -> "On duty"
                        else -> "Off duty"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (guard.severity == "sos") StatusSos else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun IncidentRow(incident: Incident, onClick: () -> Unit) {
    GkCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(incident.title, fontWeight = FontWeight.SemiBold)
            Text(incident.severity.name, color = severityColor(incident.severity.name), style = MaterialTheme.typography.labelMedium)
        }
        Text(incident.guardName ?: "Guard #${incident.guardId ?: "—"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        incident.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncidentDetailDialog(incident: Incident, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(incident.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    incident.severity.name,
                    color = severityColor(incident.severity.name),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                incident.guardName ?: "Guard #${incident.guardId ?: "—"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatIncidentTimestamp(incident.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            incident.photoUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = "Incident photo",
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            GkCard(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    incident.description?.takeIf { it.isNotBlank() } ?: "No description provided.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (incident.lat != null && incident.lng != null) {
                GkCard(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Location", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${incident.lat}, ${incident.lng}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private fun formatIncidentTimestamp(value: String): String = runCatching {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
}.getOrDefault(value)

@Composable
private fun severityColor(name: String) = when (name.uppercase()) {
    "SOS" -> StatusSos
    "HIGH" -> com.garudkavach.core.designsystem.theme.SeverityHigh
    "MEDIUM" -> com.garudkavach.core.designsystem.theme.SeverityMedium
    else -> com.garudkavach.core.designsystem.theme.SeverityLow
}
