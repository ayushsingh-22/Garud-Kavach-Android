package com.garudkavach.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.garudkavach.core.designsystem.motion.pressScale

data class OverviewMetric(val label: String, val value: String, val supporting: String? = null, val accentColor: Color? = null)
data class StatusSegment(val label: String, val count: Int, val color: Color)

@Composable
fun OverviewHeader(
    title: String,
    summary: String,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh overview")
        }
    }
}

@Composable
fun AttentionPanel(
    title: String,
    message: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    urgent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val container = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val foreground = if (urgent) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = container) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = foreground)
                Spacer(Modifier.width(10.dp))
                Text(title, fontWeight = FontWeight.Bold, color = foreground, modifier = Modifier.weight(1f))
            }
            Text(message, color = foreground, style = MaterialTheme.typography.bodyMedium)
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(actionLabel) }
            }
        }
    }
}

@Composable
fun MetricStrip(metrics: List<OverviewMetric>, modifier: Modifier = Modifier) {
    require(metrics.size in 1..2) { "MetricStrip supports one or two metrics" }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            metrics.forEachIndexed { index, metric ->
                if (index > 0) {
                    Box(Modifier.width(1.dp).height(58.dp).background(MaterialTheme.colorScheme.outlineVariant))
                }
                Column(
                    Modifier.weight(1f).padding(horizontal = 16.dp).semantics {
                        contentDescription = "${metric.label}: ${metric.value}${metric.supporting?.let { ", $it" }.orEmpty()}"
                    },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        metric.accentColor?.let { Box(Modifier.size(8.dp).background(it, RoundedCornerShape(50))) }
                        Text(metric.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        metric.value,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = metric.accentColor ?: MaterialTheme.colorScheme.onSurface,
                    )
                    metric.supporting?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun OverviewSectionHeader(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (actionLabel != null && onAction != null) {
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun OverviewListItem(
    title: String,
    supporting: String,
    trailing: String,
    icon: ImageVector,
    iconTint: Color? = null,
    trailingColor: Color? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val rowModifier = if (onClick != null) {
        modifier.fillMaxWidth().padding(vertical = 10.dp)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .pressScale(interactionSource)
    } else {
        modifier.fillMaxWidth().padding(vertical = 10.dp)
    }
    val tint = iconTint ?: MaterialTheme.colorScheme.primary
    Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(12.dp), color = tint.copy(alpha = 0.14f)) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(10.dp).size(20.dp), tint = tint)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            trailing,
            style = MaterialTheme.typography.labelMedium,
            color = trailingColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (trailingColor != null) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun StatusBreakdown(segments: List<StatusSegment>, modifier: Modifier = Modifier) {
    val total = segments.sumOf { it.count }.coerceAtLeast(1)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            segments.filter { it.count > 0 }.forEach { segment ->
                Box(
                    Modifier.weight(segment.count.toFloat() / total).height(10.dp)
                        .background(segment.color, RoundedCornerShape(5.dp)),
                )
            }
        }
        segments.forEach { segment ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).background(segment.color, RoundedCornerShape(50)))
                Spacer(Modifier.width(8.dp))
                Text(segment.label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text(segment.count.toString(), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun OverviewLoading(modifier: Modifier = Modifier) {
    val shade = MaterialTheme.colorScheme.surfaceContainerHigh
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth(0.55f).height(28.dp).background(shade, RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(92.dp).background(shade, RoundedCornerShape(18.dp)))
        Box(Modifier.fillMaxWidth().height(90.dp).background(shade, RoundedCornerShape(14.dp)))
        Box(Modifier.fillMaxWidth().height(180.dp).background(shade, RoundedCornerShape(14.dp)))
    }
}

@Composable
fun OverviewPartialWarning(message: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(message, Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun OverviewDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
