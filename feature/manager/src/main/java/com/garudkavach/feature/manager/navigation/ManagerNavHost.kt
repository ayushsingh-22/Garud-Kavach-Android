package com.garudkavach.feature.manager.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Modifier
import com.garudkavach.core.designsystem.navigation.NavItem
import com.garudkavach.core.designsystem.scaffold.GkDrawerScaffold
import com.garudkavach.core.notifications.NotificationBell
import com.garudkavach.shared.chat.presentation.ChatFab
import com.garudkavach.shared.queries.presentation.QueryManagementRoute
import com.garudkavach.shared.guards.presentation.GuardDirectoryRoute
import com.garudkavach.shared.guards.presentation.GuardTrackingRoute
import com.garudkavach.shared.guards.presentation.LiveMapRoute
import com.garudkavach.shared.audit.AuditLogRoute
import com.garudkavach.shared.overview.ManagerOverviewRoute

private val managerNavItems = listOf(
    NavItem(ManagerDestinations.OVERVIEW, "Overview", Icons.Filled.Dashboard),
    NavItem(ManagerDestinations.QUERIES, "Queries", Icons.Filled.Assignment),
    NavItem(ManagerDestinations.GUARDS, "Guards", Icons.Filled.Shield),
    NavItem(ManagerDestinations.TRACKING, "Tracking", Icons.Filled.LocationOn),
    NavItem(ManagerDestinations.MAP, "Live Map", Icons.Filled.Map),
    NavItem(ManagerDestinations.AUDIT, "Audit Log", Icons.Filled.History),
)

@Composable
fun ManagerNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkDrawerScaffold(
        title = "Manager",
        navItems = managerNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(ManagerDestinations.OVERVIEW) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onLogout = onLogout,
        topBarActions = { NotificationBell() },
        floatingActionButton = { ChatFab() },
    ) { padding ->
        NavHost(navController = navController, startDestination = ManagerDestinations.OVERVIEW) {
            composable(ManagerDestinations.OVERVIEW) {
                ManagerOverviewRoute(
                    onOpenQueries = { navController.navigate(ManagerDestinations.QUERIES) },
                    onOpenGuards = { navController.navigate(ManagerDestinations.GUARDS) },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(ManagerDestinations.QUERIES) { QueryManagementRoute(Modifier.padding(padding)) }
            composable(ManagerDestinations.GUARDS) {
                GuardDirectoryRoute(title = "Guard Management", modifier = Modifier.padding(padding))
            }
            composable(ManagerDestinations.TRACKING) { GuardTrackingRoute(Modifier.padding(padding)) }
            composable(ManagerDestinations.MAP) { LiveMapRoute(Modifier.padding(padding)) }
            composable(ManagerDestinations.AUDIT) { AuditLogRoute(Modifier.padding(padding)) }
        }
    }
}
