package com.garudkavach.core.designsystem.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ThemeModeViewModel @Inject constructor(
    private val preferences: ThemePreferences,
) : ViewModel() {

    val themeMode: StateFlow<GkThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, GkThemeMode.SYSTEM)

    fun setThemeMode(mode: GkThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }
}
