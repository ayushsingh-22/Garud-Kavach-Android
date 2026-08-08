package com.garudkavach.shared.guards.presentation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.layout.GkWindowWidthSizeClass
import com.garudkavach.core.designsystem.layout.rememberWindowWidthSizeClass
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.shared.guards.data.GuardDraft
import com.garudkavach.shared.guards.data.GuardFormErrors
import com.garudkavach.shared.guards.data.GuardPhoto
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GuardDirectoryRoute(
    title: String,
    modifier: Modifier = Modifier,
    viewModel: GuardDirectoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.noticeMessage) {
        state.noticeMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissNotice()
        }
    }

    GuardDirectoryScreen(
        title = title,
        state = state,
        snackbarHostState = snackbarHostState,
        onSearchChange = viewModel::setSearchText,
        onFilterChange = viewModel::setFilter,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onSelectGuard = viewModel::selectGuard,
        onDismissGuard = viewModel::dismissGuard,
        onOpenCreate = viewModel::openCreate,
        onOpenEdit = viewModel::openEdit,
        onDismissEditor = viewModel::dismissEditor,
        onSaveGuard = viewModel::saveGuard,
        onRequestDelete = viewModel::requestDelete,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onRequestAssignment = viewModel::requestAssignment,
        onDismissAssignment = viewModel::dismissAssignment,
        onAssign = viewModel::assignToQuery,
        modifier = modifier,
    )
}

@Composable
internal fun GuardDirectoryScreen(
    title: String,
    state: GuardDirectoryUiState,
    snackbarHostState: SnackbarHostState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (GuardListFilter) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSelectGuard: (Int) -> Unit,
    onDismissGuard: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenEdit: (Int) -> Unit,
    onDismissEditor: () -> Unit,
    onSaveGuard: (GuardDraft, GuardPhoto?) -> Unit,
    onRequestDelete: (Int) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onRequestAssignment: (Int) -> Unit,
    onDismissAssignment: () -> Unit,
    onAssign: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val windowWidthSizeClass = rememberWindowWidthSizeClass()
    val useTwoPane = windowWidthSizeClass == GkWindowWidthSizeClass.EXPANDED

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.isLoading -> GkLoadingState(Modifier.padding(padding))
            state.errorMessage != null -> GuardErrorState(state.errorMessage, onRetry, Modifier.padding(padding))
            useTwoPane -> Row(Modifier.padding(padding).fillMaxSize()) {
                GuardList(
                    title = title,
                    state = state,
                    onSearchChange = onSearchChange,
                    onFilterChange = onFilterChange,
                    onRefresh = onRefresh,
                    onOpenCreate = onOpenCreate,
                    onSelectGuard = onSelectGuard,
                    modifier = Modifier.width(380.dp).fillMaxHeight(),
                )
                androidx.compose.material3.VerticalDivider()
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val selected = state.selectedGuard
                    if (selected != null && !state.editorOpen) {
                        GuardDetailContent(
                            guard = selected,
                            onEdit = { onOpenEdit(selected.id) },
                            onAssign = { onRequestAssignment(selected.id) },
                            onDelete = { onRequestDelete(selected.id) },
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                        )
                    } else {
                        GkEmptyState("Select a guard to see details.", Modifier.fillMaxSize())
                    }
                }
            }
            else -> GuardList(
                title = title,
                state = state,
                onSearchChange = onSearchChange,
                onFilterChange = onFilterChange,
                onRefresh = onRefresh,
                onOpenCreate = onOpenCreate,
                onSelectGuard = onSelectGuard,
                modifier = Modifier.padding(padding),
            )
        }
    }

    // On expanded (tablet/foldable) layouts the detail pane above is always visible inline,
    // so the dialog is reserved for compact/medium widths — IMPLEMENTATION_PLAN.md §13.
    if (!useTwoPane) {
        state.selectedGuard?.takeIf { !state.editorOpen }?.let { guard ->
            GuardDetailDialog(
                guard = guard,
                onDismiss = onDismissGuard,
                onEdit = { onOpenEdit(guard.id) },
                onAssign = { onRequestAssignment(guard.id) },
                onDelete = { onRequestDelete(guard.id) },
            )
        }
    }

    if (state.editorOpen) {
        GuardEditorDialog(
            guard = state.editorGuard,
            errors = state.formErrors,
            isSaving = state.isMutating,
            onDismiss = onDismissEditor,
            onSave = onSaveGuard,
        )
    }

    state.guardPendingDelete?.let { guard ->
        AlertDialog(
            onDismissRequest = { if (!state.isMutating) onDismissDelete() },
            title = { Text("Delete ${guard.name}?") },
            text = { Text("This permanently removes the guard and their assignments, shifts, payroll and leave records. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete, enabled = !state.isMutating) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete, enabled = !state.isMutating) { Text("Cancel") }
            },
        )
    }

    state.guardPendingAssignment?.let { guard ->
        GuardAssignmentDialog(
            guard = guard,
            isSaving = state.isMutating,
            onDismiss = onDismissAssignment,
            onAssign = onAssign,
        )
    }
}

