package com.garudkavach.shared.finance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.garudkavach.core.designsystem.component.OverviewSectionHeader
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale

@Composable
fun EnhancedFinanceOverviewRoute(
    modifier: Modifier = Modifier,
    viewModel: FinanceOverviewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { OverviewHeader("Finance Overview", "Cash position and profitability for ${state.month}", viewModel::retry) }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { viewModel.setMonth(YearMonth.parse(state.month).minusMonths(1).toString()) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                }
                Text(state.month, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { viewModel.setMonth(YearMonth.parse(state.month).plusMonths(1).toString()) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                }
            }
        }
        if (state.loading && state.data == null) {
            item { OverviewLoading() }
        } else if (state.error != null && state.data == null) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = viewModel::retry) { Text("Try again") }
                }
            }
        } else {
            state.data?.let { data ->
                item {
                    AttentionPanel(
                        title = if (data.outstandingCount > 0) "Collection follow-up" else "Collections are current",
                        message = if (data.outstandingCount > 0) "${data.outstandingCount} invoice(s), ${overviewMoney(data.outstandingAmount)} outstanding." else "No invoice balance is currently outstanding.",
                        icon = if (data.outstandingCount > 0) Icons.Filled.WarningAmber else Icons.Filled.CheckCircle,
                        urgent = data.outstandingCount > 0,
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric("Revenue", overviewMoney(data.revenue), "For ${data.currentMonth}", accentColor = StatusOnDuty),
                            OverviewMetric("Expenses", overviewMoney(data.expenses), "Recorded costs", accentColor = StatusSos),
                        ),
                    )
                }
                item {
                    MetricStrip(
                        listOf(
                            OverviewMetric(
                                "Net profit",
                                overviewMoney(data.profit),
                                if (data.profit >= 0) "Positive position" else "Loss position",
                                accentColor = if (data.profit >= 0) StatusOnDuty else StatusSos,
                            ),
                            OverviewMetric("Collected", overviewMoney(data.totalCollected), "All-time receipts", accentColor = AccentTeal),
                        ),
                    )
                }
                item { OverviewSectionHeader("Monthly trend") }
                if (data.trends.isEmpty()) {
                    item { Text("No revenue trend is available yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    item { FinanceTrendChart(data.trends, modifier = Modifier.fillMaxWidth()) }
                    items(data.trends, key = { it.month }) { trend ->
                        OverviewListItem(
                            title = trend.month,
                            supporting = "${overviewMoney(trend.revenue)} revenue · ${overviewMoney(trend.expenses)} expenses",
                            trailing = overviewMoney(trend.profit),
                            icon = if (trend.profit >= 0) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                            iconTint = if (trend.profit >= 0) StatusOnDuty else StatusSos,
                        )
                        OverviewDivider()
                    }
                }
                item { OverviewSectionHeader("Recent transactions") }
                if (data.recentTransactions.isEmpty()) {
                    item { Text("No recent transactions.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(data.recentTransactions.take(5), key = { "${it.type}-${it.id}" }) { transaction ->
                        OverviewListItem(
                            title = transaction.description,
                            supporting = "${transaction.category} · ${transaction.status}",
                            trailing = overviewMoney(transaction.amount),
                            icon = Icons.Filled.ReceiptLong,
                            iconTint = AccentTeal,
                        )
                        OverviewDivider()
                    }
                }
            }
        }
    }
}

private fun overviewMoney(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
