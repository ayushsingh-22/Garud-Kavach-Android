package com.garudkavach.feature.customer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.theme.AccentIndigo
import com.garudkavach.core.designsystem.theme.AccentRose
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.GkAmber
import com.garudkavach.core.designsystem.theme.GkNavy
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.network.model.AssignedGuard
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import java.text.NumberFormat
import java.util.Locale

/** Maps a booking's service type to a distinct color + icon so booking lists and the detail sheet read as more than a wall of grey rows. */
internal fun serviceAccent(serviceType: String): Pair<Color, ImageVector> = when (serviceType) {
    "Bodyguard Services" -> AccentIndigo to Icons.Filled.Shield
    "Transport Security" -> AccentTeal to Icons.Filled.DirectionsCar
    "Corporate Guards" -> GkNavy to Icons.Filled.Business
    "Society Guards" -> AccentViolet to Icons.Filled.Apartment
    "Event Security" -> AccentRose to Icons.Filled.Celebration
    "CCTV Surveillance" -> GkAmber to Icons.Filled.Videocam
    else -> AccentIndigo to Icons.Filled.Assignment
}

private data class AddonInfo(val label: String, val price: Int, val checked: Boolean)

private fun addonsOf(booking: BookingQuery): List<AddonInfo> = listOf(
    AddonInfo("CCTV Camera", 500, booking.cameraRequired),
    AddonInfo("Vehicle", 2_500, booking.vehicleRequired),
    AddonInfo("First Aid Kit", 150, booking.firstAid),
    AddonInfo("Walkie Talkie", 500, booking.walkieTalkie),
    AddonInfo("Bulletproof Vest", 2_000, booking.bulletProof),
    AddonInfo("Fire Safety", 750, booking.fireSafety),
).filter { it.checked }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookingDetailSheet(booking: BookingQuery, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (accentColor, serviceIcon) = serviceAccent(booking.serviceType)
    val addons = addonsOf(booking)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.16f)) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Icon(serviceIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(booking.serviceType, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Reference #${booking.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(booking.status)
            }

            StatusBanner(booking.status)

            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Request details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DetailRow("Guards requested", booking.guardCount)
                DetailRow("Duration", "${booking.durationValue} ${booking.durationType}")
                DetailRow("Submitted", booking.submittedAt.take(10))
                DetailRow("Total cost", currency(booking.cost), valueColor = MaterialTheme.colorScheme.primary, emphasize = true)
            }

            if (booking.message.isNotBlank()) {
                GkCard(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Instructions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(booking.message, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (addons.isNotEmpty()) {
                GkCard(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Equipment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    addons.forEach { addon ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusOnDuty, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(addon.label)
                            }
                            Text("+${currency(addon.price.toDouble())}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (booking.assignedGuards.isNotEmpty()) {
                GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Assigned guards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    booking.assignedGuards.forEach { guard -> AssignedGuardRow(guard) }
                }
            }

            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Contact", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DetailRow("Name", booking.name)
                if (booking.phone.isNotBlank()) DetailRow("Phone", booking.phone)
                if (booking.email.isNotBlank()) DetailRow("Email", booking.email)
            }

            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }
    }
}

@Composable
private fun AssignedGuardRow(guard: AssignedGuard) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(guard.guardName, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusBanner(status: QueryStatus) {
    val (container, foreground, icon, message) = when (status) {
        QueryStatus.PENDING -> BannerSpec(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Filled.HourglassTop,
            "Awaiting review. Our team typically responds within 24 hours.",
        )
        QueryStatus.IN_PROGRESS -> BannerSpec(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Filled.CheckCircle,
            "Security personnel are assigned and currently on duty.",
        )
        QueryStatus.RESOLVED -> BannerSpec(
            StatusOnDuty.copy(alpha = 0.16f),
            StatusOnDuty,
            Icons.Filled.CheckCircle,
            "This service has been completed.",
        )
        QueryStatus.REJECTED -> BannerSpec(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Filled.ErrorOutline,
            "This request was not approved.",
        )
    }
    Surface(shape = RoundedCornerShape(14.dp), color = container) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = foreground)
            Spacer(Modifier.width(10.dp))
            Text(message, color = foreground, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private data class BannerSpec(val container: Color, val foreground: Color, val icon: ImageVector, val message: String)

@Composable
internal fun DetailRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface, emphasize: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            color = valueColor,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
        )
    }
}

private fun currency(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
