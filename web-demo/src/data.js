// Web port of the Android app's DemoStore (core/network/.../demo/DemoStore.kt).
// Same people, bookings, money and sites, with dates relative to "now" so it never looks stale.

const DAY = 86_400_000
const at = (daysFromToday, hour = 10, minute = 0) => {
  const d = new Date()
  d.setDate(d.getDate() + daysFromToday)
  d.setHours(hour, minute, 0, 0)
  return d.toISOString()
}
const dateOnly = (daysFromToday) => at(daysFromToday, 0).slice(0, 10)

export const ROLES = {
  superadmin: { label: 'Super Admin', title: 'SuperAdmin', blurb: 'Full oversight: live map, staff, finance, audit logs', userId: 9001 },
  manager: { label: 'Manager', title: 'Manager', blurb: 'Client queries, guard assignment, live tracking', userId: 9002 },
  hr: { label: 'HR', title: 'HR', blurb: 'Guard directory, shifts, payroll, leave approvals', userId: 9003 },
  finance: { label: 'Finance', title: 'Finance', blurb: 'Revenue & P&L, invoices, expenses, payroll', userId: 9004 },
  customer: { label: 'Customer', title: 'Garud Kavach', blurb: 'Book security services and track bookings', userId: 9005 },
}

export const SITES = {
  orchid: { name: 'Orchid Tech Park', lat: 12.9352, lng: 77.6245 },
  palace: { name: 'Bright Events, Palace Grounds', lat: 12.998, lng: 77.592 },
  lakeside: { name: 'Prestige Lakeside', lat: 12.9698, lng: 77.75 },
  hq: { name: 'HQ Indiranagar', lat: 12.9784, lng: 77.6408 },
}
const ESCORT = { from: { lat: 12.9756, lng: 77.6066 }, to: { lat: 13.0358, lng: 77.597 } }
export const SITE_FOR_QUERY = { 201: 'Orchid Tech Park', 202: 'Bright Events, Palace Grounds', 203: 'Prestige Lakeside', 204: 'Swift Logistics escort' }

// Per-guard rates by duration unit, used for the booking estimate.
export const SERVICES = [
  { name: 'Corporate Guards', blurb: 'Offices, tech parks, lobbies', rates: { hours: 180, days: 1400, months: 27000 } },
  { name: 'Society Guards', blurb: 'Gated communities and apartments', rates: { hours: 150, days: 1200, months: 24000 } },
  { name: 'Event Security', blurb: 'Concerts, weddings, corporate events', rates: { hours: 300, days: 6000, months: 120000 } },
  { name: 'Transport Security', blurb: 'Cash and cargo escorts', rates: { hours: 1200, days: 9000, months: 180000 } },
  { name: 'CCTV Surveillance', blurb: 'Install and monitor cameras', rates: { hours: 400, days: 2500, months: 65000 } },
]
export const ADDONS = [
  { key: 'camera', label: 'Body camera', price: 2500 },
  { key: 'vehicle', label: 'Patrol vehicle', price: 8000 },
  { key: 'firstAid', label: 'First-aid kit', price: 800 },
  { key: 'walkie', label: 'Walkie-talkie', price: 1200 },
  { key: 'bulletProof', label: 'Bullet-proof vest', price: 5000 },
  { key: 'fire', label: 'Fire safety', price: 1500 },
]

function guard(id, name, phone, expiryDays, rate, { status = 'ACTIVE', query = null, joined = 400 } = {}) {
  return {
    id, name, phone, status, rate, assignedQueryId: query,
    email: `${name.toLowerCase().replace(' ', '.')}@garudkavach.in`,
    address: 'Bengaluru, Karnataka',
    licenseNo: `KA-PSARA-${2400 + id}`,
    licenseExpiry: dateOnly(expiryDays),
    joinedAt: at(-joined),
  }
}

function query(id, name, email, phone, service, message, daysAgo, guards, durationType, durationValue, status, cost, addons = []) {
  return {
    id, name, email, phone, service, message, submittedAt: at(-daysAgo, 11, 15),
    guards: Number(guards), durationType, durationValue: Number(durationValue), status, cost,
    addons: Object.fromEntries(ADDONS.map((a) => [a.key, addons.includes(a.key)])),
    assigned: [],
  }
}

export const CUSTOMER_EMAIL = 'vikram.rao@orchidtech.in'

