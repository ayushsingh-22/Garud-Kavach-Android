import { useState } from 'react'
import { ChevronRight, Search as SearchIcon, UserPlus, Wand2 } from 'lucide-react'
import { useStore, audit } from '../store'
import { ADDONS } from '../data'
import { Card, Chips, Dialog, Empty, Field, KV, OverviewHeader, Search, Sheet, StatusPill, STATUS_COLORS, fmtDateTime, inr, tint, titleCase } from '../ui'
import { serviceIcon } from './overview'

const FILTERS = [['ALL', 'All'], ['PENDING', 'Pending'], ['IN_PROGRESS', 'In Progress'], ['RESOLVED', 'Resolved'], ['REJECTED', 'Rejected']]

/** shared/queries/.../presentation/QueryManagementScreen.kt */
export function QueryManagement({ role }) {
  const { data, toast } = useStore()
  const [filter, setFilter] = useState('ALL')
  const [text, setText] = useState('')
  const [openId, setOpenId] = useState(null)
  const shown = data.queries
    .filter((q) => filter === 'ALL' || q.status === filter)
    .filter((q) => `${q.id} ${q.name} ${q.service} ${q.email}`.toLowerCase().includes(text.toLowerCase()))
    .sort((a, b) => b.submittedAt.localeCompare(a.submittedAt))
  return (
    <div className="page-pad">
      <OverviewHeader title="Query Management" summary={`${shown.length} of ${data.queries.length} requests`} onRefresh={() => toast('Requests refreshed')} />
      <Search icon={SearchIcon} value={text} onChange={setText} placeholder="Search requests" />
      <Chips options={FILTERS} value={filter} onChange={setFilter} />
      {shown.map((q) => <QueryCard key={q.id} q={q} onClick={() => setOpenId(q.id)} />)}
      {!shown.length && <Empty message="No requests match this filter." />}
      {openId && <QueryDetail id={openId} role={role} onClose={() => setOpenId(null)} />}
    </div>
  )
}

function QueryCard({ q, onClick }) {
  const Icon = serviceIcon(q.service)
  return (
    <Card onClick={onClick}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
        <div className="tile" style={{ width: 36, height: 36, borderRadius: '50%', background: tint('var(--amber)', 20), color: 'var(--amber)' }}><Icon size={18} /></div>
        <b style={{ flex: 1, fontSize: 16 }}>#{q.id} · {q.name}</b>
        <StatusPill status={q.status} />
      </div>
      <div style={{ marginTop: 10, fontSize: 15 }}>{q.service}</div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 }}>
        <span className="muted small">{q.guards} guard(s) · {q.durationValue} {q.durationType}</span>
        <b style={{ color: 'var(--primary)' }}>{inr(q.cost)}</b>
      </div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 }}>
        <span className="muted small">{fmtDateTime(q.submittedAt)}</span>
        <ChevronRight size={18} className="muted" />
      </div>
    </Card>
  )
}

