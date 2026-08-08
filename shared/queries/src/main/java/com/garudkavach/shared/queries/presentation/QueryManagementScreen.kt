package com.garudkavach.shared.queries.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun QueryManagementRoute(
    modifier: Modifier = Modifier,
    viewModel: QueryManagementViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.noticeMessage) {
        state.noticeMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.dismissNotice()
        }
    }

    QueryManagementScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onSearchChange = viewModel::setSearchText,
        onStatusFilterChange = viewModel::setStatusFilter,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onQueryClick = viewModel::selectQuery,
        onDismissQuery = viewModel::dismissQuery,
        onUpdateStatus = viewModel::updateStatus,
        onAutoAssign = viewModel::autoAssign,
        modifier = modifier,
    )
}

@Composable
internal fun QueryManagementScreen(
    state: QueryManagementUiState,
    snackbarHostState: SnackbarHostState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (QueryStatus?) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onQueryClick: (Int) -> Unit,
    onDismissQuery: () -> Unit,
    onUpdateStatus: (Int, QueryStatus) -> Unit,
    onAutoAssign: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        when {
            state.isLoading -> GkLoadingState(Modifier.padding(contentPadding))
            state.errorMessage != null -> QueryErrorState(
                message = state.errorMessage,
                onRetry = onRetry,
                modifier = Modifier.padding(contentPadding),
            )

            else -> QueryList(
                state = state,
                onSearchChange = onSearchChange,
                onStatusFilterChange = onStatusFilterChange,
                onRefresh = onRefresh,
                onQueryClick = onQueryClick,
                modifier = Modifier.padding(contentPadding),
            )
        }
    }

    state.selectedQuery?.let { query ->
        QueryDetailDialog(
            query = query,
            isWorking = state.mutatingQueryId == query.id,
            onDismiss = onDismissQuery,
            onUpdateStatus = { onUpdateStatus(query.id, it) },
            onAutoAssign = { onAutoAssign(query.id) },
        )
    }
}

@Composable
private fun QueryList(
    state: QueryManagementUiState,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (QueryStatus?) -> Unit,
    onRefresh: () -> Unit,
    onQueryClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Query Management", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${state.visibleQueries.size} of ${state.queries.size} requests",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh queries")
                }
            }
        }

        OutlinedTextField(
            value = state.searchText,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true,
            label = { Text("Search requests") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (state.searchText.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            } else {
                null
            },
        )

        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = state.statusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("All") },
                )
            }
            items(QueryStatus.entries) { status ->
                FilterChip(
                    selected = state.statusFilter == status,
                    onClick = { onStatusFilterChange(status) },
                    label = { Text(status.displayName) },
                )
            }
        }

        if (state.visibleQueries.isEmpty()) {
            GkEmptyState(
                message = if (state.queries.isEmpty()) {
                    "No service requests yet."
                } else {
                    "No requests match the current filters."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.visibleQueries, key = { it.id }) { query ->
                    QueryCard(query = query, onClick = { onQueryClick(query.id) })
                }
            }
        }
    }
}

@Composable
private fun QueryCard(query: BookingQuery, onClick: () -> Unit) {
    val (_, contentTint) = queryStatusColors(query.status)
    GkCard(Modifier.fillMaxWidth(), onClick = onClick, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = contentTint.copy(alpha = 0.16f)) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Assignment, contentDescription = null, tint = contentTint, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "#${query.id} · ${query.name}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            QueryStatusBadge(query.status)
        }
        Text(query.serviceType, style = MaterialTheme.typography.bodyLarge)
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                "${query.guardCount} guard(s) · ${query.durationValue} ${query.durationType}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatCurrency(query.cost),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = formatSubmittedAt(query.submittedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueryDetailDialog(
    query: BookingQuery,
    isWorking: Boolean,
    onDismiss: () -> Unit,
    onUpdateStatus: (QueryStatus) -> Unit,
    onAutoAssign: () -> Unit,
) {
    val (_, contentTint) = queryStatusColors(query.status)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isWorking) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = contentTint.copy(alpha = 0.16f)) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Assignment, contentDescription = null, tint = contentTint, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Request #${query.id}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(query.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                QueryStatusBadge(query.status)
            }

            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Request details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                QueryDetailRow("Service", query.serviceType)
                QueryDetailRow("Contact", listOf(query.email, query.phone).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Not provided" })
                QueryDetailRow("Deployment", "${query.guardCount} guard(s) for ${query.durationValue} ${query.durationType}")
                QueryDetailRow("Submitted", formatSubmittedAt(query.submittedAt))
                QueryDetailRow("Estimated cost", formatCurrency(query.cost), valueColor = MaterialTheme.colorScheme.primary)
                if (query.message.isNotBlank()) QueryDetailRow("Message", query.message)
                val equipment = query.requiredEquipment()
                if (equipment.isNotEmpty()) QueryDetailRow("Equipment", equipment.joinToString(", "))
                QueryDetailRow(
                    "Assigned guards",
                    query.assignedGuards.joinToString { it.guardName }.ifBlank { "None assigned" },
                )
            }

            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Change status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QueryStatus.entries) { status ->
                        FilterChip(
                            selected = query.status == status,
                            enabled = !isWorking && query.status != status,
                            onClick = { onUpdateStatus(status) },
                            label = { Text(status.displayName) },
                        )
                    }
                }

                if (query.assignedGuards.isEmpty() && query.status != QueryStatus.REJECTED) {
                    Button(
                        onClick = onAutoAssign,
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Auto-assign available guards")
                    }
                }
            }

            OutlinedButton(onClick = onDismiss, enabled = !isWorking, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }
    }
}

@Composable
private fun QueryDetailRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
private fun queryStatusColors(status: QueryStatus): Pair<Color, Color> = when (status) {
    QueryStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    QueryStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    QueryStatus.RESOLVED -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
    QueryStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
}

@Composable
private fun QueryStatusBadge(status: QueryStatus) {
    val (container, content) = queryStatusColors(status)
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50)) {
        Text(
            text = status.displayName,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun QueryErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onRetry) { Text("Try again") }
        }
    }
}

private fun BookingQuery.requiredEquipment(): List<String> = buildList {
    if (cameraRequired) add("Camera")
    if (vehicleRequired) add("Vehicle")
    if (firstAid) add("First aid")
    if (walkieTalkie) add("Walkie-talkie")
    if (bulletProof) add("Bulletproof vest")
    if (fireSafety) add("Fire safety")
}

private fun formatCurrency(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)

private fun formatSubmittedAt(value: String): String = runCatching {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
}.getOrDefault(value)
