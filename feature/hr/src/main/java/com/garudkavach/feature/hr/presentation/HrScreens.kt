package com.garudkavach.feature.hr.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.util.Locale

@Composable
fun ShiftScheduleRoute(modifier: Modifier = Modifier, viewModel: ShiftViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) { state.notice?.let { snack.showSnackbar(it); viewModel.dismissNotice() } }
    Scaffold(modifier, snackbarHost = { SnackbarHost(snack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ScreenHeader("Shift Scheduling", state.month, viewModel::setMonth, viewModel::openCreate)
            when {
                state.isLoading -> GkLoadingState()
                state.error != null -> ErrorContent(state.error!!, viewModel::retry)
                state.shifts.isEmpty() -> GkEmptyState("No shifts for ${state.month}.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.shifts, key = { it.id }) { shift -> ShiftCard(shift) { viewModel.openEdit(shift.id) } }
                }
            }
        }
    }
    if (state.editorOpen) {
        val shift = state.shifts.firstOrNull { it.id == state.editingId }
        ShiftEditor(shift, state.guards.map { it.id to it.name }, state.isSaving, viewModel::dismissEditor, viewModel::save)
    }
}

@Composable
private fun ScreenHeader(title: String, month: String, onMonth: (String) -> Unit, onAdd: (() -> Unit)? = null) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(month, onMonth, Modifier.weight(1f), label = { Text("Month (YYYY-MM)") }, singleLine = true)
            if (onAdd != null) {
                Spacer(Modifier.width(10.dp))
                Button(onClick = onAdd) { Text("Add") }
            }
        }
    }
}

