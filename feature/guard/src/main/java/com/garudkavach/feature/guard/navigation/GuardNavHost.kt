
package com.garudkavach.feature.guard.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Modifier
import com.garudkavach.core.designsystem.navigation.NavItem
import com.garudkavach.core.designsystem.scaffold.GkBottomNavScaffold
import com.garudkavach.core.notifications.NotificationBell
import com.garudkavach.shared.chat.presentation.ChatFab
import com.garudkavach.feature.guard.presentation.GuardProfileRoute
import com.garudkavach.feature.guard.presentation.GuardShiftScheduleRoute
import com.garudkavach.feature.guard.presentation.GuardHomeRoute
import com.garudkavach.feature.guard.presentation.IncidentReportRoute

private val guardNavItems = listOf(
    NavItem(GuardDestinations.HOME, "Home", Icons.Filled.Home),
    NavItem(GuardDestinations.INCIDENT_REPORT, "Report", Icons.Filled.Report),
    NavItem(GuardDestinations.SHIFTS, "Shifts", Icons.Filled.Schedule),
    NavItem(GuardDestinations.PROFILE, "Profile", Icons.Filled.Person),
)

/** Mirrors the Guard PWA's 4-tab layout (`Garud-Kavach-Guard/src/App.jsx`). */
@Composable
fun GuardNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkBottomNavScaffold(
        title = "Garud Kavach Guard",
        navItems = guardNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            if (currentRoute?.destination?.route != route) {
                navController.navigate(route) {
                    popUpTo(GuardDestinations.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
        },
        actions = {
            NotificationBell()
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out")
            }
        },
        floatingActionButton = { ChatFab() },
    ) { padding ->
        NavHost(navController = navController, startDestination = GuardDestinations.HOME) {
            composable(GuardDestinations.HOME) {
                GuardHomeRoute(
                    onOpenShifts = { navController.navigate(GuardDestinations.SHIFTS) },
                    onOpenProfile = { navController.navigate(GuardDestinations.PROFILE) },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(GuardDestinations.INCIDENT_REPORT) {
                IncidentReportRoute(
                    onDone = { navController.navigate(GuardDestinations.HOME) { popUpTo(GuardDestinations.HOME) { inclusive = true } } },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(GuardDestinations.SHIFTS) { GuardShiftScheduleRoute(Modifier.padding(padding)) }
            composable(GuardDestinations.PROFILE) { GuardProfileRoute(Modifier.padding(padding)) }
        }
    }
}
