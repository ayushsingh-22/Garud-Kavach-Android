package com.garudkavach.shared.audit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.api.AdminApi
import com.garudkavach.core.network.model.AuditLogEntry
import com.garudkavach.core.network.util.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

data class AuditState(
    val logs: List<AuditLogEntry> = emptyList(),
    val search: String = "",
    val loading: Boolean = true,
    val error: String? = null,
    val selected: AuditLogEntry? = null,
) {
    val visible get() = logs.filter { entry ->
        search.isBlank() || listOfNotNull(entry.action, entry.target, entry.userName, entry.userEmail).any { it.contains(search, ignoreCase = true) }
    }
}

@HiltViewModel
class AuditViewModel @Inject constructor(
    private val api: AdminApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(AuditState())
    val state = _state.asStateFlow()

    init { load() }

    fun search(value: String) = _state.update { it.copy(search = value) }
    fun select(entry: AuditLogEntry) = _state.update { it.copy(selected = entry) }
    fun dismiss() = _state.update { it.copy(selected = null) }
    fun retry() = load()

    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = safeApiCall(dispatchers) { api.getAuditLogs() }) {
            is AppResult.Success -> _state.update { it.copy(logs = result.data, loading = false) }
            is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
}

@Composable
fun AuditLogRoute(modifier: Modifier = Modifier, vm: AuditViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        Text(
            "Audit Log",
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = state.search,
            onValueChange = vm::search,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search actions, targets or users") },
            singleLine = true,
        )
        Spacer(Modifier.width(12.dp))
        when {
            state.loading -> GkLoadingState(Modifier.padding(top = 12.dp))
            state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.error!!, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(vm::retry) { Text("Try again") }
                }
            }
            state.visible.isEmpty() -> GkEmptyState("No audit entries found.", Modifier.padding(top = 12.dp))
            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.visible, key = { it.id }) { entry ->
                    AuditRow(entry, onClick = { vm.select(entry) })
                }
            }
        }
    }

    state.selected?.let { entry -> AuditDetailSheet(entry, onDismiss = vm::dismiss) }
}

private data class ActionStyle(val color: Color, val icon: ImageVector)

private fun actionStyle(action: String): ActionStyle = when {
    action.startsWith("create") -> ActionStyle(StatusOnDuty, Icons.Filled.AddCircle)
    action.startsWith("update") -> ActionStyle(SeverityLow, Icons.Filled.Edit)
    action.startsWith("delete") -> ActionStyle(StatusSos, Icons.Filled.Delete)
    action.startsWith("assign") -> ActionStyle(AccentViolet, Icons.Filled.PersonAdd)
    else -> ActionStyle(AccentViolet, Icons.Filled.History)
}

private fun actionLabel(action: String): String = action.replace('_', ' ').split(' ')
    .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

@Composable
private fun AuditRow(entry: AuditLogEntry, onClick: () -> Unit) {
    val style = actionStyle(entry.action)
    GkCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = style.color.copy(alpha = 0.16f)) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(actionLabel(entry.action), fontWeight = FontWeight.SemiBold)
                Text(
                    entry.target,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    "${entry.userName ?: entry.userEmail ?: "System"} · ${formatAuditTime(entry.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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
private fun AuditDetailSheet(entry: AuditLogEntry, onDismiss: () -> Unit) {
    val style = actionStyle(entry.action)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                Surface(shape = CircleShape, color = style.color.copy(alpha = 0.16f)) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(actionLabel(entry.action), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Entry #${entry.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Event", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DetailRow("Target", entry.target)
                DetailRow("Actor", entry.userName ?: entry.userEmail ?: "System")
                DetailRow("Time", formatAuditTime(entry.createdAt))
            }

            val changes = entry.details?.let { flattenJson(it) }.orEmpty()
            GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Change details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (changes.isEmpty()) {
                    Text(
                        "No additional details recorded for this entry.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    changes.forEach { (label, value) -> DetailRow(label, value) }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(value, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

/**
 * The backend logs whatever object it just wrote (a flat guard/query/invoice payload, or `null`
 * for deletes) as free-form JSON — not a structured before/after diff. Flattening it to
 * "Readable Key: value" rows reads far better than dumping raw JSON text, regardless of shape.
 */
private fun flattenJson(element: JsonElement, prefix: String = ""): List<Pair<String, String>> = when (element) {
    is JsonObject -> element.entries.flatMap { (key, value) ->
        val label = if (prefix.isEmpty()) humanizeKey(key) else "$prefix › ${humanizeKey(key)}"
        flattenJson(value, label)
    }
    is JsonArray -> if (element.isEmpty()) {
        listOf(prefix to "None")
    } else {
        element.mapIndexed { index, value -> flattenJson(value, "$prefix #${index + 1}") }.flatten()
    }
    is JsonPrimitive -> listOf(prefix to if (element is JsonNull) "—" else element.content)
    else -> listOf(prefix to element.toString())
}

private fun humanizeKey(key: String): String = key
    .replace('_', ' ')
    .split(' ')
    .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }

private fun formatAuditTime(value: String): String = runCatching {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
}.getOrDefault(value)