function QueryDetail({ id, role, onClose }) {
  const { data, mutate, toast } = useStore()
  const [assigning, setAssigning] = useState(false)
  const q = data.queries.find((x) => x.id === id)
  if (!q) return null
  const setStatus = (status) => {
    mutate((d) => {
      const t = d.queries.find((x) => x.id === id)
      audit(d, role, 'update_query_status', `query #${id}`, { from: titleCase(t.status), to: titleCase(status) })
      t.status = status
      if (status === 'RESOLVED' || status === 'REJECTED') d.guards.forEach((g) => { if (g.assignedQueryId === id) g.assignedQueryId = null })
    })
    toast(`Request #${id} marked ${titleCase(status).toLowerCase()}`)
  }
  const autoAssign = () => {
    const need = q.guards - q.assigned.length
    const picks = data.guards.filter((g) => g.status === 'ACTIVE' && g.assignedQueryId == null).slice(0, Math.max(need, 0)).map((g) => g.id)
    if (!picks.length) { toast(need > 0 ? 'No free guards available right now' : 'This request is fully staffed'); return }
    mutate((d) => {
      d.guards.filter((g) => picks.includes(g.id)).forEach((g) => {
        g.assignedQueryId = id
        audit(d, role, 'assign_guard', `guard #${g.id}`, { guard: g.name, query: `#${id}` })
      })
      const t = d.queries.find((x) => x.id === id)
      if (t.status === 'PENDING') t.status = 'IN_PROGRESS'
    })
    toast(`${picks.length} guard(s) auto-assigned`)
  }
  const unassign = (gid) => mutate((d) => { d.guards.find((g) => g.id === gid).assignedQueryId = null })
  const open = q.status === 'PENDING' || q.status === 'IN_PROGRESS'
  const addons = ADDONS.filter((a) => q.addons[a.key]).map((a) => a.label)
  return (
    <Sheet title={`Request #${q.id}`} onClose={onClose}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}><StatusPill status={q.status} /><span className="muted small">{fmtDateTime(q.submittedAt)}</span></div>
      <p style={{ margin: '6px 0 12px', lineHeight: 1.5 }}>{q.message}</p>
      <KV k="Client" v={q.name} /><KV k="Email" v={q.email} /><KV k="Phone" v={q.phone} />
      <KV k="Service" v={q.service} /><KV k="Guards" v={q.guards} /><KV k="Duration" v={`${q.durationValue} ${q.durationType}`} />
      <KV k="Add-ons" v={addons.join(', ') || 'None'} /><KV k="Estimated cost" v={inr(q.cost)} />
      <h4 style={{ margin: '16px 0 6px' }}>Assigned guards ({q.assigned.length}/{q.guards})</h4>
      {q.assigned.map((g) => (
        <div className="kv" key={g.id}><span style={{ color: 'var(--on-surface)', fontWeight: 600 }}>{g.name}<br /><small className="muted">{g.phone}</small></span>
          {open && <button className="btn btn-text btn-sm" style={{ color: 'var(--red)' }} onClick={() => unassign(g.id)}>Unassign</button>}</div>
      ))}
      {!q.assigned.length && <p className="muted small">No guards assigned yet.</p>}
      {open && <div className="row-actions" style={{ marginTop: 12 }}>
        <button className="btn btn-outline btn-sm" onClick={autoAssign}><Wand2 size={16} />Auto-assign</button>
        <button className="btn btn-outline btn-sm" onClick={() => setAssigning(true)}><UserPlus size={16} />Assign guard</button>
      </div>}
      <div className="row-actions" style={{ marginTop: 18 }}>
        {q.status === 'PENDING' && <><button className="btn btn-primary" style={{ flex: 1 }} onClick={() => setStatus('IN_PROGRESS')}>Approve</button>
          <button className="btn btn-outline" style={{ flex: 1, color: 'var(--red)' }} onClick={() => setStatus('REJECTED')}>Reject</button></>}
        {q.status === 'IN_PROGRESS' && <button className="btn btn-primary btn-block" onClick={() => setStatus('RESOLVED')}>Mark as resolved</button>}
        {!open && <button className="btn btn-outline btn-block" onClick={() => setStatus('PENDING')}>Reopen request</button>}
      </div>
      {assigning && <AssignGuardDialog queryId={q.id} role={role} onClose={() => setAssigning(false)} />}
    </Sheet>
  )
}

export function AssignGuardDialog({ queryId, guardId, role, onClose }) {
  const { data, mutate, toast } = useStore()
  const free = data.guards.filter((g) => g.status === 'ACTIVE')
  const openQueries = data.queries.filter((q) => q.status === 'PENDING' || q.status === 'IN_PROGRESS')
  const [g, setG] = useState(String(guardId ?? free.find((x) => x.assignedQueryId == null)?.id ?? free[0]?.id ?? ''))
  const [q, setQ] = useState(String(queryId ?? openQueries[0]?.id ?? ''))
  const save = () => {
    mutate((d) => {
      const guard = d.guards.find((x) => x.id === Number(g))
      guard.assignedQueryId = Number(q)
      const t = d.queries.find((x) => x.id === Number(q)); if (t.status === 'PENDING') t.status = 'IN_PROGRESS'
      audit(d, role, 'assign_guard', `guard #${guard.id}`, { guard: guard.name, query: `#${q}` })
    })
    toast('Guard assigned')
    onClose()
  }
  return (
    <Dialog title="Assign guard" onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button><button className="btn btn-text" disabled={!g || !q} onClick={save}>Assign</button></>}>
      {guardId == null && <Field label="Guard" value={g} onChange={setG} options={free.map((x) => [String(x.id), `${x.name}${x.assignedQueryId ? ` (on #${x.assignedQueryId})` : ' (available)'}`])} />}
      {queryId == null && <Field label="Request" value={q} onChange={setQ} options={openQueries.map((x) => [String(x.id), `#${x.id} · ${x.name} · ${x.service}`])} />}
      <p className="muted small" style={{ margin: 0 }}>Reassigning moves the guard off their current request.</p>
    </Dialog>
  )
}

export { STATUS_COLORS }
