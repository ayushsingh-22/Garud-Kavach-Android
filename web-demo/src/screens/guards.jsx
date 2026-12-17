import { useEffect, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { AlertOctagon, ChevronRight, Plus, Search as SearchIcon, User } from 'lucide-react'
import { useStore, audit } from '../store'
import { liveGuards } from '../data'
import { Card, Chips, Confirm, Dialog, Empty, Field, KV, OverviewHeader, Pill, Search, Sheet, StatusPill, daysUntil, fmtDate, fmtDateTime, fmtTime, inr, tint, titleCase } from '../ui'
import { AssignGuardDialog } from './queries'

const FILTERS = [['ALL', 'All'], ['ACTIVE', 'Active'], ['INACTIVE', 'Inactive'], ['ON_LEAVE', 'On leave'], ['EXPIRING', 'Expiring soon']]

/** shared/guards/.../presentation/GuardDirectoryScreen.kt: "Guard Management" (ops) / "Guard Directory" (HR). */
export function GuardDirectory({ role }) {
  const { data, toast } = useStore()
  const [filter, setFilter] = useState('ALL')
  const [text, setText] = useState('')
  const [openId, setOpenId] = useState(null)
  const [editing, setEditing] = useState(null) // null | 'new' | guard id
  const shown = data.guards
    .filter((g) => filter === 'ALL' || (filter === 'EXPIRING' ? daysUntil(g.licenseExpiry) <= 30 : g.status === filter))
    .filter((g) => `${g.name} ${g.phone} ${g.licenseNo}`.toLowerCase().includes(text.toLowerCase()))
  return (
    <div className="page-pad">
      <OverviewHeader title={role === 'hr' ? 'Guard Directory' : 'Guard Management'} summary={`${shown.length} of ${data.guards.length} guards`} onRefresh={() => toast('Guards refreshed')} />
      <button className="btn btn-primary btn-block" onClick={() => setEditing('new')}><Plus size={20} />Add guard</button>
      <Search icon={SearchIcon} value={text} onChange={setText} placeholder="Search guards" />
      <Chips options={FILTERS} value={filter} onChange={setFilter} />
      <div>
        {shown.map((g) => {
          const d = daysUntil(g.licenseExpiry)
          return (
            <div key={g.id} className="list-item click" onClick={() => setOpenId(g.id)}>
              <div className="tile" style={{ borderRadius: '50%', background: 'var(--sc)', color: 'var(--muted)' }}><User size={22} /></div>
              <div className="main">
                <div className="title">{g.name}</div>
                <div className="sup">{g.phone}</div>
                <div className="sup" style={{ fontWeight: 600, color: g.assignedQueryId ? 'var(--on-surface)' : 'var(--green)' }}>{g.assignedQueryId ? `Assigned to #${g.assignedQueryId}` : 'Available'}</div>
              </div>
              <div style={{ textAlign: 'right', display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 6 }}>
                <StatusPill status={g.status} />
                <span className="small" style={{ color: d <= 30 ? 'var(--red)' : 'var(--muted)', fontWeight: d <= 30 ? 600 : 400 }}>
                  {d < 0 ? 'Expired' : d <= 30 ? `Expires in ${d} days` : `Expires ${fmtDate(g.licenseExpiry)}`}
                </span>
              </div>
              <ChevronRight size={18} className="muted" />
            </div>
          )
        })}
      </div>
      {!shown.length && <Empty message="No guards match this filter." />}
      {openId && <GuardDetail id={openId} role={role} onClose={() => setOpenId(null)} onEdit={() => setEditing(openId)} />}
      {editing && <GuardEditor id={editing === 'new' ? null : editing} role={role} onClose={() => setEditing(null)} />}
    </div>
  )
}

function GuardDetail({ id, role, onClose, onEdit }) {
  const { data, mutate, toast } = useStore()
  const [confirmDelete, setConfirmDelete] = useState(false)
  const [assigning, setAssigning] = useState(false)
  const [token, setToken] = useState(null)
  const g = data.guards.find((x) => x.id === id)
  if (!g) return null
  const d = daysUntil(g.licenseExpiry)
  return (
    <Sheet title={g.name} onClose={onClose}>
      <div style={{ display: 'flex', gap: 8, marginBottom: 10 }}><StatusPill status={g.status} />{d <= 30 && <Pill color="var(--red)">{d < 0 ? 'License expired' : `License expires in ${d} days`}</Pill>}</div>
      <KV k="Guard ID" v={`#${g.id}`} /><KV k="Phone" v={g.phone} /><KV k="Email" v={g.email} /><KV k="Address" v={g.address} />
      <KV k="License no." v={g.licenseNo} /><KV k="License expiry" v={fmtDate(g.licenseExpiry)} /><KV k="Hourly rate" v={inr(g.rate)} />
      <KV k="Assignment" v={g.assignedQueryId ? `Request #${g.assignedQueryId}` : 'Available'} /><KV k="Joined" v={fmtDate(g.joinedAt)} />
      {token && <Card style={{ marginTop: 12 }}><div className="small muted">Guard app login token (demo)</div><b style={{ fontFamily: 'monospace', fontSize: 16 }}>{token}</b></Card>}
      <div className="row-actions" style={{ marginTop: 16 }}>
        <button className="btn btn-primary" style={{ flex: 1 }} onClick={onEdit}>Edit</button>
        {g.status === 'ACTIVE' && <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => setAssigning(true)}>Assign</button>}
      </div>
      <div className="row-actions" style={{ marginTop: 8 }}>
        {g.assignedQueryId && <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => { mutate((dd) => { dd.guards.find((x) => x.id === id).assignedQueryId = null }); toast('Guard unassigned') }}>Unassign</button>}
        <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => setToken(`GK-${g.id}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`)}>Login token</button>
        <button className="btn btn-outline" style={{ flex: 1, color: 'var(--red)' }} onClick={() => setConfirmDelete(true)}>Delete</button>
      </div>
      {assigning && <AssignGuardDialog guardId={g.id} role={role} onClose={() => setAssigning(false)} />}
      {confirmDelete && <Confirm title="Delete guard?" danger confirm="Delete" message={`${g.name} will be removed from the directory and unassigned from any request.`}
        onClose={() => setConfirmDelete(false)} onConfirm={() => { mutate((dd) => { dd.guards = dd.guards.filter((x) => x.id !== id); audit(dd, role, 'delete_guard', `guard #${id}`, { name: g.name }) }); toast('Guard deleted'); onClose() }} />}
    </Sheet>
  )
}

