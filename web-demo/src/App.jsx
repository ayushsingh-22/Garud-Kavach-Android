import { useEffect, useState } from 'react'
import {
  Banknote, CalendarClock, CalendarX, ClipboardList, History, Home, Info, LayoutDashboard, List, MapPin, Map as MapIcon,
  PlusCircle, Receipt, Shield, Sparkles, User, Users, Wallet, ChevronRight, Github, Smartphone, ArrowLeft, Building, UserCog, Landmark,
} from 'lucide-react'
import { StoreProvider, useStore } from './store'
import { ROLES } from './data'
import { Card, tint } from './ui'
import { BottomNav, ChatSheet, DemoBanner, Drawer, LOGO, NotificationSheet, TopBar } from './chrome'
import { CustomerOverview, HrOverview, OpsOverview } from './screens/overview'
import { QueryManagement } from './screens/queries'
import { GuardDirectory, GuardTracking, LiveMap } from './screens/guards'
import { AuditLog, StaffManagement } from './screens/admin'
import { Expenses, FinanceOverview, Invoices, PayrollScreen } from './screens/finance'
import { LeaveRequests, ShiftSchedule } from './screens/hr'
import { BookingDetailSheet, CustomerProfile, MyBookings, NewBooking } from './screens/customer'

const REPO = 'https://github.com/ayushsingh-22/Garud-Kavach-Android'

// Drawer / bottom-nav items per role, in the same order as each role's NavHost on Android.
const NAV = {
  superadmin: [['overview', 'Overview', LayoutDashboard], ['queries', 'Queries', ClipboardList], ['guards', 'Guards', Shield], ['tracking', 'Tracking', MapPin], ['map', 'Live Map', MapIcon], ['staff', 'Staff', Users], ['finance', 'Finance', Landmark], ['audit', 'Audit Log', History]],
  manager: [['overview', 'Overview', LayoutDashboard], ['queries', 'Queries', ClipboardList], ['guards', 'Guards', Shield], ['tracking', 'Tracking', MapPin], ['map', 'Live Map', MapIcon], ['audit', 'Audit Log', History]],
  hr: [['overview', 'Overview', LayoutDashboard], ['guards', 'Guard Directory', Users], ['shifts', 'Shifts', CalendarClock], ['payroll', 'Payroll', Wallet], ['leaves', 'Leaves', CalendarX]],
  finance: [['overview', 'P&L Overview', Landmark], ['invoices', 'Invoices', Receipt], ['expenses', 'Expenses', Banknote], ['payroll', 'Payroll', Wallet]],
  customer: [['overview', 'Overview', Home], ['bookings', 'Bookings', List], ['book', 'New Booking', PlusCircle], ['profile', 'Profile', User]],
}
const navItems = (role) => NAV[role].map(([key, label, icon]) => ({ key, label, icon }))
const ROLE_STYLE = { superadmin: [UserCog, '#ea580c'], manager: [Users, '#3b82f6'], hr: [Building, '#8b5cf6'], finance: [Landmark, '#0d9488'], customer: [User, '#6366f1'] }

