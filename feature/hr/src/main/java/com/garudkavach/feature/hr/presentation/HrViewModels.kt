package com.garudkavach.feature.hr.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.CreateShiftRequest
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import com.garudkavach.core.network.model.UpdateShiftRequest
import com.garudkavach.feature.hr.data.HrRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShiftDraft(
    val guardId: String = "",
    val queryId: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val actualHours: String = "0",
    val status: ShiftStatus = ShiftStatus.SCHEDULED,
)

internal fun validateShiftDraft(draft: ShiftDraft, editing: Boolean): String? {
    if (!editing && (draft.guardId.toIntOrNull() ?: 0) <= 0) return "Select a guard."
    if (!editing && (draft.queryId.toIntOrNull() ?: 0) <= 0) return "Enter a valid query ID."
    val start = runCatching { LocalDateTime.parse(draft.startTime) }.getOrNull()
        ?: return "Start time must use YYYY-MM-DDTHH:MM."
    val end = runCatching { LocalDateTime.parse(draft.endTime) }.getOrNull()
        ?: return "End time must use YYYY-MM-DDTHH:MM."
    if (!end.isAfter(start)) return "End time must be after start time."
    if (Duration.between(start, end).toMinutes() > 600) return "Shift duration cannot exceed 10 hours."
    val actual = draft.actualHours.toDoubleOrNull() ?: return "Enter valid actual hours."
    if (actual !in 0.0..10.0) return "Actual hours must be between 0 and 10."
    return null
}

internal fun toApiDateTime(value: String, zoneId: ZoneId = ZoneId.systemDefault()): String =
    LocalDateTime.parse(value).atZone(zoneId).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

