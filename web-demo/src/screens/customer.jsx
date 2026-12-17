import { useState } from 'react'
import { Check, CheckCircle2, Clock, KeyRound, LogOut, Minus, Pencil, Plus, User, XCircle, Loader } from 'lucide-react'
import { useStore } from '../store'
import { ADDONS, SERVICES } from '../data'
import { Card, Chips, Dialog, Empty, Field, KV, Sheet, StatusPill, STATUS_COLORS, ThemePicker, fmtDate, fmtDateTime, inr, tint, titleCase } from '../ui'
import { serviceIcon } from './overview'

/** CustomerScreens.kt → MyBookingsRoute */
export function MyBookings({ openBooking }) {
  const { data, toast } = useStore()
  const [filter, setFilter] = useState('ALL')
  const mine = data.queries.filter((q) => q.email === data.customer.email).sort((a, b) => b.submittedAt.localeCompare(a.submittedAt))
  const shown = mine.filter((q) => filter === 'ALL' || q.status === filter)
  return (
    <div className="page-pad">
      <div className="ov-head"><div><h2>My Bookings</h2><p>{mine.length} booking(s) · tap one for details</p></div></div>
      <Chips options={[['ALL', 'All'], ['PENDING', 'Pending'], ['IN_PROGRESS', 'In progress'], ['RESOLVED', 'Completed'], ['REJECTED', 'Rejected']]} value={filter} onChange={setFilter} />
      {shown.map((q) => {
        const Icon = serviceIcon(q.service)
        return (
          <Card key={q.id} onClick={() => openBooking(q.id)}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div className="tile" style={{ background: tint(STATUS_COLORS[q.status]), color: STATUS_COLORS[q.status] }}><Icon size={20} /></div>
              <div style={{ flex: 1, minWidth: 0 }}><b>{q.service}</b><div className="small muted">Reference #{q.id} · {fmtDate(q.submittedAt)}</div></div>
              <StatusPill status={q.status} />
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 10, fontSize: 14 }}>
              <span className="muted">{q.guards} guard(s) · {q.durationValue} {q.durationType}</span><b style={{ color: 'var(--primary)' }}>{inr(q.cost)}</b>
            </div>
          </Card>
        )
      })}
      {!shown.length && <Empty message="No bookings in this view." />}
      <button className="btn btn-outline btn-block" onClick={() => toast('Bookings refreshed')}>Refresh</button>
    </div>
  )
}

const STATUS_BANNER = {
  PENDING: [Clock, 'Awaiting review', 'Our operations team will confirm your request shortly.'],
  IN_PROGRESS: [Loader, 'Service in progress', 'Guards are assigned and on duty.'],
  RESOLVED: [CheckCircle2, 'Service completed', 'Thank you for choosing Garud Kavach.'],
  REJECTED: [XCircle, 'Request declined', 'We could not take this booking. Contact support for details.'],
}

/** feature/customer/.../presentation/BookingDetailSheet.kt */
export function BookingDetailSheet({ id, onClose }) {
  const { data, mutate, toast } = useStore()
  const q = data.queries.find((x) => x.id === id)
  if (!q) return null
  const [Icon, title, msg] = STATUS_BANNER[q.status]
  const color = STATUS_COLORS[q.status]
  const addons = ADDONS.filter((a) => q.addons[a.key]).map((a) => a.label)
  return (
    <Sheet title={`Booking #${q.id}`} onClose={onClose}>
      <div style={{ background: tint(color, 14), color, borderRadius: 16, padding: 14, display: 'flex', gap: 12, alignItems: 'center', marginBottom: 12 }}>
        <Icon size={26} /><div><b>{title}</b><div className="small" style={{ color: 'var(--on-surface)' }}>{msg}</div></div>
      </div>
      <KV k="Service" v={q.service} /><KV k="Guards" v={q.guards} /><KV k="Duration" v={`${q.durationValue} ${q.durationType}`} />
      <KV k="Add-ons" v={addons.join(', ') || 'None'} /><KV k="Submitted" v={fmtDateTime(q.submittedAt)} /><KV k="Estimated cost" v={inr(q.cost)} />
      <p className="small muted" style={{ lineHeight: 1.5 }}>{q.message}</p>
      <h4 style={{ margin: '14px 0 4px' }}>Assigned guards</h4>
      {q.assigned.map((g) => (
        <div className="list-item" key={g.id}>
          <div className="tile" style={{ borderRadius: '50%', background: 'var(--sc)', color: 'var(--muted)', width: 38, height: 38 }}><User size={18} /></div>
          <div className="main"><div className="title">{g.name}</div><div className="sup">{g.phone}</div></div>
        </div>
      ))}
      {!q.assigned.length && <p className="muted small">Guards will appear here once assigned.</p>}
      {q.status === 'PENDING' && <button className="btn btn-outline btn-block" style={{ color: 'var(--red)', marginTop: 14 }}
        onClick={() => { mutate((d) => { d.queries = d.queries.filter((x) => x.id !== id) }); toast(`Booking #${id} cancelled`); onClose() }}>Cancel request</button>}
    </Sheet>
  )
}

