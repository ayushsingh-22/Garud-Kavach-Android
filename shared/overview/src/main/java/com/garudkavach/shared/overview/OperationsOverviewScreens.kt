package com.garudkavach.shared.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.garudkavach.core.designsystem.component.AttentionPanel
import com.garudkavach.core.designsystem.component.MetricStrip
import com.garudkavach.core.designsystem.component.OverviewDivider
import com.garudkavach.core.designsystem.component.OverviewHeader
import com.garudkavach.core.designsystem.component.OverviewListItem
import com.garudkavach.core.designsystem.component.OverviewLoading
import com.garudkavach.core.designsystem.component.OverviewMetric
import com.garudkavach.core.designsystem.component.OverviewPartialWarning
import com.garudkavach.core.designsystem.component.OverviewSectionHeader
import com.garudkavach.core.designsystem.component.StatusBreakdown
import com.garudkavach.core.designsystem.component.StatusSegment
import com.garudkavach.core.designsystem.theme.AccentIndigo
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusGeofenceBreach
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ManagerOverviewRoute(
    onOpenQueries: () -> Unit,
    onOpenGuards: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManagerOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OperationsOverviewContent("Manager Overview", state, viewModel::refresh, onOpenQueries, onOpenGuards, null, modifier)
}

@Composable
fun SuperAdminOverviewRoute(
    onOpenQueries: () -> Unit,
    onOpenGuards: () -> Unit,
    onOpenFinance: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SuperAdminOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OperationsOverviewContent("Command Overview", state, viewModel::refresh, onOpenQueries, onOpenGuards, onOpenFinance, modifier)
}

@Composable
private fun OperationsOverviewContent(
    title: String,
    state: OperationsOverviewState,
    refresh: () -> Unit,
    onOpenQueries: () -> Unit,
    onOpenGuards: () -> Unit,
    onOpenFinance: (() -> Unit)?,
    modifier: Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { OverviewHeader(title, "Live operational picture across requests and guards", refresh) }
        if (state.loading && state.snapshot == null) {
            item { OverviewLoading() }
        } else if (state.error != null && state.snapshot == null) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = refresh) { Text("Try again") }
                }
            }
        } else {
            state.warning?.let { warning -> item { OverviewPartialWarning(warning) } }
            state.snapshot?.let { snapshot ->
                item {
                    val hasAttention = snapshot.pendingQueries > 0
                    AttentionPanel(
                        title = if (hasAttention) "Requests need review" else "Operations are current",
                        message = if (hasAttention) "${snapshot.pendingQueries} client request(s) are waiting for a decision." else "No pending client requests require attention.",
                        icon = if (hasAttention) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                        actionLabel = if (hasAttention) "Review requests" else null,
                        onAction = if (hasAttention) onOpenQueries else null,
                        urgent = hasAttention,
                    )
                }
                item {
                    MetricStrip(listOf(
                        OverviewMetric("Active services", snapshot.inProgressQueries.toString(), "In progress", accentColor = SeverityLow),
                        OverviewMetric("Available guards", snapshot.activeGuards.toString(), "of ${snapshot.totalGuards} total", accentColor = StatusOnDuty),
                    ))
                }
                item {
                    MetricStrip(listOf(
                        OverviewMetric("All requests", snapshot.totalQueries.toString(), "${snapshot.resolvedQueries} resolved", accentColor = AccentViolet),
                        OverviewMetric("Top service", snapshot.analytics?.topServices?.firstOrNull()?.service ?: "No data", "By booked value", accentColor = MaterialTheme.colorScheme.tertiary),
                    ))
                }
                if (snapshot.totalStaff != null || snapshot.finance != null) {
                    item { OverviewSectionHeader("Organization") }
                    item {
                        MetricStrip(listOfNotNull(
                            snapshot.totalStaff?.let { OverviewMetric("Staff accounts", it.toString(), "Across office roles", accentColor = AccentIndigo) },
                            snapshot.finance?.let { OverviewMetric("Monthly profit", money(it.profit), "${it.outstandingCount} invoice(s) outstanding", accentColor = AccentTeal) },
                        ))
                    }
                    snapshot.finance?.let { finance ->
                        item {
                            AttentionPanel(
                                title = "Finance position",
                                message = "${money(finance.revenue)} revenue, ${money(finance.expenses)} expenses, ${money(finance.outstandingAmount)} outstanding.",
                                icon = Icons.Filled.Payments,
                                actionLabel = if (onOpenFinance != null) "Open finance" else null,
                                onAction = onOpenFinance,
                            )
                        }
                    }
                }
                item { OverviewSectionHeader("Request status", "Open requests", onOpenQueries) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        StatusBreakdown(
                            listOf(
                                StatusSegment("Pending", snapshot.pendingQueries, StatusGeofenceBreach),
                                StatusSegment("In progress", snapshot.inProgressQueries, SeverityLow),
                                StatusSegment("Resolved", snapshot.resolvedQueries, StatusOnDuty),
                                StatusSegment("Rejected", snapshot.rejectedQueries, StatusSos),
                            ),
                            Modifier.padding(16.dp),
                        )
                    }
                }
                item { OverviewSectionHeader("Guard coverage", "Open guards", onOpenGuards) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        StatusBreakdown(
                            listOf(
                                StatusSegment("Active", snapshot.activeGuards, StatusOnDuty),
                                StatusSegment("Inactive", snapshot.inactiveGuards, StatusOffDuty),
                                StatusSegment("On leave", snapshot.onLeaveGuards, StatusGeofenceBreach),
                            ),
                            Modifier.padding(16.dp),
                        )
                    }
                }
                item { OverviewSectionHeader("Recent requests", "View all", onOpenQueries) }
                if (snapshot.recentQueries.isEmpty()) {
                    item { Text("No client requests yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(snapshot.recentQueries, key = { it.id }) { query ->
                        OverviewListItem(
                            title = query.serviceType,
                            supporting = "${query.name} · Reference #${query.id}",
                            trailing = query.status.displayName,
                            icon = Icons.Filled.Assignment,
                            iconTint = AccentIndigo,
                        )
                        OverviewDivider()
                    }
                }
            }
        }
    }
}

private fun money(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
