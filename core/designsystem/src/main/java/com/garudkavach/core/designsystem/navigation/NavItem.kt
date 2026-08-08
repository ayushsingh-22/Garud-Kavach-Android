package com.garudkavach.core.designsystem.navigation

import androidx.compose.ui.graphics.vector.ImageVector

/** One entry in a role's drawer/bottom-nav — mirrors a "section" in the web dashboards. */
data class NavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)
