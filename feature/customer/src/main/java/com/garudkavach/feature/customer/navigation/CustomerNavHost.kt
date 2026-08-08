package com.garudkavach.feature.customer.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Home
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
import com.garudkavach.feature.customer.presentation.CustomerProfileRoute
import com.garudkavach.feature.customer.presentation.MyBookingsRoute
import com.garudkavach.feature.customer.presentation.NewBookingRoute
import com.garudkavach.feature.customer.presentation.CustomerOverviewRoute

private val customerNavItems = listOf(
    NavItem(CustomerDestinations.OVERVIEW, "Overview", Icons.Filled.Home),
    NavItem(CustomerDestinations.MY_BOOKINGS, "Bookings", Icons.Filled.ListAlt),
    NavItem(CustomerDestinations.NEW_BOOKING, "New Booking", Icons.Filled.AddCircle),
    NavItem(CustomerDestinations.PROFILE, "Profile", Icons.Filled.Person),
)

@Composable
fun CustomerNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkBottomNavScaffold(
        title = "Garud Kavach",
        navItems = customerNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            if (currentRoute?.destination?.route != route) {
                navController.navigate(route) {
                    popUpTo(CustomerDestinations.OVERVIEW) { inclusive = false }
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
        floatingActionButton = {
            ChatFab(
                onNavigateToBooking = {
                    navController.navigate(CustomerDestinations.NEW_BOOKING) {
                        popUpTo(CustomerDestinations.OVERVIEW) { inclusive = false }
                        launchSingleTop = true
                    }
                },
            )
        },
    ) { padding ->
        NavHost(navController = navController, startDestination = CustomerDestinations.OVERVIEW) {
            composable(CustomerDestinations.OVERVIEW) {
                CustomerOverviewRoute(
                    onNewBooking = { navController.navigate(CustomerDestinations.NEW_BOOKING) },
                    onOpenBookings = { navController.navigate(CustomerDestinations.MY_BOOKINGS) },
                    onOpenProfile = { navController.navigate(CustomerDestinations.PROFILE) },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(CustomerDestinations.MY_BOOKINGS) { MyBookingsRoute(Modifier.padding(padding)) }
            composable(CustomerDestinations.NEW_BOOKING) {
                NewBookingRoute(
                    onViewBookings = {
                        navController.navigate(CustomerDestinations.MY_BOOKINGS) {
                            popUpTo(CustomerDestinations.MY_BOOKINGS) { inclusive = true }
                        }
                    },
                    modifier = Modifier.padding(padding),
                )
            }
            composable(CustomerDestinations.PROFILE) { CustomerProfileRoute(Modifier.padding(padding)) }
        }
    }
}
