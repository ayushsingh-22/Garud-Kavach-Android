package com.garudkavach.core.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.model.AppNotification
import com.garudkavach.core.network.model.NotificationType

/** Bell + unread badge for a scaffold's top-bar `actions`; opens the unread list in a sheet on tap. */
@Composable
fun NotificationBell(modifier: Modifier = Modifier, viewModel: NotificationCenterViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }

    IconButton(
        onClick = { open = true; viewModel.refresh() },
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        BadgedBox(badge = { if (state.unreadCount > 0) Badge { Text(state.unreadCount.coerceAtMost(99).toString()) } }) {
            Icon(
                Icons.Filled.Notifications,
                contentDescription = if (state.unreadCount > 0) "Notifications, ${state.unreadCount} unread" else "Notifications",
            )
        }
    }

    if (open) {
        NotificationSheet(
            state = state,
            onDismiss = { open = false },
            onMarkRead = viewModel::markRead,
            onMarkAllRead = viewModel::markAllRead,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationSheet(
    state: NotificationCenterState,
    onDismiss: () -> Unit,
    onMarkRead: (Int) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Notifications", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (state.notifications.isNotEmpty()) {
                    TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
                }
            }

            when {
                state.loading && state.notifications.isEmpty() -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.error != null && state.notifications.isEmpty() -> Text(state.error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(24.dp))
                state.notifications.isEmpty() -> GkEmptyState("You're all caught up.", modifier = Modifier.height(140.dp))
                else -> LazyColumn(Modifier.fillMaxWidth().height(420.dp)) {
                    items(state.notifications, key = { it.id }) { notification ->
                        NotificationRow(notification, onClick = { onMarkRead(notification.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val (icon, tint) = notificationVisuals(notification.type)
        Box(Modifier.background(tint.copy(alpha = 0.15f), CircleShape).padding(8.dp)) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Column(Modifier.weight(1f)) {
            Text(notification.message, style = MaterialTheme.typography.bodyMedium)
            Text(notification.createdAt.take(16).replace('T', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun notificationVisuals(type: NotificationType) = when (type) {
    NotificationType.SOS -> Icons.Filled.Warning to StatusSos
    NotificationType.ERROR -> Icons.Filled.Error to StatusSos
    NotificationType.WARNING -> Icons.Filled.Warning to com.garudkavach.core.designsystem.theme.SeverityMedium
    NotificationType.SUCCESS -> Icons.Filled.CheckCircle to com.garudkavach.core.designsystem.theme.StatusOnDuty
    NotificationType.INFO -> Icons.Filled.Info to com.garudkavach.core.designsystem.theme.SeverityLow
}
