package com.garudkavach.feature.superadmin.staff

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.dispatcher.DispatcherProvider
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.map
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.AccentIndigo
import com.garudkavach.core.network.api.AdminApi
import com.garudkavach.core.network.model.CreateStaffRequest
import com.garudkavach.core.network.model.Role
import com.garudkavach.core.network.model.UpdateStaffRequest
import com.garudkavach.core.network.model.UserDto
import com.garudkavach.core.network.util.safeApiCall
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StaffDraft(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val role: Role = Role.MANAGER,
)

internal fun validateStaff(draft: StaffDraft, editing: Boolean): String? {
    if (draft.name.trim().isEmpty()) return "Name is required."
    if (draft.name.toByteArray().size > 200) return "Name is too long."
    val emailPattern = Regex("^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$")
    if (!emailPattern.matches(draft.email.trim())) return "Enter a valid email."
    if ((!editing || draft.password.isNotEmpty()) && draft.password.length < 8) {
        return "Password must be at least 8 characters."
    }
    if (draft.role !in editableStaffRoles) return "Invalid staff role."
    return null
}

private val editableStaffRoles = listOf(Role.MANAGER, Role.HR, Role.FINANCE, Role.SUPERADMIN)

data class StaffState(
    val users: List<UserDto> = emptyList(),
    val loading: Boolean = true,
    val editor: Boolean = false,
    val editingId: Int? = null,
    val deleteId: Int? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class StaffViewModel @Inject constructor(
    private val api: AdminApi,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private val _state = MutableStateFlow(StaffState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()
    fun openCreate() = _state.update { it.copy(editor = true, editingId = null) }
    fun openEdit(id: Int) = _state.update { it.copy(editor = true, editingId = id) }
    fun close() {
        if (!_state.value.saving) _state.update { it.copy(editor = false, editingId = null) }
    }
    fun requestDelete(id: Int) = _state.update { it.copy(deleteId = id) }
    fun cancelDelete() = _state.update { it.copy(deleteId = null) }
    fun dismissNotice() = _state.update { it.copy(notice = null) }

    fun save(draft: StaffDraft) {
        val id = _state.value.editingId
        validateStaff(draft, editing = id != null)?.let { message ->
            _state.update { it.copy(notice = message) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val result = if (id == null) {
                safeApiCall(dispatchers) {
                    api.createAdminUser(
                        CreateStaffRequest(
                            name = draft.name.trim(),
                            email = draft.email.trim().lowercase(),
                            password = draft.password,
                            role = draft.role.name.lowercase(),
                        ),
                    )
                }.map { Unit }
            } else {
                safeApiCall(dispatchers) {
                    api.updateAdminUser(
                        id,
                        UpdateStaffRequest(
                            name = draft.name.trim(),
                            email = draft.email.trim().lowercase(),
                            password = draft.password,
                            role = draft.role.name.lowercase(),
                        ),
                    )
                }
            }
            when (result) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(editor = false, editingId = null, saving = false, notice = "Staff account saved.")
                    }
                    load(showLoading = false)
                }
                is AppResult.Error -> _state.update {
                    it.copy(saving = false, notice = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }

    fun confirmDelete() {
        val id = _state.value.deleteId ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            when (val result = safeApiCall(dispatchers) { api.deleteAdminUser(id) }) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        users = it.users.filterNot { user -> user.id == id },
                        deleteId = null,
                        saving = false,
                        notice = "Staff account deleted.",
                    )
                }
                is AppResult.Error -> _state.update {
                    it.copy(saving = false, notice = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun load(showLoading: Boolean = true) = viewModelScope.launch {
        if (showLoading) _state.update { it.copy(loading = true, error = null) }
        when (val result = safeApiCall(dispatchers) { api.getAdminUsers() }) {
            is AppResult.Success -> _state.update {
                it.copy(users = result.data, loading = false, error = null)
            }
            is AppResult.Error -> _state.update {
                it.copy(loading = false, error = result.error.toUserMessage())
            }
            AppResult.Loading -> Unit
        }
    }
}

@Composable
fun StaffManagementRoute(
    modifier: Modifier = Modifier,
    viewModel: StaffViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissNotice()
        }
    }

    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Staff Management",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Button(onClick = viewModel::openCreate) { Text("Add") }
            }
            when {
                state.loading -> GkLoadingState()
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error!!)
                        OutlinedButton(onClick = viewModel::retry) { Text("Retry") }
                    }
                }
                state.users.isEmpty() -> GkEmptyState("No staff accounts.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.users, key = { it.id }) { user ->
                        GkCard(onClick = { viewModel.openEdit(user.id) }, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = AccentIndigo.copy(alpha = 0.16f)) {
                                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = AccentIndigo, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(user.name ?: user.email, fontWeight = FontWeight.SemiBold)
                                    Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(
                                            user.role.name.lowercase(),
                                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                TextButton(onClick = { viewModel.requestDelete(user.id) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.editor) {
        StaffEditor(
            user = state.users.firstOrNull { it.id == state.editingId },
            saving = state.saving,
            onDismiss = viewModel::close,
            onSave = viewModel::save,
        )
    }
    state.deleteId?.let {
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text("Delete staff account?") },
            text = { Text("The user will immediately lose access. You cannot delete your own signed-in account.") },
            confirmButton = {
                Button(onClick = viewModel::confirmDelete, enabled = !state.saving) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelDelete) { Text("Cancel") } },
        )
    }
}

@Composable
private fun StaffEditor(
    user: UserDto?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffDraft) -> Unit,
) {
    var draft by remember(user?.id) {
        mutableStateOf(
            StaffDraft(
                name = user?.name.orEmpty(),
                email = user?.email.orEmpty(),
                role = user?.role ?: Role.MANAGER,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (user == null) "Add staff" else "Edit staff") },
        text = {
            Column(
                Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Name") },
                )
                OutlinedTextField(
                    value = draft.email,
                    onValueChange = { draft = draft.copy(email = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email") },
                )
                OutlinedTextField(
                    value = draft.password,
                    onValueChange = { draft = draft.copy(password = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(if (user == null) "Password" else "New password (optional)") },
                )
                Text("Role")
                val roles = if (user == null) editableStaffRoles.filterNot { it == Role.SUPERADMIN } else editableStaffRoles
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(roles) { role ->
                        FilterChip(
                            selected = draft.role == role,
                            onClick = { draft = draft.copy(role = role) },
                            label = { Text(role.name.lowercase()) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }, enabled = !saving) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
