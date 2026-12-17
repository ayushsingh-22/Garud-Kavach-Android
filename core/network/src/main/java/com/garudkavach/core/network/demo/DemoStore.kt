package com.garudkavach.core.network.demo

import com.garudkavach.core.network.model.AnalyticsResponse
import com.garudkavach.core.network.model.AppNotification
import com.garudkavach.core.network.model.AssignedGuard
import com.garudkavach.core.network.model.AuditLogEntry
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.CategoryBreakdown
import com.garudkavach.core.network.model.CustomerProfile
import com.garudkavach.core.network.model.Expense
import com.garudkavach.core.network.model.FinanceOverview
import com.garudkavach.core.network.model.FinanceReport
import com.garudkavach.core.network.model.FinanceTransaction
import com.garudkavach.core.network.model.FinanceTrend
import com.garudkavach.core.network.model.Guard
import com.garudkavach.core.network.model.GuardLocation
import com.garudkavach.core.network.model.GuardStatus
import com.garudkavach.core.network.model.Incident
import com.garudkavach.core.network.model.IncidentSeverity
import com.garudkavach.core.network.model.Invoice
import com.garudkavach.core.network.model.LeaveRequest
import com.garudkavach.core.network.model.MonthlyRevenue
import com.garudkavach.core.network.model.NotificationType
import com.garudkavach.core.network.model.Payroll
import com.garudkavach.core.network.model.PayrollShiftSummary
import com.garudkavach.core.network.model.QueryStatus
import com.garudkavach.core.network.model.Role
import com.garudkavach.core.network.model.ServiceRevenue
import com.garudkavach.core.network.model.Shift
import com.garudkavach.core.network.model.ShiftStatus
import com.garudkavach.core.network.model.TopService
import com.garudkavach.core.network.model.UserDto
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * In-memory data behind [DemoInterceptor]: a believable Bengaluru security-operations company
 * (guards, client sites, bookings, shifts, payroll, invoices, …). Built relative to "now" so
 * dates always look current. Edits made in the demo (approving a leave, booking a service, …)
 * live here until the next [reset], which happens every time a demo session starts.
 */
@Singleton
class DemoStore @Inject constructor() {

    companion object {
        const val CUSTOMER_EMAIL = "vikram.rao@orchidtech.in"

        fun userIdFor(role: Role): String = when (role) {
            Role.SUPERADMIN -> "9001"
            Role.MANAGER -> "9002"
            Role.HR -> "9003"
            Role.FINANCE -> "9004"
            Role.CUSTOMER -> "9005"
            Role.GUARD -> "9006"
        }
    }

    private class Site(val name: String, val lat: Double, val lng: Double)

    private val orchid = Site("Orchid Tech Park, Koramangala", 12.9352, 77.6245)
    private val palace = Site("Palace Grounds, Bellary Road", 13.0012, 77.5920)
    private val lakeside = Site("Prestige Lakeside, Whitefield", 12.9698, 77.7500)
    private val hq = Site("Garud Kavach HQ, Indiranagar", 12.9784, 77.6408)
    private val routeStart = Site("MG Road", 12.9756, 77.6050)
    private val routeEnd = Site("Hebbal", 13.0358, 77.5970)

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private var guards = mutableListOf<Guard>()
    private var queries = mutableListOf<BookingQuery>()
    private var invoices = mutableListOf<Invoice>()
    private var expenses = mutableListOf<Expense>()
    private var leaves = mutableListOf<LeaveRequest>()
    private var staff = mutableListOf<UserDto>()
    private var incidents = mutableListOf<Incident>()
    private var notifications = mutableMapOf<Role, MutableList<AppNotification>>()
    private var auditLogs = mutableListOf<AuditLogEntry>()
    private var customerProfile = CustomerProfile(id = 0, email = CUSTOMER_EMAIL)
    private val payrollStatus = mutableMapOf<Int, String>()
    private val shiftOverrides = mutableMapOf<Int, Shift>()
    private val extraShifts = mutableListOf<Shift>()
    private val clearedSos = mutableSetOf<Int>()
    private var tickCount = 0
    private var nextId = 1000

    init { reset() }

    // ── Time helpers ────────────────────────────────────────────────────────────────────────

