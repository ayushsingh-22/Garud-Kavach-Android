import { Banknote, Building2, Camera, CalendarClock, ClipboardList, PartyPopper, ShieldAlert, Truck, Home, Clock } from 'lucide-react'
import { useStore } from '../store'
import { figures, monthKey, shifts } from '../data'
import { AttentionPanel, Card, ListItem, MetricStrip, OverviewHeader, SectionHeader, StatusBreakdown, STATUS_COLORS, daysUntil, fmtDateTime, fmtShort, fmtTime, inr, titleCase, Empty } from '../ui'

export const SERVICE_ICON = {
  'Corporate Guards': Building2, 'Society Guards': Home, 'Event Security': PartyPopper, 'Transport Security': Truck, 'CCTV Surveillance': Camera,
}
export const serviceIcon = (s) => SERVICE_ICON[s?.replace(/ \(.*\)$/, '')] ?? ClipboardList

const refreshed = (toast) => () => toast('Overview refreshed')

/** SuperAdmin + Manager overview (shared/overview/.../OperationsOverviewScreens.kt). */
export function OpsOverview({ role, go }) {
  const { data, toast } = useStore()
  const q = data.queries
  const count = (s) => q.filter((x) => x.status === s).length
  const pending = count('PENDING')
  const active = data.guards.filter((g) => g.status === 'ACTIVE')
  const byService = {}
  q.filter((x) => x.status !== 'REJECTED').forEach((x) => { byService[x.service] = (byService[x.service] ?? 0) + x.cost })
  const top = Object.entries(byService).sort((a, b) => b[1] - a[1])[0]?.[0] ?? '—'
  const f = figures(data, monthKey())
  const isAdmin = role === 'superadmin'

  return (
    <div className="page-pad">
      <OverviewHeader title={isAdmin ? 'Command Overview' : 'Manager Overview'} summary="Live operational picture across requests and guards" onRefresh={refreshed(toast)} />
      {pending > 0
        ? <AttentionPanel urgent title="Requests need review" message={`${pending} client request(s) are waiting for a decision.`} action="Review requests" onAction={() => go('queries')} />
        : <AttentionPanel title="All requests handled" message="No client requests are waiting for a decision." />}
      <MetricStrip items={[
        { label: 'Active services', value: count('IN_PROGRESS'), caption: 'In progress', color: 'var(--blue)' },
        { label: 'Available guards', value: active.length, caption: `of ${data.guards.length} total`, color: 'var(--green)' },
      ]} />
      <MetricStrip items={[
        { label: 'All requests', value: q.length, caption: `${count('RESOLVED')} resolved`, color: 'var(--violet)' },
        { label: 'Top service', value: top, caption: 'By booked value', color: 'var(--amber)' },
      ]} />
      {isAdmin && <>
        <SectionHeader title="Organization" />
        <MetricStrip items={[
          { label: 'Staff accounts', value: data.staff.length, caption: 'Across office roles', color: 'var(--indigo)' },
          { label: 'Monthly profit', value: inr(f.profit), caption: `${f.pendingCount} invoice(s) outstanding`, color: 'var(--teal)' },
        ]} />
        <Card>
          <div className="attention" style={{ padding: 0, background: 'none' }}>
            <div className="t"><Banknote size={26} />Finance position</div>
            <p>{inr(f.revenue)} revenue, {inr(f.expenses)} expenses, {inr(f.outstanding)} outstanding.</p>
            <button className="btn btn-primary" onClick={() => go('finance')}>Open finance</button>
          </div>
        </Card>
      </>}
      <SectionHeader title="Request status" action="Open requests" onAction={() => go('queries')} />
      <StatusBreakdown items={[
        { label: 'Pending', count: pending, color: STATUS_COLORS.PENDING },
        { label: 'In progress', count: count('IN_PROGRESS'), color: STATUS_COLORS.IN_PROGRESS },
        { label: 'Resolved', count: count('RESOLVED'), color: STATUS_COLORS.RESOLVED },
        { label: 'Rejected', count: count('REJECTED'), color: STATUS_COLORS.REJECTED },
      ]} />
      <SectionHeader title="Guard coverage" action="Open guards" onAction={() => go('guards')} />
      <StatusBreakdown items={[
        { label: 'Active', count: active.length, color: STATUS_COLORS.ACTIVE },
        { label: 'Inactive', count: data.guards.filter((g) => g.status === 'INACTIVE').length, color: STATUS_COLORS.INACTIVE },
        { label: 'On leave', count: data.guards.filter((g) => g.status === 'ON_LEAVE').length, color: STATUS_COLORS.ON_LEAVE },
      ]} />
      <SectionHeader title="Recent requests" />
      <div>
        {[...q].sort((a, b) => b.submittedAt.localeCompare(a.submittedAt)).slice(0, 5).map((x) => (
          <ListItem key={x.id} icon={serviceIcon(x.service)} color={STATUS_COLORS[x.status]} title={`#${x.id} · ${x.name}`}
            supporting={`${x.service} · ${fmtShort(x.submittedAt)}`} trailing={titleCase(x.status)} trailingColor={STATUS_COLORS[x.status]} onClick={() => go('queries')} />
        ))}
      </div>
    </div>
  )
}

