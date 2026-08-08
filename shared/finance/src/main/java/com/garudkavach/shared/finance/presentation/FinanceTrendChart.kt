package com.garudkavach.shared.finance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.garudkavach.core.network.model.FinanceTrend
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val MonthLabelKey = ExtraStore.Key<List<String>>()

/** Revenue/expense trend for the "Monthly trend" section of [EnhancedFinanceOverviewRoute]. */
@Composable
fun FinanceTrendChart(trends: List<FinanceTrend>, modifier: Modifier = Modifier) {
    if (trends.isEmpty()) return

    val modelProducer = remember { CartesianChartModelProducer() }
    val revenueColor = MaterialTheme.colorScheme.primary
    val expenseColor = MaterialTheme.colorScheme.error

    LaunchedEffect(trends) {
        modelProducer.runTransaction {
            lineModel {
                series(trends.map { it.revenue })
                series(trends.map { it.expenses })
            }
            extras { it[MonthLabelKey] = trends.map(::monthAbbreviation) }
        }
    }

    val bottomFormatter = remember {
        CartesianValueFormatter { context, x, _ -> context.model.extraStore[MonthLabelKey].getOrElse(x.toInt()) { "" } }
    }
    val startFormatter = remember { CartesianValueFormatter { _, value, _ -> compactMoney(value) } }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    LineCartesianLayer.LineProvider.series(
                        LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill(revenueColor))),
                        LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill(expenseColor))),
                    ),
                ),
                startAxis = VerticalAxis.rememberStart(valueFormatter = startFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = bottomFormatter),
            ),
            modelProducer = modelProducer,
            modifier = Modifier.fillMaxWidth().height(200.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LegendDot(revenueColor, "Revenue")
            LegendDot(expenseColor, "Expenses")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun monthAbbreviation(trend: FinanceTrend): String =
    runCatching { YearMonth.parse(trend.month).month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        .getOrDefault(trend.month)

private fun compactMoney(value: Double): String = when {
    kotlin.math.abs(value) >= 100_000 -> "₹${"%.1f".format(value / 100_000)}L"
    kotlin.math.abs(value) >= 1_000 -> "₹${"%.0f".format(value / 1_000)}K"
    else -> "₹${"%.0f".format(value)}"
}
