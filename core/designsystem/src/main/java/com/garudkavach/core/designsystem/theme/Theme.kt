package com.garudkavach.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/** Mirrors the web app's light/dark/system toggle (`ThemeProvider.jsx`). */
enum class GkThemeMode { LIGHT, DARK, SYSTEM }

private val LightColors = lightColorScheme(
    primary = GkPalette.primaryLight,
    onPrimary = GkPalette.onPrimaryLight,
    primaryContainer = GkPalette.primaryContainerLight,
    onPrimaryContainer = GkPalette.onPrimaryContainerLight,
    secondary = GkPalette.secondaryLight,
    onSecondary = GkPalette.onSecondaryLight,
    secondaryContainer = GkPalette.secondaryContainerLight,
    onSecondaryContainer = GkPalette.onSecondaryContainerLight,
    tertiary = GkPalette.tertiaryLight,
    onTertiary = GkPalette.onTertiaryLight,
    tertiaryContainer = GkPalette.tertiaryContainerLight,
    onTertiaryContainer = GkPalette.onTertiaryContainerLight,
    error = GkPalette.errorLight,
    onError = GkPalette.onErrorLight,
    errorContainer = GkPalette.errorContainerLight,
    onErrorContainer = GkPalette.onErrorContainerLight,
    background = GkPalette.backgroundLight,
    onBackground = GkPalette.onBackgroundLight,
    surface = GkPalette.surfaceLight,
    onSurface = GkPalette.onSurfaceLight,
    surfaceVariant = GkPalette.surfaceVariantLight,
    onSurfaceVariant = GkPalette.onSurfaceVariantLight,
    outline = GkPalette.outlineLight,
    outlineVariant = GkPalette.outlineVariantLight,
    inverseSurface = GkPalette.inverseSurfaceLight,
    inverseOnSurface = GkPalette.inverseOnSurfaceLight,
    inversePrimary = GkPalette.inversePrimaryLight,
    surfaceContainerLowest = GkPalette.surfaceContainerLowestLight,
    surfaceContainerLow = GkPalette.surfaceContainerLowLight,
    surfaceContainer = GkPalette.surfaceContainerLight,
    surfaceContainerHigh = GkPalette.surfaceContainerHighLight,
    surfaceContainerHighest = GkPalette.surfaceContainerHighestLight,
    surfaceBright = GkPalette.surfaceBrightLight,
    surfaceDim = GkPalette.surfaceDimLight,
)

private val DarkColors = darkColorScheme(
    primary = GkPalette.primaryDark,
    onPrimary = GkPalette.onPrimaryDark,
    primaryContainer = GkPalette.primaryContainerDark,
    onPrimaryContainer = GkPalette.onPrimaryContainerDark,
    secondary = GkPalette.secondaryDark,
    onSecondary = GkPalette.onSecondaryDark,
    secondaryContainer = GkPalette.secondaryContainerDark,
    onSecondaryContainer = GkPalette.onSecondaryContainerDark,
    tertiary = GkPalette.tertiaryDark,
    onTertiary = GkPalette.onTertiaryDark,
    tertiaryContainer = GkPalette.tertiaryContainerDark,
    onTertiaryContainer = GkPalette.onTertiaryContainerDark,
    error = GkPalette.errorDark,
    onError = GkPalette.onErrorDark,
    errorContainer = GkPalette.errorContainerDark,
    onErrorContainer = GkPalette.onErrorContainerDark,
    background = GkPalette.backgroundDark,
    onBackground = GkPalette.onBackgroundDark,
    surface = GkPalette.surfaceDark,
    onSurface = GkPalette.onSurfaceDark,
    surfaceVariant = GkPalette.surfaceVariantDark,
    onSurfaceVariant = GkPalette.onSurfaceVariantDark,
    outline = GkPalette.outlineDark,
    outlineVariant = GkPalette.outlineVariantDark,
    inverseSurface = GkPalette.inverseSurfaceDark,
    inverseOnSurface = GkPalette.inverseOnSurfaceDark,
    inversePrimary = GkPalette.inversePrimaryDark,
    surfaceContainerLowest = GkPalette.surfaceContainerLowestDark,
    surfaceContainerLow = GkPalette.surfaceContainerLowDark,
    surfaceContainer = GkPalette.surfaceContainerDark,
    surfaceContainerHigh = GkPalette.surfaceContainerHighDark,
    surfaceContainerHighest = GkPalette.surfaceContainerHighestDark,
    surfaceBright = GkPalette.surfaceBrightDark,
    surfaceDim = GkPalette.surfaceDimDark,
)

