package com.garudkavach.feature.guard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import com.garudkavach.feature.guard.data.GuardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class GuardShiftGroup { ACTIVE_NOW, UPCOMING, COMPLETED }

internal fun parseShiftInstant(value: String?): Instant? = value?.let { timestamp ->
    runCatching { Instant.parse(timestamp) }.getOrElse {
        runCatching { OffsetDateTime.parse(timestamp).toInstant() }.getOrNull()
    }
}

internal fun groupShift(shift: Shift, now: Instant): GuardShiftGroup {
    val start = parseShiftInstant(shift.startTime)
    val end = parseShiftInstant(shift.endTime)
    if (shift.status == ShiftStatus.IN_PROGRESS ||
        (shift.status == ShiftStatus.SCHEDULED && start != null && end != null && !now.isBefore(start) && now.isBefore(end))
    ) return GuardShiftGroup.ACTIVE_NOW
    if (shift.status == ShiftStatus.SCHEDULED && start != null && now.isBefore(start)) return GuardShiftGroup.UPCOMING
    return GuardShiftGroup.COMPLETED
}

internal fun shiftDuration(shift: Shift): Duration? {
    val start = parseShiftInstant(shift.startTime) ?: return null
    val end = parseShiftInstant(shift.endTime) ?: return null
    return Duration.between(start, end).takeUnless { it.isNegative }
}

data class GuardShiftsState(
    val shifts: List<Shift> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class GuardShiftsViewModel @Inject constructor(private val repository: GuardRepository) : ViewModel() {
    private val _state = MutableStateFlow(GuardShiftsState())
    val state = _state.asStateFlow()
    init { load() }
    fun retry() = load()
    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.getShifts()) {
            is AppResult.Success -> _state.update { it.copy(shifts = result.data, loading = false) }
            is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
}

data class GuardProfileState(val profile: Guard? = null, val loading: Boolean = true, val error: String? = null)

@HiltViewModel
class GuardProfileViewModel @Inject constructor(private val repository: GuardRepository) : ViewModel() {
    private val _state = MutableStateFlow(GuardProfileState())
    val state = _state.asStateFlow()
    init { load() }
    fun retry() = load()
    private fun load() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        when (val result = repository.getProfile()) {
            is AppResult.Success -> _state.update { it.copy(profile = result.data, loading = false) }
            is AppResult.Error -> _state.update { it.copy(loading = false, error = result.error.toUserMessage()) }
            AppResult.Loading -> Unit
        }
    }
}
