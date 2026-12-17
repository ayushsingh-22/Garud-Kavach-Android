package com.garudkavach.core.auth.session

import com.garudkavach.core.network.model.Role

/** Drives which nav graph `app/navigation/RootNavGraph` attaches — see IMPLEMENTATION_PLAN.md §7. */
sealed interface SessionState {
    /** Brief, local-only check on app start (no network round trip) before routing decisions. */
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val userId: String?, val role: Role, val isDemo: Boolean = false) : SessionState
}
