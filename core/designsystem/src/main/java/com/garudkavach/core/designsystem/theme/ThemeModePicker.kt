package com.garudkavach.core.designsystem.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Light/dark/system toggle — used in each role's Profile/Settings surface (drawer or profile screen). */
@Composable
fun GkThemeModePicker(modifier: Modifier = Modifier, viewModel: ThemeModeViewModel = hiltViewModel()) {
    val current by viewModel.themeMode.collectAsStateWithLifecycle()

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            val options = listOf(
                Triple(GkThemeMode.LIGHT, "Light", Icons.Filled.LightMode),
                Triple(GkThemeMode.SYSTEM, "Auto", Icons.Filled.SettingsBrightness),
                Triple(GkThemeMode.DARK, "Dark", Icons.Filled.DarkMode),
            )
            options.forEachIndexed { index, (mode, label, icon) ->
                SegmentedButton(
                    selected = current == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.padding(end = 0.dp)) },
                ) {
                    Text(label)
                }
            }
        }
    }
}