@Composable
private fun GuardList(
    title: String,
    state: GuardDirectoryUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (GuardListFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenCreate: () -> Unit,
    onSelectGuard: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${state.visibleGuards.size} of ${state.guards.size} guards",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.isRefreshing) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            } else {
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, "Refresh guards") }
            }
        }

        Button(
            onClick = onOpenCreate,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Add guard")
        }

        OutlinedTextField(
            value = state.searchText,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            singleLine = true,
            label = { Text("Search guards") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = if (state.searchText.isNotEmpty()) {
                { IconButton(onClick = { onSearchChange("") }) { Icon(Icons.Filled.Clear, "Clear search") } }
            } else null,
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GuardListFilter.entries) { filter ->
                FilterChip(
                    selected = state.filter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.displayName) },
                )
            }
        }

        if (state.visibleGuards.isEmpty()) {
            GkEmptyState(if (state.guards.isEmpty()) "No guards have been added." else "No guards match the current filters.")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.visibleGuards, key = { it.id }) { guard ->
                    GuardCard(guard, onClick = { onSelectGuard(guard.id) })
                }
            }
        }
    }
}

@Composable
private fun GuardCard(guard: Guard, onClick: () -> Unit) {
    GkCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GuardPhotoView(guard.photoUrl, guard.name, Modifier.size(56.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        guard.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    GuardStatusBadge(guard.status)
                }
                Text(
                    guard.phone ?: guard.email ?: "No contact details",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        guard.assignedQueryId?.let { "Assigned to #$it" } ?: "Available",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (guard.assignedQueryId == null) StatusOnDuty else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        guard.licenseExpiry?.let(::licenseExpiryLabel) ?: "No expiry date",
                        style = MaterialTheme.typography.labelSmall,
                        color = licenseExpiryColor(guard.licenseExpiry),
                    )
                }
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
private fun GuardDetailDialog(
    guard: Guard,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAssign: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        GuardDetailContent(
            guard = guard,
            onEdit = onEdit,
            onAssign = onAssign,
            onDelete = onDelete,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
        )
    }
}