    private fun today(): LocalDate = LocalDate.now(zone)
    private fun stamp(daysFromToday: Long, hour: Int, minute: Int = 0): String =
        today().plusDays(daysFromToday).atTime(hour, minute).atZone(zone).toOffsetDateTime()
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    private fun date(daysFromToday: Long): String = today().plusDays(daysFromToday).toString()
    private fun nowStamp(): String = OffsetDateTime.now(zone).withNano(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    private fun newId(): Int = nextId++

    // ── Seed data ───────────────────────────────────────────────────────────────────────────

    @Synchronized
    fun reset() {
        nextId = 1000
        tickCount = 0
        payrollStatus.clear()
        shiftOverrides.clear()
        extraShifts.clear()
        clearedSos.clear()

        fun guard(id: Int, name: String, phone: String, expiryDays: Long, rate: Double, status: GuardStatus = GuardStatus.ACTIVE, query: Int? = null, joinedDaysAgo: Long = 400) =
            Guard(
                id = id, name = name, phone = phone,
                email = name.lowercase().replace(' ', '.') + "@garudkavach.in",
                address = "Bengaluru, Karnataka",
                licenseNo = "KA-PSARA-${2020 + id % 5}-${id * 37}",
                licenseExpiry = date(expiryDays),
                status = status, hourlyRate = rate,
                assignedQueryId = query,
                assignedAt = query?.let { stamp(-(it % 7 + 2).toLong(), 9) },
                createdAt = stamp(-joinedDaysAgo, 10),
            )

        guards = mutableListOf(
            guard(101, "Rajesh Kumar", "+91 98450 10101", 410, 180.0, query = 201, joinedDaysAgo = 900),
            guard(102, "Suresh Yadav", "+91 98450 10102", 260, 170.0, query = 201, joinedDaysAgo = 720),
            guard(103, "Amit Singh", "+91 98450 10103", 18, 175.0, query = 202, joinedDaysAgo = 510),
            guard(104, "Mohit Sharma", "+91 98450 10104", 610, 190.0, query = 202, joinedDaysAgo = 340),
            guard(105, "Deepak Patil", "+91 98450 10105", 95, 165.0, query = 203, joinedDaysAgo = 610),
            guard(106, "Ravi Shankar", "+91 98450 10106", 300, 160.0, status = GuardStatus.ON_LEAVE),
            guard(107, "Arjun Reddy", "+91 98450 10107", 12, 200.0, query = 204, joinedDaysAgo = 820),
            guard(108, "Imran Khan", "+91 98450 10108", 520, 185.0, query = 204, joinedDaysAgo = 280),
            guard(109, "Kiran Gowda", "+91 98450 10109", -20, 150.0, status = GuardStatus.INACTIVE),
            guard(110, "Sanjay Mishra", "+91 98450 10110", 700, 210.0, joinedDaysAgo = 1100),
            guard(111, "Vikas Chauhan", "+91 98450 10111", 140, 170.0, status = GuardStatus.ON_LEAVE),
            guard(112, "Pooja Desai", "+91 98450 10112", 365, 195.0, query = 203, joinedDaysAgo = 450),
        )

        fun query(
            id: Int, name: String, email: String, phone: String, service: String, message: String,
            daysAgo: Long, guards: String, durationType: String, durationValue: String, status: QueryStatus, cost: Double,
            camera: Boolean = false, vehicle: Boolean = false, firstAid: Boolean = false,
            walkie: Boolean = false, bulletProof: Boolean = false, fire: Boolean = false,
        ) = BookingQuery(
            id = id, name = name, email = email, phone = phone, serviceType = service, message = message,
            submittedAt = stamp(-daysAgo, 11, 15), guardCount = guards, durationType = durationType,
            durationValue = durationValue, cameraRequired = camera, vehicleRequired = vehicle, firstAid = firstAid,
            walkieTalkie = walkie, bulletProof = bulletProof, fireSafety = fire, status = status, cost = cost,
        )

        queries = mutableListOf(
            query(201, "Vikram Rao", CUSTOMER_EMAIL, "+91 98860 20101", "Corporate Guards",
                "24x7 guarding for Orchid Tech Park, Koramangala: main gate and basement parking.",
                40, "2", "months", "3", QueryStatus.IN_PROGRESS, 324000.0, camera = true, firstAid = true, walkie = true),
            query(202, "Meera Pillai", "meera@brightevents.in", "+91 99001 20202", "Event Security",
                "Two-day music festival at Palace Grounds. Need crowd control at gates.",
                6, "4", "days", "2", QueryStatus.IN_PROGRESS, 48000.0, firstAid = true, walkie = true, fire = true),
            query(203, "Anil Hegde", "secretary@prestigelakeside.in", "+91 98455 20303", "Society Guards",
                "Gate security and visitor logging for Prestige Lakeside, Whitefield.",
                25, "2", "months", "6", QueryStatus.IN_PROGRESS, 432000.0, camera = true),
            query(204, "Farhan Ali", "ops@swiftlogistics.in", "+91 97400 20404", "Transport Security",
                "Armed escort for high-value cargo from MG Road warehouse to Hebbal.",
                3, "2", "days", "5", QueryStatus.IN_PROGRESS, 90000.0, vehicle = true, walkie = true, bulletProof = true),
            query(205, "Vikram Rao", CUSTOMER_EMAIL, "+91 98860 20101", "CCTV Surveillance",
                "Install and monitor 16 cameras at Orchid Tech Park Block B.",
                2, "1", "months", "1", QueryStatus.PENDING, 65000.0, camera = true),
            query(206, "Sneha Kulkarni", "admin@lakeviewplaza.in", "+91 99860 20606", "Corporate Guards",
                "Lobby and reception security for Lakeview Plaza, Hebbal.",
                1, "3", "months", "12", QueryStatus.PENDING, 972000.0, walkie = true),
            query(207, "Vikram Rao", CUSTOMER_EMAIL, "+91 98860 20101", "Event Security",
                "Annual day at the Orchid Tech Park auditorium, 600 guests.",
                75, "6", "hours", "10", QueryStatus.RESOLVED, 18000.0, firstAid = true),
            query(208, "Rahul Jain", "rahul.jain@example.com", "+91 90080 20808", "Society Guards",
                "Night guard for a 12-flat building in Jayanagar.",
                12, "1", "months", "1", QueryStatus.REJECTED, 36000.0),
        )
        syncAssignments()

        fun invoice(id: Int, q: BookingQuery, status: String, issuedDaysAgo: Long, paidDaysAgo: Long? = null) = Invoice(
            id = id, queryId = q.id, clientName = q.name, clientEmail = q.email, clientPhone = q.phone,
            service = q.serviceType, amount = q.cost, status = status, issuedAt = stamp(-issuedDaysAgo, 10),
            paidAt = paidDaysAgo?.let { stamp(-it, 15) }, paymentRef = paidDaysAgo?.let { "UTR${48210000 + id}" },
            numGuards = q.guardCount.toIntOrNull(), durationType = q.durationType,
            durationValue = q.durationValue.toDoubleOrNull(), cameraRequired = q.cameraRequired,
            vehicleRequired = q.vehicleRequired, firstAid = q.firstAid, walkieTalkie = q.walkieTalkie,
            bulletProof = q.bulletProof, fireSafety = q.fireSafety, cost = q.cost, message = q.message,
        )
        val byId = queries.associateBy { it.id }
        invoices = mutableListOf(
            invoice(301, byId.getValue(201), "paid", 38, 30),
            invoice(302, byId.getValue(202), "pending", 5),
            invoice(303, byId.getValue(203), "paid", 22, 15),
            invoice(304, byId.getValue(204), "pending", 2),
            invoice(305, byId.getValue(207), "paid", 70, 64),
            invoice(306, byId.getValue(201).copy(serviceType = "Corporate Guards (Month 2)"), "pending", 8),
        )

        fun expense(id: Int, category: String, description: String, amount: Double, daysAgo: Long) = Expense(
            id = id, category = category, description = description, amount = amount,
            expenseDate = date(-daysAgo), addedBy = 9004, addedById = 9004, addedByName = "Neha Kapoor",
            addedByEmail = "neha.kapoor@garudkavach.in", createdAt = stamp(-daysAgo, 17),
        )
        expenses = mutableListOf(
            expense(401, "Uniforms", "Winter jackets and caps for 40 guards", 48500.0, 2),
            expense(402, "Equipment", "Walkie-talkie batteries and chargers", 12300.0, 4),
            expense(403, "Fuel & Transport", "Patrol vehicle fuel, first half of month", 22800.0, 6),
            expense(404, "Training", "Fire-safety certification batch", 35000.0, 9),
            expense(405, "Office & Admin", "Indiranagar HQ rent", 120000.0, 12),
            expense(406, "Equipment", "CCTV spare parts (2 DVRs, 6 cameras)", 18750.0, 15),
            expense(407, "Compliance", "Police verification for 6 new guards", 14000.0, 20),
            expense(408, "Medical", "First-aid kit refills", 9600.0, 26),
        )

        leaves = mutableListOf(
            LeaveRequest(501, 106, "Ravi Shankar", date(-2), date(5), "Family wedding in Mysuru", "approved", 9003, stamp(-6, 10)),
            LeaveRequest(502, 111, "Vikas Chauhan", date(1), date(3), "Medical appointment", "pending", null, stamp(-1, 18)),
            LeaveRequest(503, 104, "Mohit Sharma", date(9), date(11), "Personal work", "pending", null, stamp(0, 8, 40)),
            LeaveRequest(504, 103, "Amit Singh", date(-20), date(-18), "Festival travel", "approved", 9003, stamp(-25, 12)),
            LeaveRequest(505, 108, "Imran Khan", date(-8), date(-7), "Short notice, no cover available", "rejected", 9003, stamp(-10, 9)),
        )

        staff = mutableListOf(
            UserDto(9001, "Aarav Mehta", "aarav.mehta@garudkavach.in", Role.SUPERADMIN, stamp(-900, 10)),
            UserDto(9002, "Priya Nair", "priya.nair@garudkavach.in", Role.MANAGER, stamp(-610, 10)),
            UserDto(9007, "Karan Malhotra", "karan.malhotra@garudkavach.in", Role.MANAGER, stamp(-200, 10)),
            UserDto(9003, "Rohan Verma", "rohan.verma@garudkavach.in", Role.HR, stamp(-540, 10)),
            UserDto(9008, "Divya Menon", "divya.menon@garudkavach.in", Role.HR, stamp(-150, 10)),
            UserDto(9004, "Neha Kapoor", "neha.kapoor@garudkavach.in", Role.FINANCE, stamp(-480, 10)),
            UserDto(9009, "Sameer Joshi", "sameer.joshi@garudkavach.in", Role.FINANCE, stamp(-90, 10)),
        )

        incidents = mutableListOf(
            Incident(601, 107, "Arjun Reddy", "SOS: aggressive individual at loading bay",
                "Person attempted to stop the cargo vehicle. Backup requested.", null, IncidentSeverity.SOS,
                13.0040, 77.6010, stamp(0, OffsetDateTime.now(zone).hour.coerceAtLeast(1) - 1, 10)),
            Incident(602, 103, "Amit Singh", "Crowd surge near main stage",
                "Barricade at Gate 3 pushed back. Crowd redirected to Gate 4.", null, IncidentSeverity.HIGH,
                palace.lat, palace.lng, stamp(-1, 21, 35)),
            Incident(603, 101, "Rajesh Kumar", "Unauthorised vehicle at Gate 2",
                "White sedan parked in the fire lane, driver not responding.", null, IncidentSeverity.MEDIUM,
                orchid.lat, orchid.lng, stamp(-2, 14, 5)),
            Incident(604, 105, "Deepak Patil", "CCTV camera 7 offline",
                "Camera covering the west gate is not recording. Maintenance informed.", null, IncidentSeverity.LOW,
                lakeside.lat, lakeside.lng, stamp(-3, 9, 50)),
            Incident(605, 112, "Pooja Desai", "Fire alarm in Block B, false alarm",
                "Smoke detector triggered by cooking. Reset after inspection.", null, IncidentSeverity.LOW,
                lakeside.lat, lakeside.lng, stamp(-5, 19, 20)),
        )

        customerProfile = CustomerProfile(
            id = 9005, name = "Vikram Rao", email = CUSTOMER_EMAIL, phone = "+91 98860 20101",
            company = "Orchid Tech Park Pvt. Ltd.",
            address = "Orchid Tech Park, 80 Feet Road, Koramangala, Bengaluru 560034",
        )

        fun note(id: Int, message: String, type: NotificationType, read: Boolean, daysAgo: Long, hour: Int) =
            AppNotification(id, message, type, read, stamp(-daysAgo, hour))
        val opsNotes = listOf(
            note(701, "SOS raised by Arjun Reddy near Hebbal flyover", NotificationType.SOS, false, 0, 9),
            note(702, "New booking #206 from Lakeview Plaza (Corporate Guards)", NotificationType.INFO, false, 1, 16),
            note(703, "Amit Singh's security license expires in 18 days", NotificationType.WARNING, false, 1, 9),
            note(704, "Guards auto-assigned to booking #204", NotificationType.SUCCESS, true, 3, 11),
            note(705, "Kiran Gowda's license has expired", NotificationType.ERROR, true, 4, 8),
        )
        notifications = mutableMapOf(
            Role.SUPERADMIN to opsNotes.toMutableList(),
            Role.MANAGER to opsNotes.toMutableList(),
            Role.HR to mutableListOf(
                note(711, "Leave request from Vikas Chauhan awaiting approval", NotificationType.INFO, false, 0, 8),
                note(712, "Leave request from Mohit Sharma awaiting approval", NotificationType.INFO, false, 0, 9),
                note(713, "2 guard licenses expire within 30 days", NotificationType.WARNING, false, 1, 9),
                note(714, "Last month's payroll finalized", NotificationType.SUCCESS, true, 6, 18),
            ),
            Role.FINANCE to mutableListOf(
                note(721, "Invoice #304 issued to Swift Logistics", NotificationType.INFO, false, 2, 10),
                note(722, "Payment received for invoice #303 (₹4,32,000)", NotificationType.SUCCESS, false, 15, 15),
                note(723, "3 invoices pending collection", NotificationType.WARNING, true, 3, 9),
            ),
            Role.CUSTOMER to mutableListOf(
                note(731, "Booking #205 received. Our team will contact you shortly.", NotificationType.INFO, false, 2, 11),
                note(732, "2 guards assigned to booking #201", NotificationType.SUCCESS, true, 38, 10),
                note(733, "Payment for invoice #301 confirmed", NotificationType.SUCCESS, true, 30, 15),
            ),
        )

        fun log(id: Int, user: UserDto, action: String, target: String, daysAgo: Long, hour: Int, vararg details: Pair<String, String>) =
            AuditLogEntry(
                id = id, userId = user.id, action = action, target = target,
                details = buildJsonObject { details.forEach { (k, v) -> put(k, JsonPrimitive(v)) } },
                createdAt = stamp(-daysAgo, hour, (id * 7) % 60), userName = user.name, userEmail = user.email,
            )
        // Kotlin lists only destructure up to five components, so index explicitly.
        val admin = staff[0]
        val manager = staff[1]
        val hr = staff[3]
        val finance = staff[5]
        auditLogs = mutableListOf(
            log(820, manager, "update_query_status", "query #204", 3, 11, "from" to "Pending", "to" to "In Progress"),
            log(819, manager, "assign_guard", "guard #107", 3, 11, "guard" to "Arjun Reddy", "query" to "#204"),
            log(818, manager, "assign_guard", "guard #108", 3, 11, "guard" to "Imran Khan", "query" to "#204"),
            log(817, hr, "update_leave", "leave #505", 10, 9, "status" to "rejected", "guard" to "Imran Khan"),
            log(816, finance, "update_invoice", "invoice #303", 15, 15, "status" to "paid"),
            log(815, hr, "create_shift", "shift for Pooja Desai", 16, 12, "site" to "Prestige Lakeside"),
            log(814, admin, "create_staff", "user #9009", 90, 10, "name" to "Sameer Joshi", "role" to "finance"),
            log(813, hr, "update_guard", "guard #109", 21, 10, "status" to "inactive", "reason" to "License expired"),
            log(812, manager, "update_query_status", "query #208", 12, 15, "from" to "Pending", "to" to "Rejected"),
            log(811, admin, "delete_staff", "user #9010", 45, 17, "name" to "Former HR executive"),
            log(810, hr, "create_guard", "guard #112", 450, 12, "name" to "Pooja Desai"),
        )
    }

    /** Keeps every query's `assignedGuards` consistent with the guards' `assignedQueryId`. */
    private fun syncAssignments() {
        queries = queries.map { q ->
            q.copy(assignedGuards = guards.filter { it.assignedQueryId == q.id }
                .map { AssignedGuard(guardId = it.id, guardName = it.name) })
        }.toMutableList()
    }

    // ── Users / profile ─────────────────────────────────────────────────────────────────────

    @Synchronized
    fun currentUser(role: Role): UserDto =
        if (role == Role.CUSTOMER) UserDto(9005, customerProfile.name, CUSTOMER_EMAIL, Role.CUSTOMER)
        else staff.firstOrNull { it.role == role && it.id.toString() == userIdFor(role) }
            ?: UserDto(userIdFor(role).toInt(), DemoMode.displayName(role), "demo@garudkavach.in", role)

    @Synchronized fun customerProfile() = customerProfile
    @Synchronized fun updateCustomerProfile(name: String?, phone: String?, company: String?, address: String?) {
        customerProfile = customerProfile.copy(
            name = name ?: customerProfile.name, phone = phone ?: customerProfile.phone,
            company = company ?: customerProfile.company, address = address ?: customerProfile.address,
        )
    }

    @Synchronized fun staff(): List<UserDto> = staff.toList()
    @Synchronized fun createStaff(name: String, email: String, role: String): Int {
        val id = newId()
        staff += UserDto(id, name, email, Role.fromWire(role) ?: Role.MANAGER, nowStamp())
        return id
    }
    @Synchronized fun updateStaff(id: Int, name: String, email: String, role: String) {
        staff.replaceAll { if (it.id == id) it.copy(name = name, email = email, role = Role.fromWire(role) ?: it.role) else it }
    }
    @Synchronized fun deleteStaff(id: Int) { staff.removeAll { it.id == id } }

    @Synchronized fun notifications(role: Role): List<AppNotification> = notifications[role].orEmpty().toList()
    @Synchronized fun markRead(role: Role, ids: List<Int>) {
        notifications[role]?.replaceAll { if (it.id in ids || ids.isEmpty()) it.copy(read = true) else it }
    }

    @Synchronized fun auditLogs(): List<AuditLogEntry> = auditLogs.toList()

    // ── Guards ──────────────────────────────────────────────────────────────────────────────

    @Synchronized fun guards(): List<Guard> = guards.toList()
    @Synchronized fun guard(id: Int): Guard? = guards.firstOrNull { it.id == id }
    @Synchronized fun expiringGuards(): List<Guard> {
        val limit = today().plusDays(30)
        return guards.filter { g -> g.licenseExpiry?.let { LocalDate.parse(it.take(10)) }?.isBefore(limit) == true }
    }

    @Synchronized
    fun upsertGuard(id: Int?, fields: Map<String, String>): Guard {
        val existing = id?.let { guard(it) }
        val status = GuardStatus.entries.firstOrNull { it.apiValue == fields["status"] } ?: existing?.status ?: GuardStatus.ACTIVE
        val updated = Guard(
            id = existing?.id ?: newId(),
            name = fields["name"]?.takeIf { it.isNotBlank() } ?: existing?.name ?: "New Guard",
            phone = fields["phone"] ?: existing?.phone,
            email = fields["email"] ?: existing?.email,
            address = fields["address"] ?: existing?.address,
            licenseNo = fields["license_no"] ?: existing?.licenseNo,
            licenseExpiry = fields["license_expiry"]?.takeIf { it.isNotBlank() } ?: existing?.licenseExpiry,
            status = status,
            hourlyRate = fields["hourly_rate"]?.toDoubleOrNull() ?: existing?.hourlyRate ?: 0.0,
            photoUrl = existing?.photoUrl,
            assignedQueryId = existing?.assignedQueryId,
            assignedAt = existing?.assignedAt,
            createdAt = existing?.createdAt ?: nowStamp(),
        )
        if (existing == null) guards += updated else guards.replaceAll { if (it.id == updated.id) updated else it }
        return updated
    }

    @Synchronized fun deleteGuard(id: Int) { guards.removeAll { it.id == id }; syncAssignments() }

    @Synchronized fun assignGuard(guardId: Int, queryId: Int) {
        guards.replaceAll { if (it.id == guardId) it.copy(assignedQueryId = queryId, assignedAt = nowStamp()) else it }
        syncAssignments()
    }

    // ── Live tracking (REST snapshot + simulated WebSocket pushes) ──────────────────────────

    @Synchronized
    fun liveGuards(): List<GuardLocation> {
        val t = tickCount
        fun near(site: Site, seed: Int): Pair<Double, Double> {
            val angle = (t * 0.35) + seed
            return (site.lat + 0.0007 * sin(angle)) to (site.lng + 0.0007 * cos(angle))
        }
        // Escort vehicle moves along MG Road → Hebbal and back, one leg every ~40 updates.
        val leg = (t % 80) / 40.0
        val progress = if (leg < 1) leg else 2 - leg
        val convoyLat = routeStart.lat + (routeEnd.lat - routeStart.lat) * progress
        val convoyLng = routeStart.lng + (routeEnd.lng - routeStart.lng) * progress

        val now = nowStamp()
        fun loc(id: Int, position: Pair<Double, Double>, inGeofence: Boolean?, sos: Boolean = false) = GuardLocation(
            guardId = id, guardName = guard(id)?.name.orEmpty(), lat = position.first, lng = position.second,
            clockedIn = true, severity = if (sos && id !in clearedSos) "sos" else null, timestamp = now,
            inGeofence = inGeofence,
        )
        return listOf(
            loc(101, near(orchid, 1), true),
            loc(102, near(orchid, 4), true),
            loc(103, near(palace, 2), true),
            loc(104, near(palace, 5), true),
            loc(105, near(lakeside, 3), true),
            loc(112, near(lakeside, 6), true),
            loc(107, convoyLat to convoyLng, null, sos = true),
            loc(108, (convoyLat + 0.0003) to (convoyLng + 0.0002), null),
            loc(110, near(hq, 0), true),
        ).filter { guard(it.guardId) != null }
    }

    @Synchronized fun tick() { tickCount++ }
    @Synchronized fun clearSos(guardId: Int) { clearedSos += guardId }

    @Synchronized fun incidents(guardId: Int?): List<Incident> =
        incidents.filter { guardId == null || it.guardId == guardId }.sortedByDescending { it.createdAt }

    @Synchronized fun addIncident(title: String, severity: IncidentSeverity, description: String?): Int {
        val id = newId()
        incidents.add(0, Incident(id, 101, "Rajesh Kumar", title, description, null, severity, orchid.lat, orchid.lng, nowStamp()))
        return id
    }

    // ── Bookings / queries ──────────────────────────────────────────────────────────────────

    @Synchronized fun allQueries(): List<BookingQuery> = queries.sortedByDescending { it.submittedAt }
    @Synchronized fun customerQueries(): List<BookingQuery> = allQueries().filter { it.email == CUSTOMER_EMAIL }

    @Synchronized
    fun addBooking(service: String, guardsNeeded: String, durationType: String, durationValue: String, message: String, cost: Double, addons: Map<String, Boolean>): Int {
        val id = (queries.maxOfOrNull { it.id } ?: 200) + 1
        queries += BookingQuery(
            id = id, name = customerProfile.name ?: "Vikram Rao", email = CUSTOMER_EMAIL,
            phone = customerProfile.phone.orEmpty(), serviceType = service, message = message,
            submittedAt = nowStamp(), guardCount = guardsNeeded, durationType = durationType,
            durationValue = durationValue, cameraRequired = addons["cameraRequired"] == true,
            vehicleRequired = addons["vehicleRequired"] == true, firstAid = addons["firstAid"] == true,
            walkieTalkie = addons["walkieTalkie"] == true, bulletProof = addons["bulletProof"] == true,
            fireSafety = addons["fireSafety"] == true, status = QueryStatus.PENDING, cost = cost,
        )
        notifications[Role.CUSTOMER]?.add(0, AppNotification(newId(), "Booking #$id received. Our team will contact you shortly.", NotificationType.INFO, false, nowStamp()))
        return id
    }

    /** Returns the guards newly assigned (for In Progress) and whether guards were released. */
    @Synchronized
    fun updateQueryStatus(queryId: Int, status: QueryStatus): Pair<List<AssignedGuard>, Boolean> {
        queries.replaceAll { if (it.id == queryId) it.copy(status = status) else it }
        return when (status) {
            QueryStatus.IN_PROGRESS -> autoAssign(queryId) to false
            QueryStatus.RESOLVED, QueryStatus.REJECTED -> {
                val had = guards.any { it.assignedQueryId == queryId }
                guards.replaceAll { if (it.assignedQueryId == queryId) it.copy(assignedQueryId = null, assignedAt = null) else it }
                syncAssignments()
                emptyList<AssignedGuard>() to had
            }
            QueryStatus.PENDING -> emptyList<AssignedGuard>() to false
        }
    }

    @Synchronized
    fun autoAssign(queryId: Int): List<AssignedGuard> {
        val q = queries.firstOrNull { it.id == queryId } ?: return emptyList()
        val needed = (q.guardCount.toIntOrNull() ?: 1) - guards.count { it.assignedQueryId == queryId }
        val free = guards.filter { it.status == GuardStatus.ACTIVE && it.assignedQueryId == null }.take(needed.coerceAtLeast(0))
        free.forEach { g -> guards.replaceAll { if (it.id == g.id) it.copy(assignedQueryId = queryId, assignedAt = nowStamp()) else it } }
        syncAssignments()
        return queries.first { it.id == queryId }.assignedGuards
    }

    // ── Shifts ──────────────────────────────────────────────────────────────────────────────

    private val siteForQuery = mapOf(201 to "Orchid Tech Park", 202 to "Bright Events, Palace Grounds",
        203 to "Prestige Lakeside", 204 to "Swift Logistics escort")

    @Synchronized
    fun shifts(month: String): List<Shift> {
        val ym = runCatching { YearMonth.parse(month) }.getOrDefault(YearMonth.now(zone))
        val today = today()
        val days = if (ym == YearMonth.from(today)) {
            (-6L..6L).map { today.plusDays(it) }.filter { YearMonth.from(it) == ym }
        } else {
            (1..minOf(7, ym.lengthOfMonth())).map { ym.atDay(it) }
        }
        val now = OffsetDateTime.now(zone)
        val generated = days.flatMap { day ->
            guards.filter { it.assignedQueryId != null }.mapIndexed { index, g ->
                val night = index % 2 == 1
                val start = day.atTime(if (night) 20 else 8, 0).atZone(zone).toOffsetDateTime()
                val end = start.plusHours(8)
                val status = when {
                    end.isBefore(now) -> ShiftStatus.COMPLETED
                    start.isBefore(now) -> ShiftStatus.IN_PROGRESS
                    else -> ShiftStatus.SCHEDULED
                }
                val worked = if (status == ShiftStatus.COMPLETED) (if ((day.dayOfMonth + index) % 4 == 0) 9.0 else 8.0) else 0.0
                val id = (ym.year * 12 + ym.monthValue) * 10000 + day.dayOfMonth * 100 + index
                Shift(
                    id = id, guardId = g.id, guardName = g.name, queryId = g.assignedQueryId,
                    clientName = siteForQuery[g.assignedQueryId] ?: "Client site",
                    startTime = start.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    endTime = end.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                    actualHours = worked, overtimeHours = (worked - 8).coerceAtLeast(0.0), paidHours = worked,
                    status = status,
                )
            }
        }
        val inMonth = extraShifts.filter { s -> s.startTime?.let { YearMonth.from(OffsetDateTime.parse(it)) } == ym }
        return (generated + inMonth).map { shiftOverrides[it.id] ?: it }.sortedBy { it.startTime }
    }

    @Synchronized
    fun createShift(guardId: Int, queryId: Int, startTime: String, endTime: String): Shift {
        val g = guard(guardId)
        val shift = Shift(newId(), guardId, g?.name, queryId, siteForQuery[queryId] ?: queries.firstOrNull { it.id == queryId }?.name,
            startTime, endTime, status = ShiftStatus.SCHEDULED)
        extraShifts += shift
        return shift
    }

    @Synchronized
    fun updateShift(id: Int, month: String?, startTime: String, endTime: String, actualHours: Double, status: ShiftStatus) {
        val base = extraShifts.firstOrNull { it.id == id }
            ?: shifts(month ?: YearMonth.now(zone).toString()).firstOrNull { it.id == id }
            ?: return
        val updated = base.copy(startTime = startTime, endTime = endTime, actualHours = actualHours,
            overtimeHours = (actualHours - 8).coerceAtLeast(0.0), paidHours = actualHours, status = status)
        if (extraShifts.any { it.id == id }) extraShifts.replaceAll { if (it.id == id) updated else it } else shiftOverrides[id] = updated
    }

    // ── Payroll ─────────────────────────────────────────────────────────────────────────────

    private fun payrollId(ym: YearMonth, guardId: Int) = (ym.year * 12 + ym.monthValue) * 1000 + guardId % 1000

    @Synchronized
    fun payroll(month: String?): List<Payroll> {
        val ym = month?.let { runCatching { YearMonth.parse(it) }.getOrNull() } ?: YearMonth.now(zone)
        val monthsAgo = ChronoUnit.MONTHS.between(ym, YearMonth.now(zone))
        if (monthsAgo < 0) return emptyList()
        return guards.filter { it.status != GuardStatus.INACTIVE }.map { g ->
            val id = payrollId(ym, g.id)
            val base = if (monthsAgo == 0L) today().dayOfMonth * 7.6 else 198.0
            val hours = (base + (g.id % 5) * 3.5 - if (g.status == GuardStatus.ON_LEAVE) 40 else 0).coerceAtLeast(16.0)
            val overtime = ((g.id % 3) * 4.0).coerceAtMost(hours / 10)
            val paid = (hours + overtime * 0.5)
            val defaultStatus = when {
                monthsAgo == 0L -> "pending"
                monthsAgo == 1L && g.id % 3 == 0 -> "finalized"
                else -> "paid"
            }
            Payroll(
                id = id, guardId = g.id, guardName = g.name, guardPhone = g.phone, guardEmail = g.email,
                month = ym.toString(), totalHours = round1(hours), overtimeHours = round1(overtime),
                paidHours = round1(paid), ratePerHour = g.hourlyRate, totalPay = round1(paid * g.hourlyRate),
                status = payrollStatus[id] ?: defaultStatus,
                shifts = (1..4).map { d ->
                    PayrollShiftSummary(
                        id = id * 10 + d, date = ym.atDay(d).toString(),
                        startTime = ym.atDay(d).atTime(8, 0).atZone(zone).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        endTime = ym.atDay(d).atTime(16, 0).atZone(zone).toOffsetDateTime().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                        actualHours = 8.0, paidHours = 8.0, status = "completed",
                        clientName = siteForQuery[g.assignedQueryId] ?: "Garud Kavach HQ",
                    )
                },
            )
        }
    }

    @Synchronized fun payrollDetail(id: Int): Payroll? {
        val key = id / 1000
        val ym = YearMonth.of((key - 1) / 12, (key - 1) % 12 + 1)
        return payroll(ym.toString()).firstOrNull { it.id == id }
    }
    @Synchronized fun setPayrollStatus(id: Int, status: String) { payrollStatus[id] = status }
    @Synchronized fun finalizePayroll(month: String) {
        payroll(month).filter { it.status == "pending" }.forEach { p -> p.id?.let { payrollStatus[it] = "finalized" } }
    }

    // ── Leaves ──────────────────────────────────────────────────────────────────────────────

    @Synchronized fun leaves(): List<LeaveRequest> = leaves.sortedByDescending { it.createdAt }
    @Synchronized fun updateLeave(id: Int, status: String) {
        leaves.replaceAll { if (it.id == id) it.copy(status = status, reviewedBy = 9003) else it }
    }

    // ── Finance ─────────────────────────────────────────────────────────────────────────────

    @Synchronized fun invoices(status: String?): List<Invoice> =
        invoices.filter { status.isNullOrBlank() || status == "all" || it.status == status }.sortedByDescending { it.issuedAt }
    @Synchronized fun invoice(id: Int): Invoice? = invoices.firstOrNull { it.id == id }
    @Synchronized fun setInvoiceStatus(id: Int, status: String) {
        invoices.replaceAll {
            if (it.id != id) it
            else it.copy(status = status, paidAt = if (status == "paid") nowStamp() else it.paidAt,
                paymentRef = if (status == "paid") it.paymentRef ?: "UTR${48210000 + id}" else it.paymentRef)
        }
    }

    @Synchronized fun expenses(): List<Expense> = expenses.sortedByDescending { it.expenseDate }
    @Synchronized fun expense(id: Int): Expense? = expenses.firstOrNull { it.id == id }
    @Synchronized fun addExpense(category: String?, description: String?, amount: Double, expenseDate: String): Expense {
        val e = Expense(newId(), category, description, amount, expenseDate, 9004, 9004, "Neha Kapoor",
            "neha.kapoor@garudkavach.in", nowStamp())
        expenses += e
        return e
    }

    private fun round1(v: Double) = (v * 10).roundToInt() / 10.0

    /** Deterministic monthly figures: steady growth with a little month-to-month variation. */
    private fun figures(ym: YearMonth): Triple<Double, Double, Double> {
        val monthsAgo = ChronoUnit.MONTHS.between(ym, YearMonth.now(zone)).toInt()
        if (monthsAgo < 0) return Triple(0.0, 0.0, 0.0)
        val wiggle = listOf(0, 42_000, -18_000, 27_500, -9_800, 15_300)[monthsAgo % 6]
        val revenue = (2_292_614.0 - 96_500.0 * monthsAgo + wiggle).coerceAtLeast(600_000.0)
        val expensesTotal = (857_963.0 - 31_200.0 * monthsAgo + wiggle * 0.3).coerceAtLeast(250_000.0)
        return Triple(revenue, expensesTotal, revenue - expensesTotal)
    }

    @Synchronized
    fun financeOverview(month: String): FinanceOverview {
        val ym = runCatching { YearMonth.parse(month) }.getOrDefault(YearMonth.now(zone))
        val (revenue, expensesTotal, profit) = figures(ym)
        val trends = (5 downTo 0).map { ym.minusMonths(it.toLong()) }.map { m ->
            val (r, e, p) = figures(m)
            FinanceTrend(m.toString(), r, e, p)
        }
        val pending = invoices.filter { it.status == "pending" }
        val transactions = invoices.filter { it.status == "paid" }.map {
            FinanceTransaction(it.id, "income", "${it.clientName} · ${it.service}", it.amount, it.status, it.paidAt ?: it.issuedAt, "Invoice")
        } + expenses.map {
            FinanceTransaction(it.id, "expense", it.description.orEmpty(), it.amount, "paid", it.expenseDate, it.category ?: "Other")
        }
        return FinanceOverview(
            currentMonth = ym.toString(), revenue = revenue, expenses = expensesTotal, profit = profit,
            trends = trends, trendMonths = trends.size,
            recentTransactions = transactions.sortedByDescending { it.date }.take(8),
            categoryBreakdown = listOf(
                CategoryBreakdown("Guard Salaries", expensesTotal * 0.62),
                CategoryBreakdown("Office & Admin", expensesTotal * 0.14),
                CategoryBreakdown("Equipment", expensesTotal * 0.09),
                CategoryBreakdown("Uniforms", expensesTotal * 0.06),
                CategoryBreakdown("Fuel & Transport", expensesTotal * 0.05),
                CategoryBreakdown("Training", expensesTotal * 0.04),
            ).map { it.copy(amount = round1(it.amount)) },
            catScope = "month",
            outstandingAmount = pending.sumOf { it.amount }, outstandingCount = pending.size,
            totalCollected = 9_209_937.0 + invoices.filter { it.status == "paid" }.sumOf { it.amount },
        )
    }

    @Synchronized fun financeReport(month: String): FinanceReport {
        val ym = runCatching { YearMonth.parse(month) }.getOrDefault(YearMonth.now(zone))
        val (r, e, p) = figures(ym)
        return FinanceReport(ym.toString(), r, e, p)
    }

    @Synchronized
    fun analytics(): AnalyticsResponse {
        val services = listOf(
            "Corporate Guards" to 972_000.0, "Society Guards" to 432_000.0, "Transport Security" to 186_000.0,
            "Event Security" to 148_000.0, "CCTV Surveillance" to 65_000.0,
        )
        val now = YearMonth.now(zone)
        val monthly = (5 downTo 0).map { now.minusMonths(it.toLong()) }.map { m ->
            val (r, _, _) = figures(m)
            val (prev, _, _) = figures(m.minusMonths(1))
            MonthlyRevenue(m.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }, r, round1((r - prev) / prev * 100))
        }
        return AnalyticsResponse(
            topServices = services.map { TopService(it.first, it.second) },
            pieChartData = services.map { ServiceRevenue(it.first, it.second) },
            monthlyRevenue = monthly,
        )
    }