function GuardEditor({ id, role, onClose }) {
  const { data, mutate, toast } = useStore()
  const g = id ? data.guards.find((x) => x.id === id) : null
  const [f, setF] = useState(() => ({
    name: g?.name ?? '', phone: g?.phone ?? '', email: g?.email ?? '', address: g?.address ?? 'Bengaluru, Karnataka',
    licenseNo: g?.licenseNo ?? '', licenseExpiry: g?.licenseExpiry ?? new Date(Date.now() + 365 * 864e5).toISOString().slice(0, 10),
    status: g?.status ?? 'ACTIVE', rate: String(g?.rate ?? 180),
  }))
  const set = (k) => (v) => setF((p) => ({ ...p, [k]: v }))
  const valid = f.name.trim() && f.phone.trim() && f.licenseNo.trim()
  const save = () => {
    mutate((d) => {
      if (g) {
        Object.assign(d.guards.find((x) => x.id === id), { ...f, rate: Number(f.rate) || 0 })
        audit(d, role, 'update_guard', `guard #${id}`, { name: f.name, status: f.status.toLowerCase() })
      } else {
        const nid = Math.max(...d.guards.map((x) => x.id)) + 1
        d.guards.push({ id: nid, ...f, rate: Number(f.rate) || 0, assignedQueryId: null, joinedAt: new Date().toISOString() })
        audit(d, role, 'create_guard', `guard #${nid}`, { name: f.name })
      }
    })
    toast(g ? 'Guard updated' : 'Guard added')
    onClose()
  }
  return (
    <Dialog title={g ? 'Edit guard' : 'Add guard'} onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button><button className="btn btn-text" disabled={!valid} onClick={save}>Save</button></>}>
      <Field label="Full name" value={f.name} onChange={set('name')} placeholder="e.g. Ramesh Iyer" />
      <Field label="Phone" value={f.phone} onChange={set('phone')} placeholder="+91 98450 00000" />
      <Field label="Email" value={f.email} onChange={set('email')} type="email" />
      <Field label="Address" value={f.address} onChange={set('address')} />
      <div className="grid2">
        <Field label="License no." value={f.licenseNo} onChange={set('licenseNo')} placeholder="KA-PSARA-…" />
        <Field label="License expiry" value={f.licenseExpiry} onChange={set('licenseExpiry')} type="date" />
      </div>
      <div className="grid2">
        <Field label="Status" value={f.status} onChange={set('status')} options={[['ACTIVE', 'Active'], ['INACTIVE', 'Inactive'], ['ON_LEAVE', 'On leave']]} />
        <Field label="Hourly rate (₹)" value={f.rate} onChange={set('rate')} type="number" min="0" />
      </div>
    </Dialog>
  )
}

