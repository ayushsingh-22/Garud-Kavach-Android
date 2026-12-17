package com.garudkavach.android.navigation

import com.garudkavach.core.network.model.Role
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.garudkavach.core.auth.repository.AuthRepository
import com.garudkavach.core.auth.session.SessionManager
import com.garudkavach.core.auth.session.SessionState
import com.garudkavach.core.designsystem.theme.GkThemeMode
import com.garudkavach.core.designsystem.theme.ThemePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    sessionManager: SessionManager,
    private val authRepository: AuthRepository,
    themePreferences: ThemePreferences,
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState

    val themeMode: StateFlow<GkThemeMode> = themePreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, GkThemeMode.SYSTEM)

    /** Starts or switches a demo session; false if a real account is signed in. */
    fun startDemo(role: Role): Boolean = authRepository.startDemo(role)

    /** Passed down as `onLogout` to every role's NavHost — see RootNavGraph. */
    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