    fun chatReply(message: String): String {
        val m = message.lowercase()
        return when {
            listOf("price", "cost", "rate", "charge").any { it in m } ->
                "Here are our typical rates:\n\n" +
                    "- **Corporate / Society Guards:** ₹18,000 per guard per month\n" +
                    "- **Event Security:** ₹750 per guard per hour\n" +
                    "- **Transport Security:** ₹9,000 per guard per day\n" +
                    "- **CCTV Surveillance:** from ₹65,000 per month\n\n" +
                    "Add-ons like walkie-talkies, first aid and fire safety are charged extra. " +
                    "Open **New Booking** to get an instant estimate."
            listOf("book", "hire", "need", "guard").any { it in m } ->
                "I can help with that! Tell me the **service type**, **number of guards**, and **duration**, " +
                    "or open the **New Booking** tab to choose them step by step with a live cost estimate."
            listOf("service", "offer", "provide").any { it in m } ->
                "Garud Kavach offers **Corporate Guards**, **Society Guards**, **Event Security**, " +
                    "**Transport Security** and **CCTV Surveillance**, all with live guard tracking and SOS response."
            else ->
                "Hi! I'm the Garud Kavach assistant. *(Demo mode: replies are pre-written. The live app uses an AI model.)*\n\n" +
                    "Try asking about **pricing**, **our services**, or **booking guards**."
        }
    }
}