const UNITS = [['hours', 'Hours'], ['days', 'Days'], ['months', 'Months']]

/** CustomerScreens.kt → NewBookingRoute: BookingBasics → BookingAddOns → BookingReview. */
export function NewBooking({ onDone }) {
  const { data, mutate, toast } = useStore()
  const [step, setStep] = useState(1)
  const [f, setF] = useState({ service: 'Corporate Guards', guards: 2, durationType: 'months', durationValue: 1, message: '', addons: {} })
  const set = (k) => (v) => setF((p) => ({ ...p, [k]: v }))
  const svc = SERVICES.find((s) => s.name === f.service)
  const base = svc.rates[f.durationType] * f.guards * f.durationValue
  const extras = ADDONS.filter((a) => f.addons[a.key]).reduce((t, a) => t + a.price * f.guards, 0)
  const total = base + extras
  const confirm = () => {
    let newId
    mutate((d) => {
      newId = Math.max(...d.queries.map((x) => x.id)) + 1
      d.queries.push({
        id: newId, name: d.customer.name, email: d.customer.email, phone: d.customer.phone, service: f.service,
        message: f.message || `${f.service} at ${d.customer.company}.`, submittedAt: new Date().toISOString(), guards: f.guards,
        durationType: f.durationType, durationValue: f.durationValue, status: 'PENDING', cost: total,
        addons: Object.fromEntries(ADDONS.map((a) => [a.key, !!f.addons[a.key]])), assigned: [],
      })
      const n = { id: ++d.nextId, message: `Booking #${newId} received. Our team will contact you shortly.`, type: 'INFO', read: false, createdAt: new Date().toISOString() }
      d.notifications.customer.unshift(n)
      const ops = { ...n, id: ++d.nextId, message: `New booking #${newId} from ${d.customer.company} (${f.service})` }
      d.notifications.superadmin.unshift(ops); d.notifications.manager.unshift({ ...ops, id: ++d.nextId })
    })
    toast('Booking submitted! Switch to Manager to approve it.')
    onDone()
  }
  return (
    <div className="page-pad">
      <div>
        <div className="small muted" style={{ fontWeight: 600 }}>Step {step} of 3</div>
        <h2 style={{ margin: '2px 0 0', fontSize: 24 }}>{['Booking basics', 'Add-ons', 'Review request'][step - 1]}</h2>
        <div className="steps"><span style={{ width: `${(step / 3) * 100}%` }} /></div>
      </div>
      {step === 1 && <>
        <div>
          {SERVICES.map((s) => {
            const Icon = serviceIcon(s.name)
            return (
              <div key={s.name} className={`option ${f.service === s.name ? 'on' : ''}`} onClick={() => set('service')(s.name)}>
                <div className="tile" style={{ background: tint('var(--primary)'), color: 'var(--primary)' }}><Icon size={20} /></div>
                <div className="main"><div className="t">{s.name}</div><div className="s">{s.blurb}</div></div>
                {f.service === s.name && <CheckCircle2 size={22} color="var(--primary)" />}
              </div>
            )
          })}
        </div>
        <Card>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <b>Number of guards</b>
            <div className="stepper"><button aria-label="Fewer guards" onClick={() => set('guards')(Math.max(1, f.guards - 1))}><Minus size={16} /></button><b>{f.guards}</b><button aria-label="More guards" onClick={() => set('guards')(Math.min(50, f.guards + 1))}><Plus size={16} /></button></div>
          </div>
        </Card>
        <Card>
          <b>Duration</b>
          <div style={{ margin: '10px 0' }}><Chips options={UNITS} value={f.durationType} onChange={set('durationType')} /></div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span className="muted">How many {f.durationType}?</span>
            <div className="stepper"><button aria-label="Shorter" onClick={() => set('durationValue')(Math.max(1, f.durationValue - 1))}><Minus size={16} /></button><b>{f.durationValue}</b><button aria-label="Longer" onClick={() => set('durationValue')(Math.min(365, f.durationValue + 1))}><Plus size={16} /></button></div>
          </div>
        </Card>
        <Field label="Site and requirements (optional)" type="textarea" value={f.message} onChange={set('message')} placeholder="e.g. Main gate and basement parking, 24x7" />
      </>}
      {step === 2 && <div>
        {ADDONS.map((a) => {
          const on = !!f.addons[a.key]
          return (
            <div key={a.key} className={`option ${on ? 'on' : ''}`} onClick={() => setF((p) => ({ ...p, addons: { ...p.addons, [a.key]: !on } }))}>
              <div className="main"><div className="t">{a.label}</div><div className="s">{inr(a.price)} per guard</div></div>
              <div style={{ width: 24, height: 24, borderRadius: 6, border: `2px solid ${on ? 'var(--primary)' : 'var(--outline)'}`, background: on ? 'var(--primary)' : 'none', display: 'grid', placeItems: 'center', color: '#fff' }}>{on && <Check size={16} />}</div>
            </div>
          )
        })}
      </div>}
      {step === 3 && <Card>
        <KV k="Service" v={f.service} /><KV k="Guards" v={f.guards} /><KV k="Duration" v={`${f.durationValue} ${f.durationType}`} />
        <KV k="Add-ons" v={ADDONS.filter((a) => f.addons[a.key]).map((a) => a.label).join(', ') || 'None'} />
        <KV k="Contact" v={`${data.customer.name} · ${data.customer.phone}`} />
        <KV k="Service cost" v={inr(base)} /><KV k="Add-ons" v={inr(extras)} />
      </Card>}
      <Card><div className="total"><span>Estimated total</span><b>{inr(total)}</b></div></Card>
      <div className="row-actions">
        {step > 1 && <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => setStep(step - 1)}>Back</button>}
        {step < 3 ? <button className="btn btn-primary" style={{ flex: 2 }} onClick={() => setStep(step + 1)}>Continue</button>
          : <button className="btn btn-primary" style={{ flex: 2 }} onClick={confirm}>Confirm booking</button>}
      </div>
    </div>
  )
}

