package com.garudkavach.core.network.demo

import android.util.Base64
import com.garudkavach.core.network.model.Role

/**
 * Offline demo mode (no backend, no credentials) for showing the app to people who don't
 * have an account — the Android counterpart of the Guard PWA's `/demo` route.
 *
 * A demo session is an ordinary session whose tokens are locally minted: the access token is
 * an unsigned JWT carrying the chosen role (so `TokenManager`/`SessionManager`/`RootNavGraph`
 * route into that role's nav host exactly as after a real login) and the refresh token is
 * [REFRESH_TOKEN]. While those tokens are stored, [DemoInterceptor] answers every API call
 * from [DemoStore] and the WebSocket clients simulate their pushes — nothing reaches the server.
 * Logging out clears the tokens, which ends the demo.
 */
object DemoMode {

    /** Roles offered in the demo. The Guard role is showcased by the Guard PWA's own demo. */
    val ROLES: List<Role> = listOf(Role.SUPERADMIN, Role.MANAGER, Role.HR, Role.FINANCE, Role.CUSTOMER)

    const val REFRESH_TOKEN = "gk-demo-refresh"
    private const val SIGNATURE = "gk-demo"

    /** Deep link that opens the demo: `garudkavach://demo` (role picker) or `garudkavach://demo/<role>`. */
    const val DEEP_LINK_SCHEME = "garudkavach"
    const val DEEP_LINK_HOST = "demo"

    fun isDemoToken(token: String?): Boolean = token?.endsWith(".$SIGNATURE") == true

    fun accessTokenFor(role: Role): String {
        val flags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val header = Base64.encodeToString("""{"alg":"none","typ":"JWT"}""".toByteArray(), flags)
        val wireRole = role.name.lowercase()
        val payload = Base64.encodeToString(
            """{"user_id":"${DemoStore.userIdFor(role)}","role":"$wireRole","exp":4102444800,"demo":true}""".toByteArray(),
            flags,
        )
        return "$header.$payload.$SIGNATURE"
    }

    fun displayName(role: Role): String = when (role) {
        Role.SUPERADMIN -> "Super Admin"
        Role.MANAGER -> "Manager"
        Role.HR -> "HR"
        Role.FINANCE -> "Finance"
        Role.CUSTOMER -> "Customer"
        Role.GUARD -> "Guard"
    }

    fun description(role: Role): String = when (role) {
        Role.SUPERADMIN -> "Full oversight: live map, staff, finance, audit logs"
        Role.MANAGER -> "Client queries, guard assignment, live tracking"
        Role.HR -> "Guard directory, shifts, payroll, leave approvals"
        Role.FINANCE -> "Revenue & P&L, invoices, expenses, payroll"
        Role.CUSTOMER -> "Book security services and track bookings"
        Role.GUARD -> "Duty controls, SOS, incident reports"
    }
}