data class ShiftUiState(
    val month: String = YearMonth.now().toString(),
    val shifts: List<Shift> = emptyList(),
    val guards: List<Guard> = emptyList(),
    val editorOpen: Boolean = false,
    val editingId: Int? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class ShiftViewModel @Inject constructor(private val repository: HrRepository) : ViewModel() {
    private val _state = MutableStateFlow(ShiftUiState())
    val state = _state.asStateFlow()
    init { load() }

    fun setMonth(value: String) {
        if (runCatching { YearMonth.parse(value) }.isFailure) return
        _state.update { it.copy(month = value) }
        load(showLoading = _state.value.shifts.isEmpty())
    }
    fun retry() = load(showLoading = _state.value.shifts.isEmpty())
    fun openCreate() = _state.update { it.copy(editorOpen = true, editingId = null) }
    fun openEdit(id: Int) = _state.update { it.copy(editorOpen = true, editingId = id) }
    fun dismissEditor() { if (!_state.value.isSaving) _state.update { it.copy(editorOpen = false, editingId = null) } }
    fun dismissNotice() = _state.update { it.copy(notice = null) }

    fun save(draft: ShiftDraft) {
        val editingId = _state.value.editingId
        validateShiftDraft(draft, editingId != null)?.let { message ->
            _state.update { it.copy(notice = message) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val result = if (editingId == null) {
                repository.createShift(
                    CreateShiftRequest(
                        guardId = draft.guardId.toInt(), queryId = draft.queryId.toInt(),
                        startTime = toApiDateTime(draft.startTime), endTime = toApiDateTime(draft.endTime),
                    ),
                ).let { result ->
                    when (result) {
                        is AppResult.Success -> AppResult.Success(Unit)
                        is AppResult.Error -> result
                        AppResult.Loading -> AppResult.Loading
                    }
                }
            } else {
                repository.updateShift(
                    editingId,
                    UpdateShiftRequest(
                        startTime = toApiDateTime(draft.startTime), endTime = toApiDateTime(draft.endTime),
                        actualHours = draft.actualHours.toDouble(), status = draft.status,
                    ),
                )
            }
            when (result) {
                is AppResult.Success -> {
                    _state.update { it.copy(editorOpen = false, editingId = null, isSaving = false, notice = "Shift saved.") }
                    load(showLoading = false)
                }
                is AppResult.Error -> _state.update { it.copy(isSaving = false, notice = result.error.toUserMessage()) }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun load(showLoading: Boolean = true) = viewModelScope.launch {
        if (showLoading) _state.update { it.copy(isLoading = true, error = null) }
        val guards = repository.getGuards()
        val shifts = repository.getShifts(_state.value.month)
        if (guards is AppResult.Error) {
            _state.update { current ->
                val message = guards.error.toUserMessage()
                if (current.shifts.isEmpty()) current.copy(isLoading = false, error = message) else current.copy(isLoading = false, notice = message)
            }
            return@launch
        }
        when (shifts) {
            is AppResult.Success -> _state.update {
                it.copy(
                    guards = (guards as AppResult.Success).data,
                    shifts = shifts.data,
                    isLoading = false,
                    error = null,
                )
            }
            is AppResult.Error -> _state.update { current ->
                val message = shifts.error.toUserMessage()
                if (current.shifts.isEmpty()) current.copy(isLoading = false, error = message) else current.copy(isLoading = false, notice = message)
            }
            AppResult.Loading -> Unit
        }
    }
}

data class PayrollUiState(
    val month: String = YearMonth.now().toString(),
    val records: List<Payroll> = emptyList(),
    val isLoading: Boolean = true,
    val isFinalizing: Boolean = false,
    val confirmFinalize: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class PayrollViewModel @Inject constructor(private val repository: HrRepository) : ViewModel() {
    private val _state = MutableStateFlow(PayrollUiState())
    val state = _state.asStateFlow()
    init { load() }
    fun setMonth(value: String) {
        if (runCatching { YearMonth.parse(value) }.isSuccess) {
            _state.update { it.copy(month = value) }
            load(showLoading = _state.value.records.isEmpty())
        }
    }
    fun retry() = load(showLoading = _state.value.records.isEmpty())
    fun requestFinalize() = _state.update { it.copy(confirmFinalize = true) }
    fun dismissFinalize() = _state.update { it.copy(confirmFinalize = false) }
    fun dismissNotice() = _state.update { it.copy(notice = null) }
    fun finalizePayroll() = viewModelScope.launch {
        _state.update { it.copy(isFinalizing = true) }
        when (val result = repository.finalizePayroll(_state.value.month)) {
            is AppResult.Success -> { _state.update { it.copy(isFinalizing = false, confirmFinalize = false, notice = "Payroll finalized.") }; load(showLoading = false) }
            is AppResult.Error -> _state.update { it.copy(isFinalizing = false, notice = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
    private fun load(showLoading: Boolean = true) = viewModelScope.launch {
        if (showLoading) _state.update { it.copy(isLoading = true, error = null) }
        when (val result = repository.getPayroll(_state.value.month)) {
            is AppResult.Success -> _state.update { it.copy(records = result.data, isLoading = false, error = null) }
            is AppResult.Error -> _state.update { current ->
                val message = result.error.toUserMessage()
                if (current.records.isEmpty()) current.copy(isLoading = false, error = message) else current.copy(isLoading = false, notice = message)
            }
            AppResult.Loading -> Unit
        }
    }
}

data class LeaveUiState(
    val leaves: List<LeaveRequest> = emptyList(),
    val filter: String = "all",
    val isLoading: Boolean = true,
    val mutatingId: Int? = null,
    val error: String? = null,
    val notice: String? = null,
) {
    val visibleLeaves get() = leaves.filter { filter == "all" || it.status == filter }
}

@HiltViewModel
class LeaveViewModel @Inject constructor(private val repository: HrRepository) : ViewModel() {
    private val _state = MutableStateFlow(LeaveUiState())
    val state = _state.asStateFlow()
    init { load() }
    fun setFilter(value: String) = _state.update { it.copy(filter = value) }
    fun retry() = load(showLoading = _state.value.leaves.isEmpty())
    fun dismissNotice() = _state.update { it.copy(notice = null) }
    fun updateStatus(id: Int, status: String) = viewModelScope.launch {
        _state.update { it.copy(mutatingId = id) }
        when (val result = repository.updateLeave(id, status)) {
            is AppResult.Success -> _state.update { current ->
                current.copy(
                    leaves = current.leaves.map { if (it.id == id) it.copy(status = status) else it },
                    mutatingId = null,
                    notice = "Leave request ${if (status == "approved") "approved" else "rejected"}.",
                )
            }
            is AppResult.Error -> _state.update { it.copy(mutatingId = null, notice = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
    private fun load(showLoading: Boolean = true) = viewModelScope.launch {
        if (showLoading) _state.update { it.copy(isLoading = true, error = null) }
        when (val result = repository.getLeaves()) {
            is AppResult.Success -> _state.update { it.copy(leaves = result.data, isLoading = false, error = null) }
            is AppResult.Error -> _state.update { current ->
                val message = result.error.toUserMessage()
                if (current.leaves.isEmpty()) current.copy(isLoading = false, error = message) else current.copy(isLoading = false, notice = message)
            }
            AppResult.Loading -> Unit
        }
    }
}
