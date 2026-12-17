import { useState } from 'react'
import { Pencil, PlusCircle, Search as SearchIcon, Trash2, User, UserPlus, ShieldCheck } from 'lucide-react'
import { useStore, audit } from '../store'
import { Card, Chips, Confirm, Dialog, Empty, Field, KV, Pill, Search, Sheet, fmtDateTime, tint, titleCase } from '../ui'

const ROLE_LABEL = { superadmin: 'Super Admin', manager: 'Manager', hr: 'HR', finance: 'Finance' }
const ROLE_COLOR = { superadmin: 'var(--primary)', manager: 'var(--blue)', hr: 'var(--violet)', finance: 'var(--teal)' }

/** feature/superadmin/.../staff/StaffManagement.kt */
export function StaffManagement() {
  const { data, mutate, toast } = useStore()
  const [filter, setFilter] = useState('all')
  const [editing, setEditing] = useState(null) // 'new' | id
  const [deleting, setDeleting] = useState(null)
  const shown = data.staff.filter((s) => filter === 'all' || s.role === filter)
  return (
    <div className="page-pad">
      <div className="ov-head"><div><h2>Staff Management</h2><p>{data.staff.length} office accounts</p></div>
        <button className="btn btn-primary" onClick={() => setEditing('new')}>Add</button></div>
      <Chips options={[['all', 'All'], ...Object.entries(ROLE_LABEL)]} value={filter} onChange={setFilter} />
      <div>
        {shown.map((s) => (
          <div className="list-item click" key={s.id} onClick={() => setEditing(s.id)}>
            <div className="tile" style={{ borderRadius: '50%', background: 'var(--sc)', color: 'var(--muted)' }}><User size={22} /></div>
            <div className="main">
              <div className="title">{s.name}</div>
              <div className="sup">{s.email}</div>
              <div style={{ marginTop: 4 }}><Pill color={ROLE_COLOR[s.role]}>{ROLE_LABEL[s.role]}</Pill></div>
            </div>
            {s.id !== 9001 && <button className="btn btn-text btn-sm" style={{ color: 'var(--red)' }} onClick={(e) => { e.stopPropagation(); setDeleting(s) }}>Delete</button>}
          </div>
        ))}
      </div>
      {!shown.length && <Empty message="No staff with this role." />}
      {editing && <StaffEditor id={editing === 'new' ? null : editing} onClose={() => setEditing(null)} />}
      {deleting && <Confirm title="Delete staff account?" danger confirm="Delete" message={`${deleting.name} will lose access to Garud Kavach.`} onClose={() => setDeleting(null)}
        onConfirm={() => { mutate((d) => { d.staff = d.staff.filter((x) => x.id !== deleting.id); audit(d, 'superadmin', 'delete_staff', `user #${deleting.id}`, { name: deleting.name }) }); toast('Staff account deleted') }} />}
    </div>
  )
}

function StaffEditor({ id, onClose }) {
  const { data, mutate, toast } = useStore()
  const s = id ? data.staff.find((x) => x.id === id) : null
  const [name, setName] = useState(s?.name ?? '')
  const [email, setEmail] = useState(s?.email ?? '')
  const [role, setRole] = useState(s?.role ?? 'manager')
  const [password, setPassword] = useState('')
  const valid = name.trim() && /\S+@\S+\.\S+/.test(email) && (s || password.length >= 8)
  const save = () => {
    mutate((d) => {
      if (s) { Object.assign(d.staff.find((x) => x.id === id), { name, email, role }); audit(d, 'superadmin', 'update_staff', `user #${id}`, { name, role }) }
      else { const nid = Math.max(...d.staff.map((x) => x.id)) + 1; d.staff.push({ id: nid, name, email, role, createdAt: new Date().toISOString() }); audit(d, 'superadmin', 'create_staff', `user #${nid}`, { name, role }) }
    })
    toast(s ? 'Staff account updated' : 'Staff account created')
    onClose()
  }
  return (
    <Dialog title={s ? 'Edit staff' : 'Add staff'} onClose={onClose} actions={<><button className="btn btn-text" onClick={onClose}>Cancel</button><button className="btn btn-text" disabled={!valid} onClick={save}>Save</button></>}>
      <Field label="Full name" value={name} onChange={setName} />
      <Field label="Email" value={email} onChange={setEmail} type="email" />
      <Field label="Role" value={role} onChange={setRole} options={Object.entries(ROLE_LABEL)} disabled={s?.id === 9001} />
      {!s && <Field label="Temporary password (min 8 characters)" value={password} onChange={setPassword} type="password" />}
    </Dialog>
  )
}

const ACTION_ICON = (a) => (a.startsWith('assign') ? [UserPlus, 'var(--violet)'] : a.startsWith('create') ? [PlusCircle, 'var(--green)'] : a.startsWith('delete') ? [Trash2, 'var(--red)'] : a.startsWith('clear') ? [ShieldCheck, 'var(--teal)'] : [Pencil, 'var(--blue)'])

/** shared/audit/AuditLogScreen.kt */
export function AuditLog() {
  const { data } = useStore()
  const [text, setText] = useState('')
  const [open, setOpen] = useState(null)
  const shown = data.auditLogs.filter((l) => `${l.action} ${l.target} ${l.userName} ${l.userEmail}`.toLowerCase().includes(text.toLowerCase().replace(/ /g, '_')) || `${l.target} ${l.userName}`.toLowerCase().includes(text.toLowerCase()))
  return (
    <div className="page-pad">
      <div className="ov-head"><div><h2>Audit Log</h2></div></div>
      <Search icon={SearchIcon} value={text} onChange={setText} placeholder="Search actions, targets or users" />
      {shown.map((l) => {
        const [Icon, color] = ACTION_ICON(l.action)
        return (
          <Card key={l.id} onClick={() => setOpen(l)} style={{ padding: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <div className="tile" style={{ borderRadius: '50%', background: tint(color, 16), color }}><Icon size={20} /></div>
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ fontWeight: 700 }}>{titleCase(l.action)}</div>
                <div className="small muted">{l.target}</div>
                <div className="small" style={{ fontWeight: 600 }}>{l.userName} · {fmtDateTime(l.createdAt)}</div>
              </div>
            </div>
          </Card>
        )
      })}
      {!shown.length && <Empty message="No audit entries match your search." />}
      {open && (
        <Sheet title={titleCase(open.action)} onClose={() => setOpen(null)}>
          <KV k="Target" v={open.target} /><KV k="User" v={open.userName} /><KV k="Email" v={open.userEmail} /><KV k="When" v={fmtDateTime(open.createdAt)} />
          <h4 style={{ margin: '16px 0 4px' }}>Details</h4>
          {Object.entries(open.details).map(([k, v]) => <KV key={k} k={titleCase(k)} v={v} />)}
          {!Object.keys(open.details).length && <p className="muted small">No extra details recorded.</p>}
        </Sheet>
      )}
    </div>
  )
}
