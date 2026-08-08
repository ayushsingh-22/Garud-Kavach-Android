package com.garudkavach.shared.guards.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.common.result.AppResult
import com.garudkavach.core.common.result.toUserMessage
import com.garudkavach.core.network.model.GuardLocation
import com.garudkavach.core.network.model.Incident
import com.garudkavach.core.network.ws.AdminSocketClient
import com.garudkavach.core.network.ws.AdminSocketEvent
import com.garudkavach.core.network.ws.WsConnectionState
import com.garudkavach.shared.guards.data.GuardTrackingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_INCIDENT_FEED = 50

data class GuardTrackingUiState(
    val guards: Map<Int, GuardLocation> = emptyMap(),
    val incidents: List<Incident> = emptyList(),
    val connectionState: WsConnectionState = WsConnectionState.Disconnected(0, "not connected"),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val acknowledgingGuardId: Int? = null,
    val selectedIncidentId: Int? = null,
) {
    val sosGuards: List<GuardLocation>
        get() = guards.values.filter { it.severity == "sos" }.sortedBy { it.guardName }

    val onDutyGuards: List<GuardLocation>
        get() = guards.values.filter { it.clockedIn }.sortedBy { it.guardName }

    val offDutyGuards: List<GuardLocation>
        get() = guards.values.filterNot { it.clockedIn }.sortedBy { it.guardName }

    /** Most recent SOS incident report submitted by this guard, if the incident feed has synced it yet. */
    fun latestSosIncidentFor(guardId: Int): Incident? =
        incidents.firstOrNull { it.guardId == guardId && it.severity == com.garudkavach.core.network.model.IncidentSeverity.SOS }

    val selectedIncident: Incident?
        get() = incidents.firstOrNull { it.id == selectedIncidentId }
}

/**
 * Shared by both the Guard Tracking list screen and Live Map — both destinations show the same
 * live guard/incident state, just rendered differently. Uses [AdminSocketClient.acquire]/[release]
 * so the underlying `/ws/admin` connection survives navigating between the two.
 */
@HiltViewModel
class GuardTrackingViewModel @Inject constructor(
    private val repository: GuardTrackingRepository,
    private val socketClient: AdminSocketClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(GuardTrackingUiState())
    val uiState: StateFlow<GuardTrackingUiState> = _uiState.asStateFlow()

    init {
        loadInitial()
        socketClient.acquire(viewModelScope)
        socketClient.connectionState
            .onEach { state -> _uiState.update { it.copy(connectionState = state) } }
            .launchIn(viewModelScope)
        socketClient.events
            .onEach(::applyEvent)
            .launchIn(viewModelScope)
    }

    fun retry() = loadInitial()

    fun acknowledgeSos(guardId: Int) {
        if (_uiState.value.acknowledgingGuardId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(acknowledgingGuardId = guardId) }
            when (val result = repository.clearSos(guardId)) {
                is AppResult.Success -> _uiState.update { current ->
                    val cleared = current.guards[guardId]?.copy(severity = null)
                    current.copy(
                        guards = if (cleared != null) current.guards + (guardId to cleared) else current.guards,
                        acknowledgingGuardId = null,
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(acknowledgingGuardId = null, errorMessage = result.error.toUserMessage())
                }
                AppResult.Loading -> Unit
            }
        }
    }

    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }

    fun openIncident(incidentId: Int) = _uiState.update { it.copy(selectedIncidentId = incidentId) }

    fun dismissIncident() = _uiState.update { it.copy(selectedIncidentId = null) }

    private fun applyEvent(event: AdminSocketEvent) {
        when (event) {
            is AdminSocketEvent.GuardList -> _uiState.update {
                it.copy(guards = event.guards.associateBy { g -> g.guardId })
            }
            is AdminSocketEvent.GuardUpdate -> {
                val wasAlreadySos = _uiState.value.guards[event.guard.guardId]?.severity == "sos"
                _uiState.update { it.copy(guards = it.guards + (event.guard.guardId to event.guard)) }
                // SOS is pushed as a `guard_update` (not `incident`) — see GuardCreateIncident in
                // handlers/websocket.go. Refresh the feed so "View report" has the real incident
                // row to open as soon as the SOS goes active, instead of only on next full reload.
                if (event.guard.severity == "sos" && !wasAlreadySos) refreshIncidents()
            }
            is AdminSocketEvent.GuardDisconnect -> _uiState.update {
                it.copy(guards = it.guards - event.guardId)
            }
            is AdminSocketEvent.IncidentAlert -> refreshIncidents()
        }
    }

    /**
     * The socket only pushes a bare guardId/severity/lat/lng for SOS/incident events — no id,
     * title, description or photo (see AdminSocketClient/websocket.go's `OutgoingMsg`). Re-fetch
     * the REST incident feed so the feed (and any SOS tap-through) always resolves to the real
     * DB row instead of a synthetic placeholder with no report content.
     */
    private fun refreshIncidents() {
        viewModelScope.launch {
            val result = repository.getIncidents()
            if (result is AppResult.Success) {
                _uiState.update { it.copy(incidents = result.data.take(MAX_INCIDENT_FEED)) }
            }
        }
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val guardsResult = repository.getConnectedGuards()
            val incidentsResult = repository.getIncidents()
            _uiState.update { current ->
                current.copy(
                    guards = (guardsResult as? AppResult.Success)?.data?.associateBy { it.guardId } ?: current.guards,
                    incidents = (incidentsResult as? AppResult.Success)?.data ?: current.incidents,
                    isLoading = false,
                    errorMessage = (guardsResult as? AppResult.Error)?.error?.toUserMessage(),
                )
            }
        }
    }

    override fun onCleared() {
        socketClient.release()
        super.onCleared()
    }
}