const SEVERITY = { SOS: 'var(--red)', HIGH: '#ea580c', MEDIUM: 'var(--amber)', LOW: 'var(--blue)' }

/** shared/guards/.../presentation/GuardTrackingScreen.kt */
export function GuardTracking({ role }) {
  const { data, mutate, toast } = useStore()
  const [incident, setIncident] = useState(null)
  const live = liveGuards(data)
  const sos = live.filter((g) => g.severity === 'sos')
  const ack = (gid) => { mutate((d) => { delete d.sos[gid]; audit(d, role, 'clear_sos', `guard #${gid}`, {}) }); toast('SOS acknowledged') }
  return (
    <div className="page-pad">
      <div className="ov-head"><div><h2>Guard Tracking</h2></div><span className="conn"><span className="dot" style={{ background: 'var(--green)' }} />Live</span></div>
      {sos.length > 0 && <>
        <p className="sos-label">Active SOS</p>
        {sos.map((g) => {
          const inc = data.incidents.find((i) => i.guardId === g.guardId && i.severity === 'SOS')
          return (
            <div className="sos-banner" key={g.guardId}>
              <div className="row">
                <div style={{ flex: 1 }}><div className="n">{g.guardName}</div><div className="small">Emergency SOS active</div></div>
                <button className="btn btn-danger btn-sm" style={{ padding: '10px 18px' }} onClick={() => ack(g.guardId)}>Acknowledge</button>
              </div>
              {inc && <button className="btn btn-text btn-block" onClick={() => setIncident(inc)}>View report</button>}
            </div>
          )
        })}
      </>}
      <p className="section-label">On duty ({live.length})</p>
      <div>
        {live.map((g) => (
          <div className="list-item" key={g.guardId}>
            <span className="dot" style={{ width: 10, height: 10, background: g.severity ? 'var(--red)' : g.inGeofence ? 'var(--green)' : 'var(--amber)' }} />
            <div className="main">
              <div className="title">{g.guardName}</div>
              <div className="sup" style={{ color: g.severity ? 'var(--red)' : g.inGeofence ? undefined : 'var(--amber)' }}>
                {g.severity ? 'On duty — SOS active' : g.inGeofence ? 'On duty' : 'On duty — outside geofence'}
              </div>
            </div>
            <span className="small muted">{g.lat.toFixed(4)}, {g.lng.toFixed(4)}</span>
          </div>
        ))}
      </div>
      <p className="section-label">Recent incidents</p>
      <div>
        {data.incidents.map((i) => (
          <div className="list-item click" key={i.id} onClick={() => setIncident(i)}>
            <div className="tile" style={{ background: tint(SEVERITY[i.severity]), color: SEVERITY[i.severity] }}><AlertOctagon size={22} /></div>
            <div className="main"><div className="title">{i.title}</div><div className="sup">{i.guardName} · {fmtDateTime(i.createdAt)}</div></div>
            <Pill color={SEVERITY[i.severity]}>{titleCase(i.severity === 'SOS' ? 'SOS' : i.severity)}</Pill>
          </div>
        ))}
      </div>
      {incident && (
        <Sheet title="Incident report" onClose={() => setIncident(null)}>
          <Pill color={SEVERITY[incident.severity]}>{incident.severity}</Pill>
          <h3 style={{ margin: '12px 0 6px' }}>{incident.title}</h3>
          <p style={{ margin: '0 0 12px', lineHeight: 1.5 }}>{incident.description}</p>
          <KV k="Reported by" v={incident.guardName} /><KV k="Time" v={`${fmtDate(incident.createdAt)}, ${fmtTime(incident.createdAt)}`} />
          <KV k="Location" v={`${incident.lat.toFixed(4)}, ${incident.lng.toFixed(4)}`} />
        </Sheet>
      )}
    </div>
  )
}