/** CustomerScreens.kt → CustomerProfileRoute */
export function CustomerProfile({ themeMode, setThemeMode, onLogout }) {
  const { data, mutate, toast } = useStore()
  const [editing, setEditing] = useState(false)
  const [pw, setPw] = useState(false)
  const c = data.customer
  return (
    <div className="page-pad">
      <div style={{ textAlign: 'center' }}>
        <div className="avatar" style={{ width: 84, height: 84, margin: '8px auto 10px' }}><User size={40} /></div>
        <h2 style={{ margin: 0, fontSize: 22 }}>{c.name}</h2>
        <div className="muted">{c.company}</div>
      </div>
      <Card><KV k="Email" v={c.email} /><KV k="Phone" v={c.phone} /><KV k="Company" v={c.company} /><KV k="Address" v={c.address} /></Card>
      <div className="row-actions">
        <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => setEditing(true)}><Pencil size={16} />Edit profile</button>
        <button className="btn btn-outline" style={{ flex: 1 }} onClick={() => setPw(true)}><KeyRound size={16} />Password</button>
      </div>
      <Card><b>Appearance</b><ThemePicker mode={themeMode} setMode={setThemeMode} /></Card>
      <button className="btn btn-outline btn-block" style={{ color: 'var(--red)' }} onClick={onLogout}><LogOut size={18} />Log out</button>
      {editing && <ProfileEditor onClose={() => setEditing(false)} />}
      {pw && <PasswordDialog onClose={() => setPw(false)} />}
    </div>
  )
}

function ProfileEditor({ onClose }) {
    const { data, mutate, toast } = useStore()
    const c = data.customer
    const [f, setF] = useState({ ...c })
    const set = (k) => (v) => setF((p) => ({ ...p, [k]: v }))
    return (
      <Dialog title="Edit profile" onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button>
        <button className="btn btn-text" disabled={!f.name.trim()} onClick={() => { mutate((d) => { Object.assign(d.customer, f, { email: c.email }) }); toast('Profile updated'); onClose() }}>Save</button></>}>
        <Field label="Name" value={f.name} onChange={set('name')} /><Field label="Phone" value={f.phone} onChange={set('phone')} />
        <Field label="Company" value={f.company} onChange={set('company')} /><Field label="Address" type="textarea" value={f.address} onChange={set('address')} />
      </Dialog>
    )
  }
function PasswordDialog({ onClose }) {
    const { toast } = useStore()
    const [a, setA] = useState(''); const [b, setB] = useState(''); const [cc, setC] = useState('')
    const ok = a && b.length >= 8 && b === cc
    return (
      <Dialog title="Change password" onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button>
        <button className="btn btn-text" disabled={!ok} onClick={() => { toast('Password changed (demo, nothing was saved)'); onClose() }}>Update</button></>}>
        <Field label="Current password" type="password" value={a} onChange={setA} />
        <Field label="New password (min 8 characters)" type="password" value={b} onChange={setB} />
        <Field label="Confirm new password" type="password" value={cc} onChange={setC} />
        {cc && b !== cc && <p className="small" style={{ color: 'var(--red)', margin: 0 }}>Passwords don’t match.</p>}
      </Dialog>
    )
}

export { titleCase }
