package com.garudkavach.core.designsystem.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/** Simplified Material width classes (thresholds per Android's official breakpoint guidance). */
enum class GkWindowWidthSizeClass { COMPACT, MEDIUM, EXPANDED }

@Composable
@ReadOnlyComposable
fun rememberWindowWidthSizeClass(): GkWindowWidthSizeClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp >= 840 -> GkWindowWidthSizeClass.EXPANDED
        widthDp >= 600 -> GkWindowWidthSizeClass.MEDIUM
        else -> GkWindowWidthSizeClass.COMPACT
    }
}
