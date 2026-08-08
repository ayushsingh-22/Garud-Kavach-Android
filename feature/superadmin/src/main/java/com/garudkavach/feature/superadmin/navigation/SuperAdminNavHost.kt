package com.garudkavach.feature.superadmin.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.garudkavach.core.designsystem.navigation.NavItem
import com.garudkavach.core.designsystem.scaffold.GkDrawerScaffold
import com.garudkavach.core.notifications.NotificationBell
import com.garudkavach.shared.chat.presentation.ChatFab
import com.garudkavach.shared.queries.presentation.QueryManagementRoute
import com.garudkavach.shared.guards.presentation.GuardDirectoryRoute
import com.garudkavach.shared.guards.presentation.GuardTrackingRoute
import com.garudkavach.shared.guards.presentation.LiveMapRoute
import com.garudkavach.shared.finance.presentation.EnhancedFinanceOverviewRoute
import com.garudkavach.shared.audit.AuditLogRoute
import com.garudkavach.feature.superadmin.staff.StaffManagementRoute
import com.garudkavach.shared.overview.SuperAdminOverviewRoute

private val superAdminNavItems = listOf(
    NavItem(SuperAdminDestinations.OVERVIEW, "Overview", Icons.Filled.Dashboard),
    NavItem(SuperAdminDestinations.QUERIES, "Queries", Icons.Filled.Assignment),
    NavItem(SuperAdminDestinations.GUARDS, "Guards", Icons.Filled.Shield),
    NavItem(SuperAdminDestinations.TRACKING, "Tracking", Icons.Filled.LocationOn),
    NavItem(SuperAdminDestinations.MAP, "Live Map", Icons.Filled.Map),
    NavItem(SuperAdminDestinations.STAFF, "Staff", Icons.Filled.People),
    NavItem(SuperAdminDestinations.FINANCE, "Finance", Icons.Filled.AccountBalance),
    NavItem(SuperAdminDestinations.AUDIT, "Audit Log", Icons.Filled.History),
)

@Composable
fun SuperAdminNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkDrawerScaffold(
        title = "SuperAdmin",
        navItems = superAdminNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(SuperAdminDestinations.OVERVIEW) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onLogout = onLogout,
        topBarActions = { NotificationBell() },
        floatingActionButton = { ChatFab() },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = SuperAdminDestinations.OVERVIEW,
        ) {
            composable(SuperAdminDestinations.OVERVIEW) {
                SuperAdminOverviewRoute(
                    onOpenQueries = { navController.navigate(SuperAdminDestinations.QUERIES) },
                    onOpenGuards = { navController.navigate(SuperAdminDestinations.GUARDS) },
                    onOpenFinance = { navController.navigate(SuperAdminDestinations.FINANCE) },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(SuperAdminDestinations.QUERIES) { QueryManagementRoute(Modifier.padding(padding)) }
            composable(SuperAdminDestinations.GUARDS) {
                GuardDirectoryRoute(title = "Guard Management", modifier = Modifier.padding(padding))
            }
            composable(SuperAdminDestinations.TRACKING) { GuardTrackingRoute(Modifier.padding(padding)) }
            composable(SuperAdminDestinations.MAP) { LiveMapRoute(Modifier.padding(padding)) }
            composable(SuperAdminDestinations.STAFF) { StaffManagementRoute(Modifier.padding(padding)) }
            composable(SuperAdminDestinations.FINANCE) { EnhancedFinanceOverviewRoute(Modifier.padding(padding)) }
            composable(SuperAdminDestinations.AUDIT) { AuditLogRoute(Modifier.padding(padding)) }
        }
    }
}