@Composable
private fun ShiftCard(shift: Shift, onEdit: () -> Unit) {
    GkCard(onClick = onEdit, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(shift.guardName ?: "Guard #${shift.guardId}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            StatusChip(shift.status.displayName, shiftStatusColors(shift.status))
        }
        Text("Query #${shift.queryId ?: "—"} · ${shift.clientName ?: "No client name"}")
        Text("${formatTime(shift.startTime)} — ${formatTime(shift.endTime)}", style = MaterialTheme.typography.bodySmall)
        if (shift.actualHours > 0) Text("Worked ${shift.actualHours}h · OT ${shift.overtimeHours}h", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun shiftStatusColors(status: ShiftStatus): Pair<Color, Color> = when (status) {
    ShiftStatus.SCHEDULED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    ShiftStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to SeverityLow
    ShiftStatus.COMPLETED -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
    ShiftStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
}

@Composable
private fun StatusChip(label: String, colors: Pair<Color, Color>) {
    Surface(color = colors.first, contentColor = colors.second, shape = RoundedCornerShape(50)) {
        Text(
            label,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ShiftEditor(
    shift: Shift?,
    guards: List<Pair<Int, String>>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ShiftDraft) -> Unit,
) {
    var draft by remember(shift?.id) {
        mutableStateOf(
            ShiftDraft(
                guardId = shift?.guardId?.toString().orEmpty(), queryId = shift?.queryId?.toString().orEmpty(),
                startTime = shift?.startTime.toLocalInput(), endTime = shift?.endTime.toLocalInput(),
                actualHours = shift?.actualHours?.toString() ?: "0", status = shift?.status ?: ShiftStatus.SCHEDULED,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (shift == null) "Create shift" else "Edit shift") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (shift == null) {
                    Text("Guard", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(guards) { guard ->
                            FilterChip(draft.guardId == guard.first.toString(), { draft = draft.copy(guardId = guard.first.toString()) }, { Text(guard.second) })
                        }
                    }
                    OutlinedTextField(draft.queryId, { draft = draft.copy(queryId = it.filter(Char::isDigit)) }, Modifier.fillMaxWidth(), label = { Text("Query ID") }, singleLine = true)
                }
                OutlinedTextField(draft.startTime, { draft = draft.copy(startTime = it) }, Modifier.fillMaxWidth(), label = { Text("Start (YYYY-MM-DDTHH:MM)") }, singleLine = true)
                OutlinedTextField(draft.endTime, { draft = draft.copy(endTime = it) }, Modifier.fillMaxWidth(), label = { Text("End (YYYY-MM-DDTHH:MM)") }, singleLine = true)
                if (shift != null) {
                    OutlinedTextField(draft.actualHours, { draft = draft.copy(actualHours = it) }, Modifier.fillMaxWidth(), label = { Text("Actual hours") }, singleLine = true)
                    Text("Status", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ShiftStatus.entries) { status ->
                            FilterChip(draft.status == status, { draft = draft.copy(status = status) }, { Text(status.displayName) })
                        }
                    }
                }
            }
        },
        confirmButton = { Button({ onSave(draft) }, enabled = !saving) { WorkingLabel(saving, "Save") } },
        dismissButton = { TextButton(onDismiss, enabled = !saving) { Text("Cancel") } },
    )
}

@Composable
fun HrPayrollRoute(modifier: Modifier = Modifier, viewModel: PayrollViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) { state.notice?.let { snack.showSnackbar(it); viewModel.dismissNotice() } }
    Scaffold(modifier, snackbarHost = { SnackbarHost(snack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            ScreenHeader("Payroll", state.month, viewModel::setMonth)
            Button(viewModel::requestFinalize, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text("Finalize ${state.month}") }
            when {
                state.isLoading -> GkLoadingState()
                state.error != null -> ErrorContent(state.error!!, viewModel::retry)
                state.records.isEmpty() -> GkEmptyState("No payroll activity for ${state.month}.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.records, key = { it.guardId }) { PayrollCard(it) }
                }
            }
        }
    }
    if (state.confirmFinalize) AlertDialog(
        onDismissRequest = viewModel::dismissFinalize,
        title = { Text("Finalize ${state.month} payroll?") },
        text = { Text("This creates payroll records from recorded shift hours and cannot be finalized twice.") },
        confirmButton = { Button(viewModel::finalizePayroll, enabled = !state.isFinalizing) { WorkingLabel(state.isFinalizing, "Finalize") } },
        dismissButton = { TextButton(viewModel::dismissFinalize) { Text("Cancel") } },
    )
}

@Composable
private fun PayrollCard(record: Payroll) {
    GkCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(record.guardName ?: "Guard #${record.guardId}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            StatusChip(record.status.replaceFirstChar(Char::uppercase), genericStatusColors(record.status))
        }
        Text(formatMoney(record.totalPay), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text("${record.totalHours}h worked · ${record.overtimeHours}h OT · ${formatMoney(record.ratePerHour)}/hr", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun genericStatusColors(status: String): Pair<Color, Color> = when (status.lowercase()) {
    "finalized", "approved", "paid" -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
    "rejected", "cancelled" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
}

@Composable
fun LeaveRequestsRoute(modifier: Modifier = Modifier, viewModel: LeaveViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) { state.notice?.let { snack.showSnackbar(it); viewModel.dismissNotice() } }
    Scaffold(modifier, snackbarHost = { SnackbarHost(snack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text("Leave Requests", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("all", "pending", "approved", "rejected")) { filter ->
                    FilterChip(state.filter == filter, { viewModel.setFilter(filter) }, { Text(filter.replaceFirstChar(Char::uppercase)) })
                }
            }
            when {
                state.isLoading -> GkLoadingState()
                state.error != null -> ErrorContent(state.error!!, viewModel::retry)
                state.visibleLeaves.isEmpty() -> GkEmptyState("No leave requests match this filter.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.visibleLeaves, key = { it.id }) { leave ->
                        GkCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(leave.guardName ?: "Guard #${leave.guardId}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                StatusChip(leave.status.replaceFirstChar(Char::uppercase), genericStatusColors(leave.status))
                            }
                            Text("${leave.startDate} — ${leave.endDate}")
                            Text(leave.reason ?: "No reason provided", style = MaterialTheme.typography.bodySmall)
                            if (leave.status == "pending") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button({ viewModel.updateStatus(leave.id, "approved") }, enabled = state.mutatingId == null) { Text("Approve") }
                                OutlinedButton({ viewModel.updateStatus(leave.id, "rejected") }, enabled = state.mutatingId == null) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun ErrorContent(message: String, retry: () -> Unit) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(message, color = MaterialTheme.colorScheme.error); OutlinedButton(retry) { Text("Try again") } }
}

@Composable private fun WorkingLabel(working: Boolean, label: String) {
    if (working) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary); Spacer(Modifier.width(8.dp)) }
    Text(label)
}

private fun String?.toLocalInput(): String = this?.let { runCatching { OffsetDateTime.parse(it).toLocalDateTime().toString().take(16) }.getOrDefault(it.take(16)) }.orEmpty()
private fun formatTime(value: String?): String = value?.let { runCatching { OffsetDateTime.parse(it).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM, hh:mm a")) }.getOrDefault(it) } ?: "—"
private fun formatMoney(value: Double) = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