export function seed() {
  const guards = [
    guard(101, 'Rajesh Kumar', '+91 98450 10101', 410, 180, { query: 201, joined: 900 }),
    guard(102, 'Suresh Yadav', '+91 98450 10102', 260, 170, { query: 201, joined: 720 }),
    guard(103, 'Amit Singh', '+91 98450 10103', 18, 175, { query: 202, joined: 510 }),
    guard(104, 'Mohit Sharma', '+91 98450 10104', 610, 190, { query: 202, joined: 340 }),
    guard(105, 'Deepak Patil', '+91 98450 10105', 95, 165, { query: 203, joined: 610 }),
    guard(106, 'Ravi Shankar', '+91 98450 10106', 300, 160, { status: 'ON_LEAVE' }),
    guard(107, 'Arjun Reddy', '+91 98450 10107', 12, 200, { query: 204, joined: 820 }),
    guard(108, 'Imran Khan', '+91 98450 10108', 520, 185, { query: 204, joined: 280 }),
    guard(109, 'Kiran Gowda', '+91 98450 10109', -20, 150, { status: 'INACTIVE' }),
    guard(110, 'Sanjay Mishra', '+91 98450 10110', 700, 210, { joined: 1100 }),
    guard(111, 'Vikas Chauhan', '+91 98450 10111', 140, 170, { status: 'ON_LEAVE' }),
    guard(112, 'Pooja Desai', '+91 98450 10112', 365, 195, { query: 203, joined: 450 }),
  ]
  const queries = [
    query(201, 'Vikram Rao', CUSTOMER_EMAIL, '+91 98860 20101', 'Corporate Guards', '24x7 guarding for Orchid Tech Park, Koramangala: main gate and basement parking.', 40, 2, 'months', 3, 'IN_PROGRESS', 324000, ['camera', 'firstAid', 'walkie']),
    query(202, 'Meera Pillai', 'meera@brightevents.in', '+91 99001 20202', 'Event Security', 'Two-day music festival at Palace Grounds. Need crowd control at gates.', 6, 4, 'days', 2, 'IN_PROGRESS', 48000, ['firstAid', 'walkie', 'fire']),
    query(203, 'Anil Hegde', 'secretary@prestigelakeside.in', '+91 98455 20303', 'Society Guards', 'Gate security and visitor logging for Prestige Lakeside, Whitefield.', 25, 2, 'months', 6, 'IN_PROGRESS', 432000, ['camera']),
    query(204, 'Farhan Ali', 'ops@swiftlogistics.in', '+91 97400 20404', 'Transport Security', 'Armed escort for high-value cargo from MG Road warehouse to Hebbal.', 3, 2, 'days', 5, 'IN_PROGRESS', 90000, ['vehicle', 'walkie', 'bulletProof']),
    query(205, 'Vikram Rao', CUSTOMER_EMAIL, '+91 98860 20101', 'CCTV Surveillance', 'Install and monitor 16 cameras at Orchid Tech Park Block B.', 2, 1, 'months', 1, 'PENDING', 65000, ['camera']),
    query(206, 'Sneha Kulkarni', 'admin@lakeviewplaza.in', '+91 99860 20606', 'Corporate Guards', 'Lobby and reception security for Lakeview Plaza, Hebbal.', 1, 3, 'months', 12, 'PENDING', 972000, ['walkie']),
    query(207, 'Vikram Rao', CUSTOMER_EMAIL, '+91 98860 20101', 'Event Security', 'Annual day at the Orchid Tech Park auditorium, 600 guests.', 75, 6, 'hours', 10, 'RESOLVED', 18000, ['firstAid']),
    query(208, 'Rahul Jain', 'rahul.jain@example.com', '+91 90080 20808', 'Society Guards', 'Night guard for a 12-flat building in Jayanagar.', 12, 1, 'months', 1, 'REJECTED', 36000),
  ]
  const byId = Object.fromEntries(queries.map((q) => [q.id, q]))
  const invoice = (id, q, status, issuedDaysAgo, paidDaysAgo = null, service = q.service) => ({
    id, queryId: q.id, clientName: q.name, clientEmail: q.email, service, amount: q.cost, status,
    issuedAt: at(-issuedDaysAgo, 10), paidAt: paidDaysAgo == null ? null : at(-paidDaysAgo, 15),
    paymentRef: paidDaysAgo == null ? null : `UTR${48210000 + id}`, guards: q.guards,
    duration: `${q.durationValue} ${q.durationType}`,
  })
  const expense = (id, category, description, amount, daysAgo) => ({ id, category, description, amount, date: dateOnly(-daysAgo), addedBy: 'Neha Kapoor' })
  const note = (id, message, type, read, daysAgo, hour) => ({ id, message, type, read, createdAt: at(-daysAgo, hour) })
  const ops = () => [
    note(701, 'SOS raised by Arjun Reddy near Hebbal flyover', 'SOS', false, 0, 9),
    note(702, 'New booking #206 from Lakeview Plaza (Corporate Guards)', 'INFO', false, 1, 16),
    note(703, "Amit Singh's security license expires in 18 days", 'WARNING', false, 1, 9),
    note(704, 'Guards auto-assigned to booking #204', 'SUCCESS', true, 3, 11),
    note(705, "Kiran Gowda's license has expired", 'ERROR', true, 4, 8),
  ]
  const staff = [
    { id: 9001, name: 'Aarav Mehta', email: 'aarav.mehta@garudkavach.in', role: 'superadmin', createdAt: at(-900) },
    { id: 9002, name: 'Priya Nair', email: 'priya.nair@garudkavach.in', role: 'manager', createdAt: at(-610) },
    { id: 9007, name: 'Karan Malhotra', email: 'karan.malhotra@garudkavach.in', role: 'manager', createdAt: at(-200) },
    { id: 9003, name: 'Rohan Verma', email: 'rohan.verma@garudkavach.in', role: 'hr', createdAt: at(-540) },
    { id: 9008, name: 'Divya Menon', email: 'divya.menon@garudkavach.in', role: 'hr', createdAt: at(-150) },
    { id: 9004, name: 'Neha Kapoor', email: 'neha.kapoor@garudkavach.in', role: 'finance', createdAt: at(-480) },
    { id: 9009, name: 'Sameer Joshi', email: 'sameer.joshi@garudkavach.in', role: 'finance', createdAt: at(-90) },
  ]
  const [admin, manager, , hr, , finance] = staff
  const log = (id, user, action, target, daysAgo, hour, details) => ({
    id, userName: user.name, userEmail: user.email, action, target, details, createdAt: at(-daysAgo, hour, (id * 7) % 60),
  })
  const nowHour = Math.max(new Date().getHours() - 1, 0)

  const state = {
    guards,
    queries,
    invoices: [
      invoice(301, byId[201], 'paid', 38, 30),
      invoice(302, byId[202], 'pending', 5),
      invoice(303, byId[203], 'paid', 22, 15),
      invoice(304, byId[204], 'pending', 2),
      invoice(305, byId[207], 'paid', 70, 64),
      invoice(306, byId[201], 'pending', 8, null, 'Corporate Guards (Month 2)'),
    ],
    expenses: [
      expense(401, 'Uniforms', 'Winter jackets and caps for 40 guards', 48500, 2),
      expense(402, 'Equipment', 'Walkie-talkie batteries and chargers', 12300, 4),
      expense(403, 'Fuel & Transport', 'Patrol vehicle fuel, first half of month', 22800, 6),
      expense(404, 'Training', 'Fire-safety certification batch', 35000, 9),
      expense(405, 'Office & Admin', 'Indiranagar HQ rent', 120000, 12),
      expense(406, 'Equipment', 'CCTV spare parts (2 DVRs, 6 cameras)', 18750, 15),
      expense(407, 'Compliance', 'Police verification for 6 new guards', 14000, 20),
      expense(408, 'Medical', 'First-aid kit refills', 9600, 26),
    ],
    leaves: [
      { id: 501, guardId: 106, guardName: 'Ravi Shankar', from: dateOnly(-2), to: dateOnly(5), reason: 'Family wedding in Mysuru', status: 'approved', requestedAt: at(-6, 10) },
      { id: 502, guardId: 111, guardName: 'Vikas Chauhan', from: dateOnly(1), to: dateOnly(3), reason: 'Medical appointment', status: 'pending', requestedAt: at(-1, 18) },
      { id: 503, guardId: 104, guardName: 'Mohit Sharma', from: dateOnly(9), to: dateOnly(11), reason: 'Personal work', status: 'pending', requestedAt: at(0, 8, 40) },
      { id: 504, guardId: 103, guardName: 'Amit Singh', from: dateOnly(-20), to: dateOnly(-18), reason: 'Festival travel', status: 'approved', requestedAt: at(-25, 12) },
      { id: 505, guardId: 108, guardName: 'Imran Khan', from: dateOnly(-8), to: dateOnly(-7), reason: 'Short notice, no cover available', status: 'rejected', requestedAt: at(-10, 9) },
    ],
    staff,
    incidents: [
      { id: 601, guardId: 107, guardName: 'Arjun Reddy', title: 'SOS: aggressive individual at loading bay', description: 'Person attempted to stop the cargo vehicle. Backup requested.', severity: 'SOS', lat: 13.004, lng: 77.601, createdAt: at(0, nowHour, 10) },
      { id: 602, guardId: 103, guardName: 'Amit Singh', title: 'Crowd surge near main stage', description: 'Barricade at Gate 3 pushed back. Crowd redirected to Gate 4.', severity: 'HIGH', ...SITES.palace, createdAt: at(-1, 21, 35) },
      { id: 603, guardId: 101, guardName: 'Rajesh Kumar', title: 'Unauthorised vehicle at Gate 2', description: 'White sedan parked in the fire lane, driver not responding.', severity: 'MEDIUM', ...SITES.orchid, createdAt: at(-2, 14, 5) },
      { id: 604, guardId: 105, guardName: 'Deepak Patil', title: 'CCTV camera 7 offline', description: 'Camera covering the west gate is not recording. Maintenance informed.', severity: 'LOW', ...SITES.lakeside, createdAt: at(-3, 9, 50) },
      { id: 605, guardId: 112, guardName: 'Pooja Desai', title: 'Fire alarm in Block B, false alarm', description: 'Smoke detector triggered by cooking. Reset after inspection.', severity: 'LOW', ...SITES.lakeside, createdAt: at(-5, 19, 20) },
    ],
    sos: { 107: true },
    customer: { name: 'Vikram Rao', email: CUSTOMER_EMAIL, phone: '+91 98860 20101', company: 'Orchid Tech Park Pvt. Ltd.', address: 'Orchid Tech Park, 80 Feet Road, Koramangala, Bengaluru 560034' },
    notifications: {
      superadmin: ops(),
      manager: ops(),
      hr: [
        note(711, 'Leave request from Vikas Chauhan awaiting approval', 'INFO', false, 0, 8),
        note(712, 'Leave request from Mohit Sharma awaiting approval', 'INFO', false, 0, 9),
        note(713, '2 guard licenses expire within 30 days', 'WARNING', false, 1, 9),
        note(714, "Last month's payroll finalized", 'SUCCESS', true, 6, 18),
      ],
      finance: [
        note(721, 'Invoice #304 issued to Swift Logistics', 'INFO', false, 2, 10),
        note(722, 'Payment received for invoice #303 (₹4,32,000)', 'SUCCESS', false, 15, 15),
        note(723, '3 invoices pending collection', 'WARNING', true, 3, 9),
      ],
      customer: [
        note(731, 'Booking #205 received. Our team will contact you shortly.', 'INFO', false, 2, 11),
        note(732, '2 guards assigned to booking #201', 'SUCCESS', true, 38, 10),
        note(733, 'Payment for invoice #301 confirmed', 'SUCCESS', true, 30, 15),
      ],
    },
    auditLogs: [
      log(820, manager, 'update_query_status', 'query #204', 3, 11, { from: 'Pending', to: 'In Progress' }),
      log(819, manager, 'assign_guard', 'guard #107', 3, 11, { guard: 'Arjun Reddy', query: '#204' }),
      log(818, manager, 'assign_guard', 'guard #108', 3, 11, { guard: 'Imran Khan', query: '#204' }),
      log(817, hr, 'update_leave', 'leave #505', 10, 9, { status: 'rejected', guard: 'Imran Khan' }),
      log(816, finance, 'update_invoice', 'invoice #303', 15, 15, { status: 'paid' }),
      log(815, hr, 'create_shift', 'shift for Pooja Desai', 16, 12, { site: 'Prestige Lakeside' }),
      log(814, admin, 'create_staff', 'user #9009', 90, 10, { name: 'Sameer Joshi', role: 'finance' }),
      log(813, hr, 'update_guard', 'guard #109', 21, 10, { status: 'inactive', reason: 'License expired' }),
      log(812, manager, 'update_query_status', 'query #208', 12, 15, { from: 'Pending', to: 'Rejected' }),
      log(811, admin, 'delete_staff', 'user #9010', 45, 17, { name: 'Former HR executive' }),
      log(810, hr, 'create_guard', 'guard #112', 450, 12, { name: 'Pooja Desai' }),
    ],
    extraShifts: [],
    shiftOverrides: {},
    payrollStatus: {},
    nextId: 10_000,
    tick: 0,
  }
  syncAssignments(state)
  return state
}