const markerColor = (g) => (g.severity === 'sos' ? '#dc2626' : !g.inGeofence ? '#f59e0b' : g.clockedIn ? '#16a34a' : '#64748b')
const icon = (g) => L.divIcon({ className: '', html: `<div class="gk-marker ${g.severity === 'sos' ? 'sos' : ''}" style="background:${markerColor(g)}"></div>`, iconSize: [22, 22], iconAnchor: [11, 11] })

/** shared/guards/.../presentation/LiveMapScreen.kt, with Leaflet in place of osmdroid (same OSM tiles). */
export function LiveMap() {
  const { data } = useStore()
  const el = useRef(null)
  const map = useRef(null)
  const markers = useRef({})
  const live = liveGuards(data)

  useEffect(() => {
    map.current = L.map(el.current, { zoomControl: false, attributionControl: false }).setView([12.97, 77.62], 12)
    L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map.current)
    L.control.zoom({ position: 'topright' }).addTo(map.current)
    // Markers glide between live updates (CSS transition); switch that off while zooming.
    const box = el.current
    map.current.on('zoomstart', () => box.classList.add('zooming'))
    map.current.on('zoomend', () => setTimeout(() => box.classList.remove('zooming'), 50))
    const guards = liveGuards(data)
    if (guards.length) map.current.fitBounds(L.latLngBounds(guards.map((g) => [g.lat, g.lng])), { padding: [40, 40] })
    return () => { map.current.remove(); map.current = null; markers.current = {} }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Live updates only move markers; the camera stays where the user left it.
  useEffect(() => {
    const m = map.current
    if (!m) return
    const seen = new Set()
    live.forEach((g) => {
      seen.add(g.guardId)
      const existing = markers.current[g.guardId]
      if (existing) { existing.setLatLng([g.lat, g.lng]); existing.setIcon(icon(g)) }
      else {
        markers.current[g.guardId] = L.marker([g.lat, g.lng], { icon: icon(g) }).addTo(m)
          .bindPopup('')
      }
      const status = g.severity === 'sos' ? 'SOS — needs assistance' : !g.inGeofence ? 'On duty — outside geofence' : 'On duty'
      markers.current[g.guardId].setPopupContent(`<b>${g.guardName}</b><br/>${status}`)
    })
    Object.keys(markers.current).forEach((id) => { if (!seen.has(Number(id))) { markers.current[id].remove(); delete markers.current[id] } })
  })

  return (
    <div className="map-wrap">
      <div ref={el} style={{ position: 'absolute', inset: 0 }} />
      <div className="map-attrib">© <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">OpenStreetMap</a> contributors</div>
      <div className="map-legend">
        <span><i className="dot" style={{ background: '#16a34a' }} />On duty</span>
        <span><i className="dot" style={{ background: '#f59e0b' }} />Outside geofence</span>
        <span><i className="dot" style={{ background: '#dc2626' }} />SOS</span>
      </div>
    </div>
  )
}
