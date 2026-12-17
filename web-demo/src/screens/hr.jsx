import { useState } from 'react'
import { CalendarDays, Clock, Plus } from 'lucide-react'
import { useStore, audit } from '../store'
import { monthKey, shifts, SITE_FOR_QUERY } from '../data'
import { Card, Chips, Dialog, Empty, Field, OverviewHeader, StatusPill, fmtDate, fmtShort, fmtTime, tint } from '../ui'
import { MonthNav } from './finance'

const toLocalInput = (iso) => { const d = new Date(iso); d.setMinutes(d.getMinutes() - d.getTimezoneOffset()); return d.toISOString().slice(0, 16) }

/** feature/hr/.../presentation/HrScreens.kt → ShiftScheduleRoute */
export function ShiftSchedule() {
  const { data, toast } = useStore()
  const [month, setMonth] = useState(monthKey())
  const [filter, setFilter] = useState('ALL')
  const [editing, setEditing] = useState(null) // 'new' | shift
  const all = shifts(data, month)
  const shown = all.filter((s) => filter === 'ALL' || s.status === filter)
  const byDay = {}
  shown.forEach((s) => { (byDay[s.start.slice(0, 10)] ??= []).push(s) })
  return (
    <div className="page-pad">
      <OverviewHeader title="Shift Schedule" summary={`${all.length} shifts in ${month}`} right={<button className="btn btn-primary btn-sm" onClick={() => setEditing('new')}><Plus size={16} />Shift</button>} />
      <MonthNav value={month} onChange={setMonth} />
      <Chips options={[['ALL', 'All'], ['SCHEDULED', 'Scheduled'], ['IN_PROGRESS', 'In progress'], ['COMPLETED', 'Completed'], ['CANCELLED', 'Cancelled']]} value={filter} onChange={setFilter} />
      {Object.entries(byDay).map(([day, list]) => (
        <div key={day} style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div className="small muted" style={{ fontWeight: 700, display: 'flex', alignItems: 'center', gap: 6 }}><CalendarDays size={14} />{new Date(day).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'short' })}</div>
          {list.map((s) => (
            <Card key={s.id} onClick={() => setEditing(s)} style={{ padding: 14 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <div className="tile" style={{ background: tint('var(--primary)'), color: 'var(--primary)' }}><Clock size={20} /></div>
                <div style={{ flex: 1, minWidth: 0 }}><b>{s.guardName}</b><div className="small muted">{s.site}</div>
                  <div className="small">{fmtTime(s.start)} – {fmtTime(s.end)}{s.actualHours ? ` · ${s.actualHours} h worked` : ''}</div></div>
                <StatusPill status={s.status} />
              </div>
            </Card>
          ))}
        </div>
      ))}
      {!shown.length && <Empty message="No shifts in this view." />}
      {editing && <ShiftEditor shift={editing === 'new' ? null : editing} onClose={() => setEditing(null)} />}
    </div>
  )
}

