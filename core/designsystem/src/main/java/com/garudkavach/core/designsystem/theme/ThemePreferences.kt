package com.garudkavach.core.designsystem.theme

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.themeDataStore by preferencesDataStore(name = "gk_theme_prefs")
private val THEME_MODE_KEY = stringPreferencesKey("theme_mode")

/** Persists the light/dark/system choice (§9.7 — every role's Profile/Settings screen). */
@Singleton
class ThemePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val themeMode: Flow<GkThemeMode> = context.themeDataStore.data.map { prefs ->
        prefs[THEME_MODE_KEY]?.let { runCatching { GkThemeMode.valueOf(it) }.getOrNull() } ?: GkThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: GkThemeMode) {
        context.themeDataStore.edit { it[THEME_MODE_KEY] = mode.name }
    }
}
