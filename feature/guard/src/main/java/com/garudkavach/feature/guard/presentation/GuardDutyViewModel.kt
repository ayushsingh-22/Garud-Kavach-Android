package com.garudkavach.feature.guard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.shared.tracking.duty.GuardDutyController
import com.garudkavach.shared.tracking.duty.GuardDutyStatus
import com.garudkavach.shared.tracking.duty.SosState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GuardDutyViewModel @Inject constructor(
    private val dutyController: GuardDutyController,
) : ViewModel() {

    val status: StateFlow<GuardDutyStatus> = dutyController.status

    fun toggleDuty() {
        viewModelScope.launch {
            if (status.value.isOnDuty) dutyController.clockOut() else dutyController.clockIn()
        }
    }

    /** Single button drives both taps: arm on first tap, confirm-and-send on the second. */
    fun onSosButtonTap() {
        when (status.value.sosState) {
            SosState.Idle -> dutyController.armSos()
            is SosState.Armed -> viewModelScope.launch { dutyController.confirmSos() }
            SosState.Sending, SosState.Sent -> Unit
        }
    }

    fun cancelSos() = dutyController.cancelSos()
    fun acknowledgeSosSent() = dutyController.acknowledgeSosSent()
    fun clearError() = dutyController.clearError()
}
