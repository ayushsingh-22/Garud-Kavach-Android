package com.garudkavach.feature.guard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppError
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.database.queue.IncidentQueueRepository
import com.garudkavach.core.database.queue.QueuedIncident
import com.garudkavach.core.database.sync.IncidentSyncScheduler
import com.garudkavach.feature.guard.data.GuardRepository
import com.garudkavach.shared.tracking.location.LocationTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface IncidentStep {
    data object Camera : IncidentStep
    data object Form : IncidentStep
}

data class IncidentReportState(
    val step: IncidentStep = IncidentStep.Camera,
    val photo: IncidentPhoto? = null,
    val draft: IncidentDraft = IncidentDraft(),
    val errors: IncidentFormErrors = IncidentFormErrors(),
    val submitting: Boolean = false,
    val submitError: String? = null,
    val submitted: Boolean = false,
    /** True when the report couldn't be sent live and was saved to the offline queue instead. */
    val queuedOffline: Boolean = false,
)

@HiltViewModel
class IncidentReportViewModel @Inject constructor(
    private val repository: GuardRepository,
    private val locationTracker: LocationTracker,
    private val queueRepository: IncidentQueueRepository,
    private val syncScheduler: IncidentSyncScheduler,
) : ViewModel() {
    private val _state = MutableStateFlow(IncidentReportState())
    val state = _state.asStateFlow()

    fun onPhotoCaptured(photo: IncidentPhoto) = _state.update { it.copy(photo = photo, step = IncidentStep.Form) }

    fun retakePhoto() = _state.update { it.copy(photo = null, step = IncidentStep.Camera) }

    fun skipPhoto() = _state.update { it.copy(step = IncidentStep.Form) }

    fun updateDraft(transform: (IncidentDraft) -> IncidentDraft) =
        _state.update { it.copy(draft = transform(it.draft), errors = IncidentFormErrors()) }

    fun reset() = _state.update { IncidentReportState() }

    fun submit() {
        val current = _state.value
        val errors = validateIncidentDraft(current.draft)
        if (!errors.isValid) {
            _state.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, submitError = null) }
            val location = locationTracker.getCurrentLocation()
            when (val result = repository.createIncident(current.draft, location, current.photo)) {
                is AppResult.Success -> _state.update { it.copy(submitting = false, submitted = true) }
                is AppResult.Error -> if (result.error is AppError.Network) {
                    // No connectivity — don't lose the report, queue it for WorkManager to flush
                    // once the network returns (IMPLEMENTATION_PLAN.md §10; the PWA had no such
                    // fallback and silently failed offline).
                    queueRepository.enqueue(
                        QueuedIncident(
                            title = current.draft.title.trim(),
                            description = current.draft.description.trim().ifBlank { null },
                            severity = current.draft.severity.apiValue(),
                            lat = location?.lat,
                            lng = location?.lng,
                            photoBytes = current.photo?.jpegBytes,
                        ),
                    )
                    syncScheduler.scheduleSync()
                    _state.update { it.copy(submitting = false, submitted = true, queuedOffline = true) }
                } else {
                    _state.update { it.copy(submitting = false, submitError = result.error.toUserMessage()) }
                }
                AppResult.Loading -> Unit
            }
        }
    }
}
