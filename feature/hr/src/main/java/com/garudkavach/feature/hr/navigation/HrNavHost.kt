package com.garudkavach.feature.hr.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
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
import com.garudkavach.shared.guards.presentation.GuardDirectoryRoute
import com.garudkavach.feature.hr.presentation.HrPayrollRoute
import com.garudkavach.feature.hr.presentation.LeaveRequestsRoute
import com.garudkavach.feature.hr.presentation.ShiftScheduleRoute
import com.garudkavach.feature.hr.presentation.HrOverviewRoute

private val hrNavItems = listOf(
    NavItem(HrDestinations.OVERVIEW, "Overview", Icons.Filled.Dashboard),
    NavItem(HrDestinations.GUARD_DIRECTORY, "Guard Directory", Icons.Filled.Groups),
    NavItem(HrDestinations.SHIFTS, "Shifts", Icons.Filled.Schedule),
    NavItem(HrDestinations.PAYROLL, "Payroll", Icons.Filled.Payments),
    NavItem(HrDestinations.LEAVES, "Leaves", Icons.Filled.EventBusy),
)

@Composable
fun HrNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkDrawerScaffold(
        title = "HR",
        navItems = hrNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(HrDestinations.OVERVIEW) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onLogout = onLogout,
        topBarActions = { NotificationBell() },
        floatingActionButton = { ChatFab() },
    ) { padding ->
        NavHost(navController = navController, startDestination = HrDestinations.OVERVIEW) {
            composable(HrDestinations.OVERVIEW) {
                HrOverviewRoute(
                    onOpenShifts = { navController.navigate(HrDestinations.SHIFTS) },
                    onOpenLeaves = { navController.navigate(HrDestinations.LEAVES) },
                    onOpenPayroll = { navController.navigate(HrDestinations.PAYROLL) },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(HrDestinations.GUARD_DIRECTORY) {
                GuardDirectoryRoute(title = "Guard Directory", modifier = Modifier.padding(padding))
            }
            composable(HrDestinations.SHIFTS) { ShiftScheduleRoute(Modifier.padding(padding)) }
            composable(HrDestinations.PAYROLL) { HrPayrollRoute(Modifier.padding(padding)) }
            composable(HrDestinations.LEAVES) { LeaveRequestsRoute(Modifier.padding(padding)) }
        }
    }
}
