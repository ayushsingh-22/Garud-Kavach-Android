package com.garudkavach.android.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.auth.session.SessionState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.GarudKavachGuardTheme
import com.garudkavach.core.designsystem.theme.GarudKavachTheme
import com.garudkavach.core.network.model.Role
import com.garudkavach.feature.auth.navigation.AuthNavHost
import com.garudkavach.feature.customer.navigation.CustomerNavHost
import com.garudkavach.feature.finance.navigation.FinanceNavHost
import com.garudkavach.feature.guard.navigation.GuardNavHost
import com.garudkavach.feature.hr.navigation.HrNavHost
import com.garudkavach.feature.manager.navigation.ManagerNavHost
import com.garudkavach.feature.superadmin.navigation.SuperAdminNavHost

/**
 * App root: picks an entirely separate NavHost per role rather than trying to attach/detach
 * nested graphs within one shared NavHost — see IMPLEMENTATION_PLAN.md §5, §7. Login/logout
 * don't navigate explicitly; they mutate `TokenManager`'s persisted session, which flows
 * through `SessionManager` and causes this composable to recompose into a different branch.
 *
 * Theme is picked here too, not in `MainActivity` — the Guard role ports its own PWA's blue
 * brand (`GarudKavachGuardTheme`) while every other role/the logged-out state uses the shared
 * orange admin brand (`GarudKavachTheme`), so the choice needs the resolved [Role].
 */
@Composable
fun RootNavGraph(viewModel: RootViewModel = hiltViewModel()) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    when (val state = sessionState) {
        SessionState.Loading -> GarudKavachTheme(themeMode) { GkLoadingState() }
        SessionState.LoggedOut -> GarudKavachTheme(themeMode) { AuthNavHost() }
        is SessionState.LoggedIn -> when (state.role) {
            Role.GUARD -> GarudKavachGuardTheme(themeMode) { GuardNavHost(onLogout = viewModel::logout) }
            else -> GarudKavachTheme(themeMode) {
                when (state.role) {
                    Role.SUPERADMIN -> SuperAdminNavHost(onLogout = viewModel::logout)
                    Role.MANAGER -> ManagerNavHost(onLogout = viewModel::logout)
                    Role.HR -> HrNavHost(onLogout = viewModel::logout)
                    Role.FINANCE -> FinanceNavHost(onLogout = viewModel::logout)
                    Role.CUSTOMER -> CustomerNavHost(onLogout = viewModel::logout)
                    Role.GUARD -> Unit // unreachable — handled above
                }
            }
        }
    }
}