function ShiftEditor({ shift, onClose }) {
  const { data, mutate, toast } = useStore()
  const assignable = data.guards.filter((g) => g.status === 'ACTIVE')
  const tomorrow = new Date(); tomorrow.setDate(tomorrow.getDate() + 1); tomorrow.setHours(8, 0, 0, 0)
  const [f, setF] = useState(() => ({
    guardId: String(shift?.guardId ?? assignable[0]?.id ?? ''),
    queryId: String(shift?.queryId ?? 201),
    start: toLocalInput(shift?.start ?? tomorrow.toISOString()),
    end: toLocalInput(shift?.end ?? new Date(tomorrow.getTime() + 8 * 36e5).toISOString()),
    status: shift?.status ?? 'SCHEDULED',
    actualHours: String(shift?.actualHours ?? 0),
  }))
  const set = (k) => (v) => setF((p) => ({ ...p, [k]: v }))
  const valid = f.guardId && new Date(f.end) > new Date(f.start)
  const save = () => {
    const start = new Date(f.start).toISOString(), end = new Date(f.end).toISOString()
    mutate((d) => {
      const g = d.guards.find((x) => x.id === Number(f.guardId))
      if (shift) {
        d.shiftOverrides[shift.id] = { ...shift, start, end, status: f.status, actualHours: Number(f.actualHours) || 0 }
        d.extraShifts = d.extraShifts.map((x) => (x.id === shift.id ? d.shiftOverrides[shift.id] : x))
        audit(d, 'hr', 'update_shift', `shift #${shift.id}`, { status: f.status.toLowerCase() })
      } else {
        d.extraShifts.push({ id: ++d.nextId, guardId: g.id, guardName: g.name, queryId: Number(f.queryId), site: SITE_FOR_QUERY[f.queryId] ?? 'Client site', start, end, actualHours: 0, status: 'SCHEDULED' })
        audit(d, 'hr', 'create_shift', `shift for ${g.name}`, { site: SITE_FOR_QUERY[f.queryId] ?? 'Client site' })
      }
    })
    toast(shift ? 'Shift updated' : `Shift scheduled for ${fmtShort(start)}`)
    onClose()
  }
  return (
    <Dialog title={shift ? `Edit shift · ${shift.guardName}` : 'New shift'} onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button><button className="btn btn-text" disabled={!valid} onClick={save}>Save</button></>}>
      {!shift && <>
        <Field label="Guard" value={f.guardId} onChange={set('guardId')} options={assignable.map((g) => [String(g.id), g.name])} />
        <Field label="Site" value={f.queryId} onChange={set('queryId')} options={Object.entries(SITE_FOR_QUERY)} />
      </>}
      <Field label="Start" value={f.start} onChange={set('start')} type="datetime-local" />
      <Field label="End" value={f.end} onChange={set('end')} type="datetime-local" />
      {shift && <div className="grid2">
        <Field label="Status" value={f.status} onChange={set('status')} options={[['SCHEDULED', 'Scheduled'], ['IN_PROGRESS', 'In progress'], ['COMPLETED', 'Completed'], ['CANCELLED', 'Cancelled'], ['MISSED', 'Missed']]} />
        <Field label="Hours worked" value={f.actualHours} onChange={set('actualHours')} type="number" min="0" step="0.5" />
      </div>}
      {!valid && <p className="small" style={{ color: 'var(--red)', margin: 0 }}>End time must be after the start time.</p>}
    </Dialog>
  )
}

/** HrScreens.kt → LeaveRequestsRoute */
export function LeaveRequests() {
  const { data, mutate, toast } = useStore()
  const [filter, setFilter] = useState('pending')
  const shown = data.leaves.filter((l) => filter === 'all' || l.status === filter).sort((a, b) => b.requestedAt.localeCompare(a.requestedAt))
  const decide = (id, status) => {
    mutate((d) => {
      const l = d.leaves.find((x) => x.id === id); l.status = status
      const g = d.guards.find((x) => x.id === l.guardId)
      if (status === 'approved' && g && new Date(l.from) <= new Date()) g.status = 'ON_LEAVE'
      audit(d, 'hr', 'update_leave', `leave #${id}`, { status, guard: l.guardName })
    })
    toast(`Leave ${status}`)
  }
  const days = (l) => Math.round((new Date(l.to) - new Date(l.from)) / 864e5) + 1
  return (
    <div className="page-pad">
      <OverviewHeader title="Leave Requests" summary={`${data.leaves.filter((l) => l.status === 'pending').length} awaiting a decision`} onRefresh={() => toast('Leave requests refreshed')} />
      <Chips options={[['pending', 'Pending'], ['approved', 'Approved'], ['rejected', 'Rejected'], ['all', 'All']]} value={filter} onChange={setFilter} />
      {shown.map((l) => (
        <Card key={l.id}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}><b style={{ flex: 1 }}>{l.guardName}</b><StatusPill status={l.status} /></div>
          <div style={{ marginTop: 6, fontSize: 14 }}>{fmtDate(l.from)} → {fmtDate(l.to)} · {days(l)} day(s)</div>
          <div className="small muted" style={{ marginTop: 4 }}>{l.reason}</div>
          <div className="small muted" style={{ marginTop: 4 }}>Requested {fmtDate(l.requestedAt)}</div>
          {l.status === 'pending' && <div className="row-actions" style={{ marginTop: 12 }}>
            <button className="btn btn-primary btn-sm" style={{ flex: 1 }} onClick={() => decide(l.id, 'approved')}>Approve</button>
            <button className="btn btn-outline btn-sm" style={{ flex: 1, color: 'var(--red)' }} onClick={() => decide(l.id, 'rejected')}>Reject</button>
          </div>}
        </Card>
      ))}
      {!shown.length && <Empty message={filter === 'pending' ? 'No pending leave requests. 🎉' : 'No leave requests in this view.'} />}
    </div>
  )
}