export function syncAssignments(s) {
  s.queries.forEach((q) => {
    q.assigned = s.guards.filter((g) => g.assignedQueryId === q.id).map((g) => ({ id: g.id, name: g.name, phone: g.phone }))
  })
}

// ── Derived views ──────────────────────────────────────────────────────────────────────────

export const monthKey = (d = new Date()) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
export const shiftMonth = (key, delta) => {
  const [y, m] = key.split('-').map(Number)
  return monthKey(new Date(y, m - 1 + delta, 1))
}
const monthsBack = (key) => {
  const [y, m] = key.split('-').map(Number)
  const n = new Date()
  return (n.getFullYear() - y) * 12 + (n.getMonth() + 1 - m)
}

export function shifts(s, key) {
  const [y, m] = key.split('-').map(Number)
  const today = new Date(); today.setHours(0, 0, 0, 0)
  let days = []
  if (key === monthKey()) {
    for (let i = -6; i <= 6; i++) { const d = new Date(today); d.setDate(d.getDate() + i); if (monthKey(d) === key) days.push(d) }
  } else {
    for (let i = 1; i <= 7; i++) days.push(new Date(y, m - 1, i))
  }
  const now = Date.now()
  const assigned = s.guards.filter((g) => g.assignedQueryId != null)
  const generated = days.flatMap((day) => assigned.map((g, index) => {
    const night = index % 2 === 1
    const start = new Date(day); start.setHours(night ? 20 : 8)
    const end = new Date(start.getTime() + 8 * 3_600_000)
    const status = end < now ? 'COMPLETED' : start < now ? 'IN_PROGRESS' : 'SCHEDULED'
    const worked = status === 'COMPLETED' ? ((day.getDate() + index) % 4 === 0 ? 9 : 8) : 0
    const id = (y * 12 + m) * 10000 + day.getDate() * 100 + index
    return { id, guardId: g.id, guardName: g.name, queryId: g.assignedQueryId, site: SITE_FOR_QUERY[g.assignedQueryId] ?? 'Client site', start: start.toISOString(), end: end.toISOString(), actualHours: worked, status }
  }))
  const extra = s.extraShifts.filter((x) => monthKey(new Date(x.start)) === key)
  return [...generated, ...extra].map((x) => s.shiftOverrides[x.id] ?? x).sort((a, b) => a.start.localeCompare(b.start))
}

