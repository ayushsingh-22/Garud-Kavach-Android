package com.garudkavach.android.navigation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.auth.session.SessionState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.BrandOrangeDark
import com.garudkavach.core.designsystem.theme.GarudKavachGuardTheme
import com.garudkavach.core.designsystem.theme.GarudKavachTheme
import com.garudkavach.core.designsystem.theme.GkNavyDark
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.model.Role
import com.garudkavach.feature.auth.navigation.AuthNavHost
import com.garudkavach.feature.customer.navigation.CustomerNavHost
import com.garudkavach.feature.finance.navigation.FinanceNavHost
import com.garudkavach.feature.guard.navigation.GuardNavHost
import com.garudkavach.feature.hr.navigation.HrNavHost
import com.garudkavach.feature.manager.navigation.ManagerNavHost
import com.garudkavach.feature.superadmin.navigation.SuperAdminNavHost

/** A `garudkavach://demo[/<role>]` link; [nonce] makes every click a distinct request. */
data class DemoLink(val role: Role?, val nonce: Long = System.nanoTime())

/**
 * App root: picks an entirely separate NavHost per role rather than trying to attach/detach
 * nested graphs within one shared NavHost — see IMPLEMENTATION_PLAN.md §5, §7. Login/logout
 * don't navigate explicitly; they mutate `TokenManager`'s persisted session, which flows
 * through `SessionManager` and causes this composable to recompose into a different branch.
 *
 * Theme is picked here too, not in `MainActivity` — the Guard role ports its own PWA's blue
 * brand (`GarudKavachGuardTheme`) while every other role/the logged-out state uses the shared
 * orange admin brand (`GarudKavachTheme`), so the choice needs the resolved [Role].
 *
 * Demo sessions (see [DemoMode]) render the same nav hosts under a [DemoBanner].
 */
@Composable
fun RootNavGraph(
    demoLink: DemoLink? = null,
    onDemoLinkHandled: () -> Unit = {},
    viewModel: RootViewModel = hiltViewModel(),
) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // A link naming a role starts that demo straight away (never over a real signed-in session).
    LaunchedEffect(demoLink) {
        val role = demoLink?.role ?: return@LaunchedEffect
        if (!viewModel.startDemo(role)) {
            Toast.makeText(context, "Sign out first to open the demo.", Toast.LENGTH_LONG).show()
        }
        onDemoLinkHandled()
    }

    when (val state = sessionState) {
        SessionState.Loading -> GarudKavachTheme(themeMode) { GkLoadingState() }
        SessionState.LoggedOut -> GarudKavachTheme(themeMode) {
            AuthNavHost(demoPickerRequest = demoLink?.takeIf { it.role == null })
        }
        is SessionState.LoggedIn -> when (state.role) {
            Role.GUARD -> GarudKavachGuardTheme(themeMode) { GuardNavHost(onLogout = viewModel::logout) }
            else -> GarudKavachTheme(themeMode) {
                Column(Modifier.fillMaxSize()) {
                    if (state.isDemo) {
                        DemoBanner(role = state.role, onSwitchRole = { viewModel.startDemo(it) }, onExit = viewModel::logout)
                    }
                    Box(Modifier.weight(1f)) {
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
    }
}

/** Always-visible strip so a demo is never mistaken for live data; switch role or exit from here. */
@Composable
private fun DemoBanner(role: Role, onSwitchRole: (Role) -> Unit, onExit: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(color = GkNavyDark, contentColor = Color.White) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "DEMO",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = GkNavyDark,
                modifier = Modifier
                    .background(BrandOrangeDark, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box {
                Row(
                    modifier = Modifier
                        .clickable { menuOpen = true }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Viewing as ", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    Text(DemoMode.displayName(role), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Switch demo role", modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DemoMode.ROLES.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(DemoMode.displayName(option)) },
                            leadingIcon = {
                                if (option == role) Icon(Icons.Filled.Check, contentDescription = null)
                                else Box(Modifier.size(8.dp).background(Color.Transparent, CircleShape))
                            },
                            onClick = {
                                menuOpen = false
                                if (option != role) onSwitchRole(option)
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onExit) {
                Text("Exit demo", color = BrandOrangeDark, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