/** feature/hr/.../presentation/HrOverview.kt */
export function HrOverview({ go }) {
  const { data, toast } = useStore()
  const pendingLeaves = data.leaves.filter((l) => l.status === 'pending').length
  const expiring = data.guards.filter((g) => daysUntil(g.licenseExpiry) <= 30).sort((a, b) => a.licenseExpiry.localeCompare(b.licenseExpiry))
  const all = shifts(data, monthKey())
  const now = new Date().toISOString()
  const upcoming = all.filter((s) => s.start > now)
  const activeShifts = all.filter((s) => s.status === 'IN_PROGRESS').length
  return (
    <div className="page-pad">
      <OverviewHeader title="Workforce Overview" summary="Today’s staffing, leave, and payroll readiness" onRefresh={refreshed(toast)} />
      {pendingLeaves || expiring.length
        ? <AttentionPanel urgent title="Workforce attention" message={`${pendingLeaves} leave request(s) pending and ${expiring.length} license(s) nearing expiry.`} action="Review leave requests" onAction={() => go('leaves')} />
        : <AttentionPanel title="Workforce is in order" message="No pending leave requests or expiring licenses." />}
      <MetricStrip items={[
        { label: 'Guards', value: data.guards.length, caption: 'In directory', color: 'var(--blue)' },
        { label: 'Active shifts', value: activeShifts, caption: 'Right now', color: 'var(--green)' },
      ]} />
      <MetricStrip items={[
        { label: 'Upcoming', value: Math.min(upcoming.length, 5), caption: 'Next scheduled shifts', color: 'var(--teal)' },
        { label: 'Monthly payroll', value: inr(276760), caption: 'Finalized', color: 'var(--violet)' },
      ]} />
      <SectionHeader title="Upcoming shifts" action="Open schedule" onAction={() => go('shifts')} />
      <div>
        {upcoming.slice(0, 5).map((s) => (
          <ListItem key={s.id} icon={Clock} title={s.guardName} supporting={s.site} trailing={`${fmtShort(s.start)}, ${fmtTime(s.start)}`} />
        ))}
        {!upcoming.length && <Empty message="No upcoming shifts." />}
      </div>
      <SectionHeader title="License expiry" action="Open directory" onAction={() => go('guards')} />
      <div>
        {expiring.map((g) => {
          const d = daysUntil(g.licenseExpiry)
          return <ListItem key={g.id} icon={ShieldAlert} color={d < 0 ? 'var(--red)' : 'var(--amber)'} title={g.name} supporting={g.licenseNo}
            trailing={d < 0 ? 'Expired' : `${d} days`} trailingColor={d < 0 ? 'var(--red)' : 'var(--amber)'} />
        })}
      </div>
    </div>
  )
}

/** feature/customer/.../presentation/CustomerOverview.kt */
export function CustomerOverview({ go, openBooking }) {
  const { data, toast } = useStore()
  const mine = data.queries.filter((q) => q.email === data.customer.email)
  const c = (s) => mine.filter((q) => q.status === s).length
  const committed = mine.filter((q) => q.status !== 'REJECTED').reduce((t, q) => t + q.cost, 0)
  return (
    <div className="page-pad">
      <OverviewHeader title={`Welcome, ${data.customer.name.split(' ')[0]}`} summary="Your security requests and current service status" onRefresh={refreshed(toast)} />
      {c('IN_PROGRESS')
        ? <AttentionPanel title="Protection in progress" message={`${c('IN_PROGRESS')} security service(s) are currently in progress.`} action="Track bookings" onAction={() => go('bookings')} />
        : <AttentionPanel title="No active services" message="Book a service to get guards on site." action="New booking" onAction={() => go('book')} />}
      <MetricStrip items={[
        { label: 'Active', value: c('IN_PROGRESS'), caption: 'Services in progress', color: 'var(--blue)' },
        { label: 'Pending', value: c('PENDING'), caption: 'Awaiting review', color: 'var(--amber)' },
      ]} />
      <MetricStrip items={[
        { label: 'Completed', value: c('RESOLVED'), caption: 'Resolved services', color: 'var(--green)' },
        { label: 'Committed', value: inr(committed), caption: 'Excludes rejected requests', color: 'var(--violet)' },
      ]} />
      <SectionHeader title="Recent bookings" action="View all" onAction={() => go('bookings')} />
      <div>
        {[...mine].sort((a, b) => b.submittedAt.localeCompare(a.submittedAt)).map((q) => (
          <ListItem key={q.id} icon={serviceIcon(q.service)} color={STATUS_COLORS[q.status]} title={q.service}
            supporting={`Reference #${q.id} · ${q.guards} guard(s)`} trailing={titleCase(q.status)} trailingColor={STATUS_COLORS[q.status]} onClick={() => openBooking(q.id)} />
        ))}
      </div>
      <Card>
        <div className="attention" style={{ padding: 0, background: 'none' }}>
          <div className="t"><CalendarClock size={24} />Need more cover?</div>
          <p>Add guards for an event or a new site in under a minute.</p>
          <button className="btn btn-primary" onClick={() => go('book')}>Book a service</button>
        </div>
      </Card>
      <p className="muted small" style={{ textAlign: 'center', margin: 0 }}>Last booking {mine[0] ? fmtDateTime(mine.map((m) => m.submittedAt).sort().at(-1)) : '—'}</p>
    </div>
  )
}