export function payroll(s, key) {
  const [y, m] = key.split('-').map(Number)
  const back = monthsBack(key)
  return s.guards.filter((g) => g.status !== 'INACTIVE' || back > 0).map((g) => {
    const hours = 192 + ((g.id * 7 + m) % 5) * 4 - (g.status === 'ON_LEAVE' && back === 0 ? 48 : 0)
    const overtime = (g.id + m) % 3 === 0 ? 12 : (g.id + m) % 3 === 1 ? 6 : 0
    const gross = hours * g.rate + overtime * g.rate * 1.5
    const deductions = Math.round(gross * 0.12)
    const id = (y * 12 + m) * 1000 + (g.id % 1000)
    const defaultStatus = back >= 2 ? 'paid' : back === 1 ? 'finalized' : 'pending'
    return { id, guardId: g.id, guardName: g.name, month: key, hours, overtime, rate: g.rate, gross, deductions, net: gross - deductions, status: s.payrollStatus[id] ?? defaultStatus }
  })
}

const TREND_REV = [1830000, 1912400, 2041800, 2078300, 2251900, 2292614]
const TREND_EXP = [710400, 742600, 781900, 795200, 838700, 857963]
export function figures(s, key) {
  const back = Math.max(monthsBack(key), 0)
  const scale = (arr, i) => arr[Math.max(arr.length - 1 - i, 0)] * (i >= arr.length ? Math.pow(0.97, i - arr.length + 1) : 1)
  const revenue = Math.round(scale(TREND_REV, back))
  const recorded = s.expenses.reduce((t, e) => t + e.amount, 0)
  // The seeded expenses (₹2,80,950) are part of this month's ₹8,57,963; new ones add on top.
  const expenses = Math.round(back === 0 ? 857963 - 280950 + recorded : scale(TREND_EXP, back))
  const outstanding = s.invoices.filter((i) => i.status === 'pending').reduce((t, i) => t + i.amount, 0)
  const pendingCount = s.invoices.filter((i) => i.status === 'pending').length
  const collected = 9983937 + (s.collectedExtra ?? 0)
  const trend = Array.from({ length: 6 }, (_, k) => {
    const i = back + 5 - k
    const mk = shiftMonth(key, -(5 - k))
    return { month: mk, revenue: Math.round(scale(TREND_REV, i)), expenses: Math.round(scale(TREND_EXP, i)) }
  })
  trend[5] = { month: key, revenue, expenses }
  const breakdown = [
    ['Guard Salaries', 0.62], ['Office & Admin', 0.14], ['Uniforms', 0.07], ['Training', 0.06], ['Fuel & Transport', 0.06], ['Equipment & Other', 0.05],
  ].map(([category, f]) => ({ category, amount: Math.round(expenses * f) }))
  return { revenue, expenses, profit: revenue - expenses, outstanding, pendingCount, collected, trend, breakdown }
}