// Guard role gets its own blue-accented scheme, matching Garud-Kavach-Guard's PWA exactly
// (see GkGuardPalette) rather than the orange admin brand — the two web apps are genuinely
// different products with different palettes, and this app follows suit per role.
private val GuardLightColors = lightColorScheme(
    primary = GkGuardPalette.primaryLight,
    onPrimary = GkGuardPalette.onPrimaryLight,
    primaryContainer = GkGuardPalette.primaryContainerLight,
    onPrimaryContainer = GkGuardPalette.onPrimaryContainerLight,
    secondary = GkGuardPalette.secondaryLight,
    onSecondary = GkGuardPalette.onSecondaryLight,
    secondaryContainer = GkGuardPalette.secondaryContainerLight,
    onSecondaryContainer = GkGuardPalette.onSecondaryContainerLight,
    tertiary = GkGuardPalette.tertiaryLight,
    onTertiary = GkGuardPalette.onTertiaryLight,
    tertiaryContainer = GkGuardPalette.tertiaryContainerLight,
    onTertiaryContainer = GkGuardPalette.onTertiaryContainerLight,
    error = GkGuardPalette.errorLight,
    onError = GkGuardPalette.onErrorLight,
    errorContainer = GkGuardPalette.errorContainerLight,
    onErrorContainer = GkGuardPalette.onErrorContainerLight,
    background = GkGuardPalette.backgroundLight,
    onBackground = GkGuardPalette.onBackgroundLight,
    surface = GkGuardPalette.surfaceLight,
    onSurface = GkGuardPalette.onSurfaceLight,
    surfaceVariant = GkGuardPalette.surfaceVariantLight,
    onSurfaceVariant = GkGuardPalette.onSurfaceVariantLight,
    outline = GkGuardPalette.outlineLight,
    outlineVariant = GkGuardPalette.outlineVariantLight,
    inverseSurface = GkGuardPalette.inverseSurfaceLight,
    inverseOnSurface = GkGuardPalette.inverseOnSurfaceLight,
    inversePrimary = GkGuardPalette.inversePrimaryLight,
    surfaceContainerLowest = GkGuardPalette.surfaceContainerLowestLight,
    surfaceContainerLow = GkGuardPalette.surfaceContainerLowLight,
    surfaceContainer = GkGuardPalette.surfaceContainerLight,
    surfaceContainerHigh = GkGuardPalette.surfaceContainerHighLight,
    surfaceContainerHighest = GkGuardPalette.surfaceContainerHighestLight,
    surfaceBright = GkGuardPalette.surfaceBrightLight,
    surfaceDim = GkGuardPalette.surfaceDimLight,
)

private val GuardDarkColors = darkColorScheme(
    primary = GkGuardPalette.primaryDark,
    onPrimary = GkGuardPalette.onPrimaryDark,
    primaryContainer = GkGuardPalette.primaryContainerDark,
    onPrimaryContainer = GkGuardPalette.onPrimaryContainerDark,
    secondary = GkGuardPalette.secondaryDark,
    onSecondary = GkGuardPalette.onSecondaryDark,
    secondaryContainer = GkGuardPalette.secondaryContainerDark,
    onSecondaryContainer = GkGuardPalette.onSecondaryContainerDark,
    tertiary = GkGuardPalette.tertiaryDark,
    onTertiary = GkGuardPalette.onTertiaryDark,
    tertiaryContainer = GkGuardPalette.tertiaryContainerDark,
    onTertiaryContainer = GkGuardPalette.onTertiaryContainerDark,
    error = GkGuardPalette.errorDark,
    onError = GkGuardPalette.onErrorDark,
    errorContainer = GkGuardPalette.errorContainerDark,
    onErrorContainer = GkGuardPalette.onErrorContainerDark,
    background = GkGuardPalette.backgroundDark,
    onBackground = GkGuardPalette.onBackgroundDark,
    surface = GkGuardPalette.surfaceDark,
    onSurface = GkGuardPalette.onSurfaceDark,
    surfaceVariant = GkGuardPalette.surfaceVariantDark,
    onSurfaceVariant = GkGuardPalette.onSurfaceVariantDark,
    outline = GkGuardPalette.outlineDark,
    outlineVariant = GkGuardPalette.outlineVariantDark,
    inverseSurface = GkGuardPalette.inverseSurfaceDark,
    inverseOnSurface = GkGuardPalette.inverseOnSurfaceDark,
    inversePrimary = GkGuardPalette.inversePrimaryDark,
    surfaceContainerLowest = GkGuardPalette.surfaceContainerLowestDark,
    surfaceContainerLow = GkGuardPalette.surfaceContainerLowDark,
    surfaceContainer = GkGuardPalette.surfaceContainerDark,
    surfaceContainerHigh = GkGuardPalette.surfaceContainerHighDark,
    surfaceContainerHighest = GkGuardPalette.surfaceContainerHighestDark,
    surfaceBright = GkGuardPalette.surfaceBrightDark,
    surfaceDim = GkGuardPalette.surfaceDimDark,
)

private fun resolveDarkTheme(themeMode: GkThemeMode, systemDark: Boolean) = when (themeMode) {
    GkThemeMode.LIGHT -> false
    GkThemeMode.DARK -> true
    GkThemeMode.SYSTEM -> systemDark
}

/** Orange-branded theme for the Customer/HR/Manager/SuperAdmin/Finance/Auth surfaces. */
@Composable
fun GarudKavachTheme(
    themeMode: GkThemeMode = GkThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (resolveDarkTheme(themeMode, isSystemInDarkTheme())) DarkColors else LightColors
    MaterialTheme(colorScheme = colorScheme, typography = GkTypography, shapes = GkShapes, content = content)
}

/**
 * Blue-branded theme for the Guard role, matching Garud-Kavach-Guard's own PWA palette —
 * see [GkGuardPalette]. The PWA defaults to dark mode, so [GkThemeMode.SYSTEM] here still
 * respects the device setting, but a first-time Guard user on system-default light will see
 * the same blue accent, just against the light Guard scheme rather than the dark one.
 */
@Composable
fun GarudKavachGuardTheme(
    themeMode: GkThemeMode = GkThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (resolveDarkTheme(themeMode, isSystemInDarkTheme())) GuardDarkColors else GuardLightColors
    MaterialTheme(colorScheme = colorScheme, typography = GkTypography, shapes = GkShapes, content = content)
}