// #/ → role picker, #/<role> → role home, #/<role>/<screen> → that screen.
function parseHash() {
  const [role, screen] = window.location.hash.replace(/^#\/?/, '').split('/')
  if (!ROLES[role]) return { role: null, screen: null }
  return { role, screen: NAV[role].some(([k]) => k === screen) ? screen : 'overview' }
}

export default function App() {
  return <StoreProvider><Root /></StoreProvider>
}

function Root() {
  const { reset } = useStore()
  const [route, setRoute] = useState(parseHash)
  const [themeMode, setThemeMode] = useState(() => localStorage.getItem('gk-theme') ?? 'light')
  const [systemDark, setSystemDark] = useState(() => matchMedia('(prefers-color-scheme: dark)').matches)

  useEffect(() => {
    const h = () => setRoute(parseHash())
    window.addEventListener('hashchange', h)
    const mq = matchMedia('(prefers-color-scheme: dark)')
    const m = (e) => setSystemDark(e.matches)
    mq.addEventListener('change', m)
    return () => { window.removeEventListener('hashchange', h); mq.removeEventListener('change', m) }
  }, [])
  const dark = themeMode === 'dark' || (themeMode === 'system' && systemDark)
  useEffect(() => { document.documentElement.dataset.theme = dark ? 'dark' : 'light'; localStorage.setItem('gk-theme', themeMode) }, [dark, themeMode])
  useEffect(() => { document.title = route.role ? `${ROLES[route.role].label} · Garud Kavach Android demo` : 'Garud Kavach · Android app demo' }, [route.role])

  const go = (role, screen = 'overview') => { window.location.hash = role ? `/${role}${screen !== 'overview' ? `/${screen}` : ''}` : '/' }
  const exit = () => { reset(); go(null) }

  return (
    <div className="page">
      <Intro route={route} go={go} />
      <div className="phone">
        <div className="screen">
          <StatusBar light={!route.role} />
          {route.role
            ? <RoleApp key={route.role} role={route.role} screen={route.screen} go={go} onExit={exit} themeMode={themeMode} setThemeMode={setThemeMode} />
            : <Picker onPick={(r) => go(r)} />}
        </div>
      </div>
    </div>
  )
}

function StatusBar({ light }) {
  const [now, setNow] = useState(new Date())
  useEffect(() => { const id = setInterval(() => setNow(new Date()), 30_000); return () => clearInterval(id) }, [])
  return (
    <div className={`statusbar ${light ? 'light' : ''}`}>
      <span>{now.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: false })}</span>
      <span className="sb-icons" aria-hidden="true">
        <svg width="17" height="12" viewBox="0 0 17 12" fill="currentColor"><rect x="0" y="8" width="3" height="4" rx="1" /><rect x="4.5" y="5.5" width="3" height="6.5" rx="1" /><rect x="9" y="3" width="3" height="9" rx="1" /><rect x="13.5" y="0" width="3" height="12" rx="1" /></svg>
        <svg width="26" height="12" viewBox="0 0 26 12"><rect x=".5" y=".5" width="22" height="11" rx="3.5" fill="none" stroke="currentColor" opacity=".5" /><rect x="2" y="2" width="17" height="8" rx="2" fill="currentColor" /><rect x="23.5" y="4" width="2" height="4" rx="1" fill="currentColor" opacity=".5" /></svg>
      </span>
    </div>
  )
}

/** feature/auth/.../demo/DemoPickerScreen.kt */
function Picker({ onPick }) {
  return (
    <div className="content">
      <div className="topbar"><a className="icon-btn" href={REPO} aria-label="Source on GitHub" target="_blank" rel="noreferrer"><ArrowLeft size={22} /></a><h1>Try the demo</h1></div>
      <div className="picker">
        <img className="logo" src={LOGO} alt="Garud Kavach" />
        <h2>Explore Garud Kavach as</h2>
        <p>Pick a role to see the app with realistic sample data. No account needed.</p>
        {Object.entries(ROLES).map(([k, r]) => {
          const [Icon, color] = ROLE_STYLE[k]
          return (
            <Card key={k} onClick={() => onPick(k)} className="role-card" style={{ background: 'none', border: 0, padding: '8px 4px' }}>
              <div className="tile" style={{ background: tint(color, 16), color }}><Icon size={26} /></div>
              <div style={{ flex: 1 }}><div className="t">{r.label}</div><div className="d">{r.blurb}</div></div>
              <ChevronRight size={22} className="muted" />
            </Card>
          )
        })}
        <div className="info-line"><Info size={18} style={{ flexShrink: 0 }} />Everything runs in your browser. Nothing is sent to a server, and changes reset when you exit the demo.</div>
      </div>
    </div>
  )
}