// ── Live tracking simulation ───────────────────────────────────────────────────────────────

const LIVE_HOME = { 101: 'orchid', 102: 'orchid', 103: 'palace', 104: 'palace', 105: 'lakeside', 112: 'lakeside', 110: 'hq' }
export function liveGuards(s) {
  const t = s.tick
  return s.guards.filter((g) => g.status === 'ACTIVE').map((g, i) => {
    let lat, lng
    if (g.id === 107 || g.id === 108) {
      const p = ((t * 0.02 + (g.id === 108 ? 0.03 : 0)) % 1)
      const k = p < 0.5 ? p * 2 : 2 - p * 2
      lat = ESCORT.from.lat + (ESCORT.to.lat - ESCORT.from.lat) * k + (g.id === 108 ? 0.0012 : 0)
      lng = ESCORT.from.lng + (ESCORT.to.lng - ESCORT.from.lng) * k
    } else {
      const site = SITES[LIVE_HOME[g.id] ?? 'hq']
      const a = t * 0.35 + i * 1.7
      lat = site.lat + Math.sin(a) * 0.0018
      lng = site.lng + Math.cos(a) * 0.0022
    }
    const inGeofence = !(g.id === 104 && t % 20 > 14)
    return { guardId: g.id, guardName: g.name, lat, lng, clockedIn: true, inGeofence, severity: s.sos[g.id] ? 'sos' : null, at: new Date().toISOString() }
  })
}

