package com.garudkavach.feature.guard.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.ws.WsConnectionState
import com.garudkavach.shared.tracking.duty.GuardDutyStatus
import com.garudkavach.shared.tracking.duty.SosState

/** Clock in/out + connection status + SOS — the field-critical controls at the top of Guard Home. */
@Composable
fun GuardDutyCard(
    status: GuardDutyStatus,
    onToggleDuty: () -> Unit,
    onOpenInMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GkCard(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            ConnectionStatusIndicator(status.connectionState, status.isOnDuty)
            Text(
                if (status.isOnDuty) "ON DUTY" else "OFF DUTY",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (status.isOnDuty) StatusOnDuty else StatusOffDuty,
            )
        }

        Button(
            onClick = onToggleDuty,
            modifier = Modifier.fillMaxWidth(),
            colors = if (status.isOnDuty) {
                ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
            } else {
                ButtonDefaults.buttonColors(containerColor = StatusOnDuty)
            },
        ) {
            Text(if (status.isOnDuty) "Clock Out" else "Clock In", style = MaterialTheme.typography.titleMedium)
        }

        status.lastLocation?.let {
            TextButton(onClick = onOpenInMaps) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("  Open last known location in Maps")
            }
        }

        status.actionError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ConnectionStatusIndicator(state: WsConnectionState, isOnDuty: Boolean) {
    val (color, label) = when {
        !isOnDuty -> StatusOffDuty to "Not connected"
        state is WsConnectionState.Connected -> StatusOnDuty to "Live"
        state is WsConnectionState.Connecting -> MaterialTheme.colorScheme.tertiary to "Connecting…"
        state is WsConnectionState.Reconnecting -> MaterialTheme.colorScheme.tertiary to "Reconnecting…"
        else -> StatusSos to "Offline"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Double-tap SOS: first tap arms (shows a countdown + Cancel), second tap within the window
 * confirms and sends — mirrors the Guard PWA's safety UX so a stray tap can't fire an alert.
 */
@Composable
fun GuardSosCard(
    sosState: SosState,
    onTap: () -> Unit,
    onCancel: () -> Unit,
    onAcknowledgeSent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GkCard(
        modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Assertive },
        containerColor = when (sosState) {
            SosState.Sent -> StatusOnDuty.copy(alpha = 0.12f)
            else -> StatusSos.copy(alpha = 0.08f)
        },
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedContent(targetState = sosState, label = "sos-state") { current ->
                when (current) {
                    SosState.Idle -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusSos, modifier = Modifier.size(32.dp))
                        Text("Emergency SOS", fontWeight = FontWeight.Bold)
                        Text(
                            "Tap to alert your supervisor and superadmin with your live location.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onTap, colors = ButtonDefaults.buttonColors(containerColor = StatusSos), modifier = Modifier.fillMaxWidth()) {
                            Text("Send SOS")
                        }
                    }
                    is SosState.Armed -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tap again to confirm SOS", fontWeight = FontWeight.Bold, color = StatusSos)
                        Text("Auto-cancels in ${current.secondsRemaining}s", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onCancel) { Text("Cancel") }
                            Button(onClick = onTap, colors = ButtonDefaults.buttonColors(containerColor = StatusSos)) { Text("Confirm SOS") }
                        }
                    }
                    SosState.Sending -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = StatusSos)
                        Text("Sending SOS…")
                    }
                    SosState.Sent -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SOS sent — help is on the way", fontWeight = FontWeight.Bold, color = StatusOnDuty)
                        TextButton(onClick = onAcknowledgeSent) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}
