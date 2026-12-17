package com.garudkavach.feature.auth.navigation

import androidx.compose.runtime.LaunchedEffect
import com.garudkavach.feature.auth.demo.DemoPickerRoute
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.garudkavach.feature.auth.guardlogin.GuardLoginRoute
import com.garudkavach.feature.auth.login.LoginRoute
import com.garudkavach.feature.auth.register.RegisterRoute
import com.garudkavach.feature.auth.signup.SignupRoute
import com.garudkavach.feature.auth.unauthorized.UnauthorizedScreen

/**
 * Rendered by the app-level RootNavGraph whenever `SessionManager.sessionState` is
 * `LoggedOut` — see IMPLEMENTATION_PLAN.md §7. Successful login/signup-then-login/guard-login
 * don't navigate anywhere from within this graph: they persist tokens, which flips the
 * session state and causes RootNavGraph to swap this entire NavHost out for the matching
 * role's nav host.
 */
@Composable
fun AuthNavHost(
    navController: NavHostController = rememberNavController(),
    demoPickerRequest: Any? = null,
) {
    // Each `garudkavach://demo` link without a role (a new, non-null request) opens the picker,
    // stacked above Login so Back returns to sign-in.
    LaunchedEffect(demoPickerRequest) {
        if (demoPickerRequest != null) navController.navigate(AuthDestinations.DEMO) { launchSingleTop = true }
    }
    NavHost(navController = navController, startDestination = AuthDestinations.LOGIN) {
        composable(AuthDestinations.LOGIN) {
            LoginRoute(
                onNavigateToSignup = { navController.navigate(AuthDestinations.SIGNUP) },
                onNavigateToRegister = { navController.navigate(AuthDestinations.REGISTER) },
                onNavigateToGuardLogin = { navController.navigate(AuthDestinations.GUARD_LOGIN) },
                onNavigateToDemo = { navController.navigate(AuthDestinations.DEMO) },
            )
        }
        composable(AuthDestinations.DEMO) {
            DemoPickerRoute(onBack = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) })
        }
        composable(AuthDestinations.SIGNUP) {
            SignupRoute(
                onSignupComplete = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) },
                onBackToLogin = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) },
            )
        }
        composable(AuthDestinations.REGISTER) {
            RegisterRoute(
                onRegisterComplete = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) },
                onBackToLogin = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) },
            )
        }
        composable(AuthDestinations.GUARD_LOGIN) {
            GuardLoginRoute(onBackToLogin = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) })
        }
        composable(AuthDestinations.UNAUTHORIZED) {
            UnauthorizedScreen(onGoBack = { navController.popBackStack(AuthDestinations.LOGIN, inclusive = false) })
        }
    }
}
