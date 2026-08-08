package com.garudkavach.feature.finance.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RequestQuote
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
import com.garudkavach.shared.finance.presentation.ExpensesRoute
import com.garudkavach.shared.finance.presentation.EnhancedFinanceOverviewRoute
import com.garudkavach.shared.finance.presentation.FinancePayrollRoute
import com.garudkavach.shared.finance.presentation.InvoicesRoute

private val financeNavItems = listOf(
    NavItem(FinanceDestinations.OVERVIEW, "P&L Overview", Icons.Filled.AccountBalance),
    NavItem(FinanceDestinations.INVOICES, "Invoices", Icons.Filled.Receipt),
    NavItem(FinanceDestinations.EXPENSES, "Expenses", Icons.Filled.RequestQuote),
    NavItem(FinanceDestinations.PAYROLL, "Payroll", Icons.Filled.Payments),
)

@Composable
fun FinanceNavHost(onLogout: () -> Unit) {
    val navController: NavHostController = rememberNavController()
    val currentRoute by navController.currentBackStackEntryAsState()

    GkDrawerScaffold(
        title = "Finance",
        navItems = financeNavItems,
        currentRoute = currentRoute?.destination?.route,
        onNavigate = { route ->
            navController.navigate(route) {
                popUpTo(FinanceDestinations.OVERVIEW) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onLogout = onLogout,
        topBarActions = { NotificationBell() },
        floatingActionButton = { ChatFab() },
    ) { padding ->
        NavHost(navController = navController, startDestination = FinanceDestinations.OVERVIEW) {
            composable(FinanceDestinations.OVERVIEW) { EnhancedFinanceOverviewRoute(Modifier.padding(padding)) }
            composable(FinanceDestinations.INVOICES) { InvoicesRoute(Modifier.padding(padding)) }
            composable(FinanceDestinations.EXPENSES) { ExpensesRoute(Modifier.padding(padding)) }
            composable(FinanceDestinations.PAYROLL) { FinancePayrollRoute(Modifier.padding(padding)) }
        }
    }
}