function RoleApp({ role, screen, go, onExit, themeMode, setThemeMode }) {
  const [drawer, setDrawer] = useState(false)
  const [notes, setNotes] = useState(false)
  const [chat, setChat] = useState(false)
  const [chatMessages, setChatMessages] = useState([])
  const [booking, setBooking] = useState(null)
  const { toastMsg } = useStore()
  const isCustomer = role === 'customer'
  const nav = (s) => go(role, s)

  useEffect(() => { document.querySelector('.content')?.scrollTo(0, 0) }, [screen])

  const screens = {
    superadmin: { overview: <OpsOverview role={role} go={nav} />, queries: <QueryManagement role={role} />, guards: <GuardDirectory role={role} />, tracking: <GuardTracking role={role} />, map: <LiveMap />, staff: <StaffManagement />, finance: <FinanceOverview />, audit: <AuditLog /> },
    manager: { overview: <OpsOverview role={role} go={nav} />, queries: <QueryManagement role={role} />, guards: <GuardDirectory role={role} />, tracking: <GuardTracking role={role} />, map: <LiveMap />, audit: <AuditLog /> },
    hr: { overview: <HrOverview go={nav} />, guards: <GuardDirectory role={role} />, shifts: <ShiftSchedule />, payroll: <PayrollScreen mode="hr" />, leaves: <LeaveRequests /> },
    finance: { overview: <FinanceOverview go={nav} />, invoices: <Invoices />, expenses: <Expenses />, payroll: <PayrollScreen mode="finance" /> },
    customer: { overview: <CustomerOverview go={nav} openBooking={setBooking} />, bookings: <MyBookings openBooking={setBooking} />, book: <NewBooking onDone={() => nav('bookings')} />, profile: <CustomerProfile themeMode={themeMode} setThemeMode={setThemeMode} onLogout={onExit} /> },
  }[role]

  return (
    <div className={`screen-inner ${isCustomer ? 'with-bottom-nav' : ''}`} style={{ flex: 1, display: 'flex', flexDirection: 'column', minHeight: 0, position: 'relative' }}>
      <DemoBanner role={role} onSwitch={(r) => go(r)} onExit={onExit} />
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', minHeight: 0, position: 'relative' }}>
        <TopBar title={ROLES[role].title} role={role} onMenu={isCustomer ? null : () => setDrawer(true)} onNotifications={() => setNotes(true)} onLogout={isCustomer ? onExit : null} />
        <div className="content">{screens[screen]}</div>
        {isCustomer && <BottomNav items={navItems(role)} current={screen} onPick={nav} />}
        <button className="fab" aria-label="Open assistant" onClick={() => setChat(true)}><Sparkles size={26} /></button>
        {drawer && <Drawer role={role} items={navItems(role)} current={screen} onPick={nav} onClose={() => setDrawer(false)} themeMode={themeMode} setThemeMode={setThemeMode} onLogout={onExit} />}
        {notes && <NotificationSheet role={role} onClose={() => setNotes(false)} />}
        {chat && <ChatSheet onClose={() => setChat(false)} onStartBooking={isCustomer ? () => nav('book') : null} messages={chatMessages} setMessages={setChatMessages} />}
        {booking && <BookingDetailSheet id={booking} onClose={() => setBooking(null)} />}
        {toastMsg && <div className="toast" role="status">{toastMsg}</div>}
      </div>
    </div>
  )
}

/** Desktop-only side panel: what this is, quick links into each role, and where the real app lives. */
function Intro({ route, go }) {
  return (
    <section className="intro">
      <img src={LOGO} alt="Garud Kavach" />
      <h1>Garud Kavach for Android: interactive demo</h1>
      <p>A browser version of the native app’s <b>demo mode</b>: the same screens, sample data and flows as the Kotlin and Jetpack Compose app. Approve a booking as a Manager, watch guards move on the live map, finalize payroll as HR, then pay it as Finance.</p>
      <div className="role-links">
        {Object.entries(ROLES).map(([k, r]) => {
          const [Icon, color] = ROLE_STYLE[k]
          return <button key={k} className={route.role === k ? 'on' : ''} onClick={() => go(k)}><Icon size={20} color={color} /><span>{r.label}<small>{r.blurb}</small></span></button>
        })}
      </div>
      <div className="badges"><span>Kotlin 2.2</span><span>Jetpack Compose · Material 3</span><span>Hilt</span><span>Retrofit + WebSockets</span><span>osmdroid</span></div>
      <p className="note" style={{ marginTop: 16 }}>
        <Smartphone size={14} style={{ verticalAlign: -2 }} /> Native source and APK: <a href={REPO} target="_blank" rel="noreferrer"><Github size={14} style={{ verticalAlign: -2 }} /> Garud-Kavach-Android</a>
      </p>
    </section>
  )
}