export function chatReply(text) {
  const t = text.toLowerCase()
  if (/(price|cost|rate|charge)/.test(t)) return 'Here are our standard rates:\n\n- **Corporate Guards:** ₹27,000 per guard / month\n- **Society Guards:** ₹24,000 per guard / month\n- **Event Security:** ₹300 per guard / hour\n- **Transport Security:** ₹9,000 per guard / day\n- **CCTV Surveillance:** from ₹65,000 / month\n\nAdd-ons like body cameras and patrol vehicles are priced separately. **New Booking** shows the exact estimate.'
  if (/(book|hire|need guard|request)/.test(t)) return 'I can help you book! Tap **New Booking**, pick a service, choose the number of guards and duration, and add any extras. You\'ll see the estimated cost before you confirm.'
  if (/(service|offer|provide)/.test(t)) return 'We offer **Corporate Guards**, **Society Guards**, **Event Security**, **Transport Security** and **CCTV Surveillance**, all with PSARA-licensed, police-verified guards.'
  if (/(status|track|where)/.test(t)) return 'You can follow every booking under **Bookings**. Tap one to see its status history and the guards assigned to it.'
  if (/(sos|emergency)/.test(t)) return 'Guards raise SOS from their app with a double-tap. The control room sees it instantly on the **Live Map** and **Tracking** screens and can acknowledge it.'
  if (/(hi|hello|hey)/.test(t)) return 'Hello! 👋 I\'m the Garud Kavach assistant. Ask me about our services, pricing, or how to book.'
  return 'Thanks for your message! A member of our team can follow up. Meanwhile, you can ask me about **pricing**, **services**, or **how to book**.'
}

export const nextId = (s) => ++s.nextId
export const DAY_MS = DAY