/** Shared between [GuardDetailDialog] (compact/medium) and the inline detail pane (expanded width). */
@Composable
private fun GuardDetailContent(
    guard: Guard,
    onEdit: () -> Unit,
    onAssign: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GuardPhotoView(guard.photoUrl, guard.name, Modifier.size(56.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(guard.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Guard #${guard.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            GuardStatusBadge(guard.status)
        }

        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Contact & license", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            GuardDetailRow("Phone", guard.phone ?: "Not provided")
            GuardDetailRow("Email", guard.email ?: "Not provided")
            GuardDetailRow("Address", guard.address ?: "Not provided")
            GuardDetailRow("License", guard.licenseNo ?: "Not provided")
            GuardDetailRow("License expiry", guard.licenseExpiry?.let(::formatDate) ?: "Not provided", licenseExpiryColor(guard.licenseExpiry))
            GuardDetailRow("Hourly rate", formatCurrency(guard.hourlyRate), MaterialTheme.colorScheme.primary)
        }

        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Assignment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            GuardDetailRow(
                "Current",
                guard.assignedQueryId?.let { "Query #$it" } ?: "Available",
                if (guard.assignedQueryId == null) StatusOnDuty else MaterialTheme.colorScheme.onSurface,
            )
            guard.assignedAt?.let { GuardDetailRow("Assigned at", formatTimestamp(it)) }
            guard.createdAt?.let { GuardDetailRow("Added", formatTimestamp(it)) }
        }

        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Edit guard") }
        OutlinedButton(
            onClick = onAssign,
            enabled = guard.status == GuardStatus.ACTIVE && guard.assignedQueryId == null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Assign to query") }
        TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
            Text("Delete guard", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun GuardEditorDialog(
    guard: Guard?,
    errors: GuardFormErrors,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (GuardDraft, GuardPhoto?) -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(guard?.id) { mutableStateOf(guard.toDraft()) }
    var photo by remember(guard?.id) { mutableStateOf<GuardPhoto?>(null) }
    var photoReadError by remember(guard?.id) { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching { readGuardPhoto(context, uri) }
                .onSuccess { selected -> photo = selected; photoReadError = null }
                .onFailure { photoReadError = "Could not read the selected image." }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (guard == null) "Add guard" else "Edit guard") },
        text = {
            Column(
                Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name*") },
                    isError = errors.name != null,
                    supportingText = errors.name?.let { { Text(it) } },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.phone,
                    onValueChange = { draft = draft.copy(phone = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Phone") },
                    isError = errors.phone != null,
                    supportingText = errors.phone?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.email,
                    onValueChange = { draft = draft.copy(email = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                    isError = errors.email != null,
                    supportingText = errors.email?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Email),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.address,
                    onValueChange = { draft = draft.copy(address = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Address") },
                    minLines = 2,
                )
                OutlinedTextField(
                    value = draft.licenseNo,
                    onValueChange = { draft = draft.copy(licenseNo = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("License number") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.licenseExpiry,
                    onValueChange = { draft = draft.copy(licenseExpiry = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("License expiry (YYYY-MM-DD)") },
                    isError = errors.licenseExpiry != null,
                    supportingText = errors.licenseExpiry?.let { { Text(it) } },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.hourlyRate,
                    onValueChange = { draft = draft.copy(hourlyRate = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Hourly rate") },
                    isError = errors.hourlyRate != null,
                    supportingText = errors.hourlyRate?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    singleLine = true,
                )

                Text("Status", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GuardStatus.entries) { status ->
                        FilterChip(
                            selected = draft.status == status,
                            onClick = { draft = draft.copy(status = status) },
                            label = { Text(status.displayName) },
                        )
                    }
                }

                OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(photo?.fileName ?: if (guard?.photoUrl != null) "Replace photo" else "Select photo (optional)")
                }
                (photoReadError ?: errors.photo)?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                photo?.let {
                    Text("Selected: ${it.fileName} · ${formatFileSize(it.bytes.size)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft, photo) }, enabled = !isSaving) {
                if (isSaving) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (guard == null) "Add" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") } },
    )
}

@Composable
private fun GuardAssignmentDialog(
    guard: Guard,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onAssign: (Int) -> Unit,
) {
    var queryId by remember(guard.id) { mutableStateOf("") }
    val parsedId = queryId.toIntOrNull()
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Assign ${guard.name}") },
        text = {
            OutlinedTextField(
                value = queryId,
                onValueChange = { queryId = it.filter(Char::isDigit) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Query ID") },
                supportingText = { Text("The query must still need a guard.") },
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                onClick = { parsedId?.let(onAssign) },
                enabled = parsedId != null && parsedId > 0 && !isSaving,
            ) { Text("Assign") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") } },
    )
}

@Composable
private fun GuardPhotoView(url: String?, name: String, modifier: Modifier = Modifier) {
    if (url.isNullOrBlank()) {
        Surface(modifier.clip(CircleShape), color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Person, contentDescription = null) }
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = "$name photo",
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun GuardStatusBadge(status: GuardStatus) {
    val (container, content) = when (status) {
        GuardStatus.ACTIVE -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
        GuardStatus.INACTIVE -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        GuardStatus.ON_LEAVE -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    }
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(50)) {
        Text(
            status.displayName,
            Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun GuardDetailRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

@Composable
private fun GuardErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRetry) { Text("Try again") }
        }
    }
}

private fun Guard?.toDraft(): GuardDraft = GuardDraft(
    name = this?.name.orEmpty(),
    phone = this?.phone.orEmpty(),
    email = this?.email.orEmpty(),
    address = this?.address.orEmpty(),
    licenseNo = this?.licenseNo.orEmpty(),
    licenseExpiry = this?.licenseExpiry?.take(10).orEmpty(),
    status = this?.status ?: GuardStatus.ACTIVE,
    hourlyRate = this?.hourlyRate?.toString() ?: "0",
)

private fun readGuardPhoto(context: Context, uri: Uri): GuardPhoto {
    val resolver = context.contentResolver
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "guard-photo"
    val mimeType = resolver.getType(uri) ?: "application/octet-stream"
    val bytes = resolver.openInputStream(uri)?.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            total += read
            if (total > 5 * 1024 * 1024) break
        }
        output.toByteArray()
    } ?: error("Could not open selected image")
    return GuardPhoto(name, mimeType, bytes)
}

private fun licenseExpiryLabel(value: String): String {
    val date = value.take(10).let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return "Invalid expiry"
    val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), date)
    return when {
        days < 0 -> "Expired"
        days == 0L -> "Expires today"
        days <= 30 -> "Expires in $days days"
        else -> "Expires ${date.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))}"
    }
}

@Composable
private fun licenseExpiryColor(value: String?): Color {
    val date = value?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return MaterialTheme.colorScheme.onSurfaceVariant
    return if (!date.isAfter(LocalDate.now().plusDays(30))) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
}

private fun formatDate(value: String): String = runCatching {
    LocalDate.parse(value.take(10)).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
}.getOrDefault(value)

private fun formatTimestamp(value: String): String = runCatching {
    OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
}.getOrDefault(value)

private fun formatCurrency(value: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value) + "/hr"

private fun formatFileSize(bytes: Int): String = "%.1f MB".format(Locale.US, bytes / (1024.0 * 1024.0))
