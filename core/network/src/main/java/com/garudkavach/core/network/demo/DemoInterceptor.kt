package com.garudkavach.core.network.demo

import com.garudkavach.core.network.auth.JwtUtils
import com.garudkavach.core.network.auth.TokenManager
import com.garudkavach.core.network.model.ApiMessage
import com.garudkavach.core.network.model.AutoAssignResult
import com.garudkavach.core.network.model.BookingSubmissionResponse
import com.garudkavach.core.network.model.ChatResponse
import com.garudkavach.core.network.model.CreateStaffResponse
import com.garudkavach.core.network.model.IncidentCreateResponse
import com.garudkavach.core.network.model.IncidentSeverity
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.core.network.model.Role
import com.garudkavach.core.network.model.ShiftStatus
import com.garudkavach.core.network.model.TokenPair
import com.garudkavach.core.network.model.UpdateStatusResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.serializer
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Answers every API call locally while a demo session is active (see [DemoMode]); otherwise a
 * no-op pass-through. Responses are produced by encoding the app's own model classes with the
 * app's own [Json], so they always decode exactly like real server responses.
 */
@Singleton
class DemoInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val store: DemoStore,
    private val json: Json,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenManager.accessToken
        if (!DemoMode.isDemoToken(token)) return chain.proceed(request)

        // A short pause so loading states and pull-to-refresh look natural.
        Thread.sleep(LATENCY_MS)
        val role = JwtUtils.decode(token!!)?.role ?: Role.CUSTOMER
        return try {
            val body = route(request, role)
            if (body == null) respond(request, 404, """{"error":"This action isn't available in the demo."}""")
            else respond(request, 200, body)
        } catch (e: Exception) {
            respond(request, 400, """{"error":"Demo: ${e.message?.replace("\"", "'") ?: "invalid request"}"}""")
        }
    }

    private fun respond(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Demo")
            .body(body.toResponseBody(JSON_MEDIA_TYPE))
            .build()

    private inline fun <reified T> ok(value: T): String = json.encodeToString(serializer<T>(), value)

    @Suppress("CyclomaticComplexMethod")
    private fun route(request: Request, role: Role): String? {
        val method = request.method
        val path = request.url.encodedPath.substringAfter("/api/", "").trimEnd('/')
        val seg = path.split('/')
        val id = seg.getOrNull(1)?.toIntOrNull()
        val q = { name: String -> request.url.queryParameter(name) }

        return when {
            // ── Auth / common ──
            path == "logout" -> EMPTY
            path == "auth/refresh" -> ok(TokenPair(tokenManager.accessToken.orEmpty(), DemoMode.REFRESH_TOKEN))
            path == "check-login" -> ok(store.currentUser(role))
            path == "health" || path == "devices/register" -> EMPTY
            path == "notifications" -> ok(store.notifications(role))
            path == "notifications/read" -> {
                val ids = body(request)?.get("ids")?.let { it as? JsonArray }?.mapNotNull { it.jsonPrimitive.intOrNull }.orEmpty()
                store.markRead(role, ids); EMPTY
            }
            path == "chat" -> ok(ChatResponse(store.chatReply(body(request).str("message").orEmpty())))

            // ── Customer ──
            path == "customer/profile" && method == "GET" -> ok(store.customerProfile())
            path == "customer/profile" && method == "PUT" -> {
                val b = body(request)
                store.updateCustomerProfile(b.str("name"), b.str("phone"), b.str("company"), b.str("address"))
                ok(ApiMessage("Profile updated"))
            }
            path == "customer/password" -> ok(ApiMessage("Password updated (demo, nothing was changed)"))
            path == "customer/queries" -> ok(store.customerQueries())
            path == "add-query" -> {
                val b = body(request)
                val addons = listOf("cameraRequired", "vehicleRequired", "firstAid", "walkieTalkie", "bulletProof", "fireSafety")
                    .associateWith { b.bool(it) }
                val newId = store.addBooking(
                    service = b.str("service") ?: "Corporate Guards", guardsNeeded = b.str("numGuards") ?: "1",
                    durationType = b.str("durationType") ?: "hours", durationValue = b.str("durationValue") ?: "1",
                    message = b.str("message").orEmpty(), cost = b.num("cost") ?: 0.0, addons = addons,
                )
                ok(BookingSubmissionResponse("Booking received", newId))
            }

            // ── Finance ──
            path == "finance/invoices" -> ok(store.invoices(q("status")))
            seg[0] == "finance" && seg.getOrNull(1) == "invoices" && seg.size == 3 -> {
                val invoiceId = seg[2].toInt()
                if (method == "PUT") { store.setInvoiceStatus(invoiceId, body(request).str("status") ?: "paid"); EMPTY }
                else store.invoice(invoiceId)?.let { ok(it) }
            }
            path == "finance/reports" -> ok(store.financeReport(q("month").orEmpty()))
            path == "finance/overview" -> ok(store.financeOverview(q("month").orEmpty()))
            path == "finance/expenses" && method == "POST" -> {
                val b = body(request)
                ok(store.addExpense(b.str("category"), b.str("description"), b.num("amount") ?: 0.0,
                    b.str("expense_date") ?: java.time.LocalDate.now().toString()))
            }
            path == "finance/expenses" -> ok(store.expenses())
            seg[0] == "finance" && seg.getOrNull(1) == "expenses" && seg.size == 3 -> store.expense(seg[2].toInt())?.let { ok(it) }
            path == "finance/payroll" -> ok(store.payroll(q("month")))
            seg[0] == "finance" && seg.getOrNull(1) == "payroll" && seg.size == 3 -> {
                val payrollId = seg[2].toInt()
                if (method == "PUT") { store.setPayrollStatus(payrollId, body(request).str("status") ?: "paid"); EMPTY }
                else store.payrollDetail(payrollId)?.let { ok(it) }
            }

            // ── Guard persona (not offered in the demo picker; kept consistent anyway) ──
            path == "guard/profile" -> store.guard(101)?.let { ok(it) }
            path == "guard/shifts" -> ok(store.shifts(java.time.YearMonth.now().toString()).filter { it.guardId == 101 })
            path == "guard/incidents" -> {
                val f = multipartFields(request)
                val severity = IncidentSeverity.entries.firstOrNull { it.name.equals(f["severity"], true) } ?: IncidentSeverity.MEDIUM
                ok(IncidentCreateResponse(store.addIncident(f["title"] ?: "Incident", severity, f["description"])))
            }

            // ── Guard management (SuperAdmin / Manager / HR) ──
            path == "guards" && method == "GET" -> ok(store.guards())
            path == "guards" && method == "POST" -> ok(store.upsertGuard(null, multipartFields(request)))
            path == "guards/expiring" || path == "hr/guards/expiring" -> ok(store.expiringGuards())
            path == "guards/live" -> ok(store.liveGuards())
            seg[0] == "guards" && id != null && seg.size == 2 -> when (method) {
                "PUT" -> ok(store.upsertGuard(id, multipartFields(request)))
                "DELETE" -> { store.deleteGuard(id); EMPTY }
                else -> store.guard(id)?.let { ok(it) }
            }
            seg[0] == "guards" && id != null && seg.getOrNull(2) == "assign" -> {
                store.assignGuard(id, body(request).int("query_id") ?: 0); EMPTY
            }
            seg[0] == "guards" && id != null && seg.getOrNull(2) == "token" ->
                ok(mapOf("token" to "demo-guard-$id", "license" to (store.guard(id)?.licenseNo ?: "")))
            seg[0] == "guards" && id != null && seg.getOrNull(2) == "sos" -> { store.clearSos(id); EMPTY }

            // ── HR ──
            path == "hr/shifts" && method == "GET" -> ok(store.shifts(q("month").orEmpty()))
            path == "hr/shifts" && method == "POST" -> {
                val b = body(request)
                ok(store.createShift(b.int("guard_id") ?: 0, b.int("query_id") ?: 0,
                    b.str("start_time").orEmpty(), b.str("end_time").orEmpty()))
            }
            seg[0] == "hr" && seg.getOrNull(1) == "shifts" && seg.size == 3 -> {
                val b = body(request)
                val status = b?.get("status")?.let { json.decodeFromJsonElement(ShiftStatus.serializer(), it) } ?: ShiftStatus.SCHEDULED
                val start = b.str("start_time").orEmpty()
                store.updateShift(seg[2].toInt(), start.take(7).takeIf { it.length == 7 }, start,
                    b.str("end_time").orEmpty(), b.num("actual_hours") ?: 0.0, status)
                EMPTY
            }
            path == "hr/payroll" -> ok(store.payroll(q("month")))
            path == "hr/payroll/finalize" -> { store.finalizePayroll(q("month").orEmpty()); EMPTY }
            path == "hr/leaves" -> ok(store.leaves())
            seg[0] == "hr" && seg.getOrNull(1) == "leaves" && seg.size == 3 -> {
                store.updateLeave(seg[2].toInt(), body(request).str("status") ?: "approved"); EMPTY
            }

            // ── Client queries (Manager / SuperAdmin) ──
            path == "getAllQueries" -> ok(store.allQueries())
            path == "updateStatus" -> {
                val b = body(request)
                val queryId = b.int("id") ?: 0
                val status = b?.get("status")?.let { json.decodeFromJsonElement(QueryStatus.serializer(), it) } ?: QueryStatus.PENDING
                val (assigned, removed) = store.updateQueryStatus(queryId, status)
                ok(UpdateStatusResponse(
                    status = status.displayName, guardsRemoved = removed, assignedGuards = assigned,
                    assignMessage = if (assigned.isNotEmpty()) "${assigned.size} guard(s) assigned" else null,
                    autoAssignWarning = if (status == QueryStatus.IN_PROGRESS && assigned.isEmpty()) "No free guards available right now" else null,
                ))
            }
            seg[0] == "queries" && id != null && seg.getOrNull(2) == "auto-assign" -> {
                val assigned = store.autoAssign(id)
                ok(AutoAssignResult(assigned, if (assigned.isEmpty()) "No free guards available" else "${assigned.size} guard(s) assigned"))
            }

            // ── SuperAdmin ──
            path == "admin/users" && method == "GET" -> ok(store.staff())
            path == "admin/users" && method == "POST" -> {
                val b = body(request)
                ok(CreateStaffResponse(store.createStaff(b.str("name").orEmpty(), b.str("email").orEmpty(), b.str("role") ?: "manager")))
            }
            seg[0] == "admin" && seg.getOrNull(1) == "users" && seg.size == 3 -> {
                val userId = seg[2].toInt()
                if (method == "DELETE") store.deleteStaff(userId)
                else { val b = body(request); store.updateStaff(userId, b.str("name").orEmpty(), b.str("email").orEmpty(), b.str("role") ?: "manager") }
                EMPTY
            }
            path == "admin/audit-logs" -> ok(store.auditLogs())
            path == "analytics" -> ok(store.analytics())
            path == "incidents" -> ok(store.incidents(q("guard_id")?.toIntOrNull()))

            else -> null
        }
    }

    // ── Request body helpers ────────────────────────────────────────────────────────────────

    private fun body(request: Request): JsonObject? {
        val raw = request.body ?: return null
        val buffer = Buffer().also { raw.writeTo(it) }
        return runCatching { json.parseToJsonElement(buffer.readUtf8()).jsonObject }.getOrNull()
    }

    private fun multipartFields(request: Request): Map<String, String> {
        val multipart = request.body as? MultipartBody ?: return emptyMap()
        return multipart.parts.mapNotNull { part ->
            val disposition = part.headers?.get("Content-Disposition") ?: return@mapNotNull null
            if ("filename=" in disposition) return@mapNotNull null
            val name = Regex("name=\"([^\"]+)\"").find(disposition)?.groupValues?.get(1) ?: return@mapNotNull null
            name to Buffer().also { part.body.writeTo(it) }.readUtf8()
        }.toMap()
    }

    private fun JsonObject?.str(key: String): String? =
        (this?.get(key) as? JsonPrimitive)?.takeIf { it.isString || it.content != "null" }?.content
    private fun JsonObject?.num(key: String): Double? = (this?.get(key) as? JsonPrimitive)?.let { it.doubleOrNull ?: it.content.toDoubleOrNull() }
    private fun JsonObject?.int(key: String): Int? = (this?.get(key) as? JsonPrimitive)?.let { it.intOrNull ?: it.content.toIntOrNull() }
    private fun JsonObject?.bool(key: String): Boolean = (this?.get(key) as? JsonPrimitive)?.booleanOrNull == true

    private companion object {
        const val EMPTY = "{}"
        const val LATENCY_MS = 180L
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
