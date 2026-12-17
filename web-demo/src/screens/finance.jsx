import { useState } from 'react'
import { ChevronLeft, ChevronRight, Receipt, TrendingDown, TrendingUp, Wallet, Plus } from 'lucide-react'
import { useStore, audit } from '../store'
import { figures, monthKey, payroll, shiftMonth } from '../data'
import { AttentionPanel, Card, Chips, Confirm, Dialog, Empty, Field, KV, ListItem, MetricStrip, OverviewHeader, SectionHeader, StatusPill, fmtDate, inr, inrShort, monthLabel, tint } from '../ui'
import { serviceIcon } from './overview'

export function MonthNav({ value, onChange }) {
  return (
    <div className="month-nav">
      <button className="icon-btn" aria-label="Previous month" onClick={() => onChange(shiftMonth(value, -1))}><ChevronLeft /></button>
      <b>{value}</b>
      <button className="icon-btn" aria-label="Next month" disabled={value >= monthKey()} style={{ opacity: value >= monthKey() ? 0.3 : 1 }} onClick={() => onChange(shiftMonth(value, 1))}><ChevronRight /></button>
    </div>
  )
}

/** shared/finance/.../presentation/FinanceTrendChart.kt: revenue vs expenses, 6 months. */
function TrendChart({ trend }) {
  const W = 340, H = 200, L = 52, B = 26, T = 10, R = 10
  const max = Math.max(...trend.flatMap((t) => [t.revenue, t.expenses])) * 1.08
  const step = max > 1.6e6 ? 4e5 : 2e5
  const ticks = Array.from({ length: Math.floor(max / step) + 1 }, (_, i) => i * step)
  const x = (i) => L + ((W - L - R) * i) / (trend.length - 1)
  const y = (v) => H - B - ((H - B - T) * v) / (ticks.at(-1) || 1)
  const path = (k) => trend.map((t, i) => `${i ? 'L' : 'M'}${x(i)},${y(t[k])}`).join(' ')
  return (
    <div className="chart">
      <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label="Monthly revenue and expenses">
        {ticks.map((v) => <g key={v}><line className="grid" x1={L} x2={W - R} y1={y(v)} y2={y(v)} /><text className="axis" x={L - 6} y={y(v) + 4} textAnchor="end">{v ? `₹${(v / 1e5).toFixed(1)}L` : '₹0'}</text></g>)}
        {trend.map((t, i) => <g key={t.month}><line className="grid" x1={x(i)} x2={x(i)} y1={T} y2={H - B} /><text className="axis" x={x(i)} y={H - 6} textAnchor="middle">{monthLabel(t.month)}</text></g>)}
        <path d={path('revenue')} fill="none" stroke="var(--primary)" strokeWidth="2.5" strokeLinejoin="round" />
        <path d={path('expenses')} fill="none" stroke="var(--error)" strokeWidth="2.5" strokeLinejoin="round" />
        {trend.map((t, i) => <g key={`d${i}`}><circle cx={x(i)} cy={y(t.revenue)} r="3" fill="var(--primary)" /><circle cx={x(i)} cy={y(t.expenses)} r="3" fill="var(--error)" /></g>)}
      </svg>
      <div className="legend"><span><i className="dot" style={{ background: 'var(--primary)', width: 12, height: 12 }} />Revenue</span><span><i className="dot" style={{ background: 'var(--error)', width: 12, height: 12 }} />Expenses</span></div>
    </div>
  )
}

/** shared/finance/.../presentation/EnhancedFinanceOverview.kt */
export function FinanceOverview({ go }) {
  const { data, toast } = useStore()
  const [month, setMonth] = useState(monthKey())
  const f = figures(data, month)
  const recent = [
    ...data.invoices.filter((i) => i.status === 'paid').map((i) => ({ id: `i${i.id}`, when: i.paidAt, title: `${i.clientName} · Invoice #${i.id}`, sub: i.service, amount: i.amount, inflow: true })),
    ...data.expenses.map((e) => ({ id: `e${e.id}`, when: e.date, title: e.description, sub: e.category, amount: e.amount, inflow: false })),
  ].sort((a, b) => b.when.localeCompare(a.when)).slice(0, 6)
  return (
    <div className="page-pad">
      <OverviewHeader title="Finance Overview" summary={`Cash position and profitability for ${month}`} onRefresh={() => toast('Finance refreshed')} />
      <MonthNav value={month} onChange={setMonth} />
      {f.pendingCount
        ? <AttentionPanel urgent title="Collection follow-up" message={`${f.pendingCount} invoice(s), ${inr(f.outstanding)} outstanding.`} action={go ? 'Open invoices' : undefined} onAction={() => go?.('invoices')} />
        : <AttentionPanel title="Collections are current" message="Every issued invoice has been paid." />}
      <MetricStrip items={[
        { label: 'Revenue', value: inr(f.revenue), caption: `For ${month}`, color: 'var(--green)' },
        { label: 'Expenses', value: inr(f.expenses), caption: 'Recorded costs', color: 'var(--red)' },
      ]} />
      <MetricStrip items={[
        { label: 'Net profit', value: inr(f.profit), caption: f.profit >= 0 ? 'Positive position' : 'Loss this month', color: f.profit >= 0 ? 'var(--green)' : 'var(--red)' },
        { label: 'Collected', value: inr(f.collected), caption: 'All-time receipts', color: 'var(--teal)' },
      ]} />
      <SectionHeader title="Monthly trend" />
      <TrendChart trend={f.trend} />
      <div>
        {[...f.trend].reverse().map((t) => (
          <ListItem key={t.month} icon={t.revenue >= t.expenses ? TrendingUp : TrendingDown} color={t.revenue >= t.expenses ? 'var(--green)' : 'var(--red)'} title={t.month}
            supporting={`${inrShort(t.revenue)} revenue · ${inrShort(t.expenses)} expenses`} trailing={inr(t.revenue - t.expenses)} />
        ))}
      </div>
      <SectionHeader title="Expense breakdown" />
      <Card>
        {f.breakdown.map((b) => (
          <div key={b.category} style={{ marginBottom: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 14 }}><span>{b.category}</span><b>{inr(b.amount)}</b></div>
            <div style={{ height: 6, background: 'var(--sc-high)', borderRadius: 3, marginTop: 4 }}><div style={{ height: '100%', width: `${(b.amount / f.expenses) * 100}%`, background: 'var(--primary)', borderRadius: 3 }} /></div>
          </div>
        ))}
      </Card>
      <SectionHeader title="Recent transactions" />
      <div>
        {recent.map((r) => <ListItem key={r.id} icon={r.inflow ? Wallet : Receipt} color={r.inflow ? 'var(--green)' : 'var(--red)'} title={r.title} supporting={`${r.sub} · ${fmtDate(r.when)}`}
          trailing={`${r.inflow ? '+' : '−'}${inr(r.amount)}`} trailingColor={r.inflow ? 'var(--green)' : 'var(--red)'} />)}
      </div>
    </div>
  )
}

/** shared/finance/.../presentation/FinanceScreens.kt → InvoicesRoute */
export function Invoices() {
  const { data, mutate, toast } = useStore()
  const [filter, setFilter] = useState('all')
  const [open, setOpen] = useState(null)
  const [ref, setRef] = useState('')
  const shown = data.invoices.filter((i) => filter === 'all' || i.status === filter).sort((a, b) => b.issuedAt.localeCompare(a.issuedAt))
  const inv = open && data.invoices.find((i) => i.id === open)
  const setStatus = (status) => {
    mutate((d) => {
      const i = d.invoices.find((x) => x.id === open)
      if (status === 'paid' && i.status !== 'paid') d.collectedExtra = (d.collectedExtra ?? 0) + i.amount
      if (status === 'pending' && i.status === 'paid') d.collectedExtra = (d.collectedExtra ?? 0) - i.amount
      Object.assign(i, { status, paidAt: status === 'paid' ? new Date().toISOString() : null, paymentRef: status === 'paid' ? (ref || `UTR${48210000 + i.id}`) : null })
      audit(d, 'finance', 'update_invoice', `invoice #${i.id}`, { status })
    })
    toast(`Invoice #${open} marked ${status}`)
    setOpen(null)
  }
  const pending = data.invoices.filter((i) => i.status === 'pending')
  return (
    <div className="page-pad">
      <OverviewHeader title="Invoices" summary={`${pending.length} pending · ${inr(pending.reduce((t, i) => t + i.amount, 0))} outstanding`} onRefresh={() => toast('Invoices refreshed')} />
      <Chips options={[['all', 'All'], ['pending', 'Pending'], ['paid', 'Paid']]} value={filter} onChange={setFilter} />
      {shown.map((i) => {
        const Icon = serviceIcon(i.service)
        return (
          <Card key={i.id} onClick={() => { setRef(''); setOpen(i.id) }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <div className="tile" style={{ background: tint('var(--primary)'), color: 'var(--primary)' }}><Icon size={20} /></div>
              <div style={{ flex: 1, minWidth: 0 }}><b>#{i.id} · {i.clientName}</b><div className="small muted">{i.service}</div></div>
              <StatusPill status={i.status} />
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 10, fontSize: 14 }}>
              <span className="muted">Issued {fmtDate(i.issuedAt)}</span><b style={{ color: 'var(--primary)' }}>{inr(i.amount)}</b>
            </div>
          </Card>
        )
      })}
      {!shown.length && <Empty message="No invoices in this view." />}
      {inv && (
        <Dialog title={`Invoice #${inv.id}`} onClose={() => setOpen(null)} actions={<>
          <button className="btn btn-text" onClick={() => setOpen(null)}>Close</button>
          {inv.status === 'pending' ? <button className="btn btn-text" onClick={() => setStatus('paid')}>Mark paid</button> : <button className="btn btn-text" onClick={() => setStatus('pending')}>Mark pending</button>}
        </>}>
          <KV k="Client" v={inv.clientName} /><KV k="Email" v={inv.clientEmail} /><KV k="Service" v={inv.service} /><KV k="Booking" v={`#${inv.queryId} · ${inv.guards} guard(s) · ${inv.duration}`} />
          <KV k="Amount" v={inr(inv.amount)} /><KV k="Issued" v={fmtDate(inv.issuedAt)} /><KV k="Status" v={<StatusPill status={inv.status} />} />
          {inv.paidAt && <><KV k="Paid" v={fmtDate(inv.paidAt)} /><KV k="Payment ref" v={inv.paymentRef} /></>}
          {inv.status === 'pending' && <div style={{ marginTop: 12 }}><Field label="Payment reference (UTR), optional" value={ref} onChange={setRef} placeholder="UTR…" /></div>}
        </Dialog>
      )}
    </div>
  )
}

const CATEGORIES = ['Uniforms', 'Equipment', 'Fuel & Transport', 'Training', 'Office & Admin', 'Compliance', 'Medical', 'Other']

/** FinanceScreens.kt → ExpensesRoute */
export function Expenses() {
  const { data, mutate, toast } = useStore()
  const [editing, setEditing] = useState(null)
  const [deleting, setDeleting] = useState(null)
  const total = data.expenses.reduce((t, e) => t + e.amount, 0)
  const sorted = [...data.expenses].sort((a, b) => b.date.localeCompare(a.date))
  return (
    <div className="page-pad">
      <OverviewHeader title="Expenses" summary={`${data.expenses.length} recorded · ${inr(total)} this month`} right={<button className="btn btn-primary btn-sm" onClick={() => setEditing('new')}><Plus size={16} />Add</button>} />
      <div>
        {sorted.map((e) => (
          <ListItem key={e.id} icon={Receipt} color="var(--red)" title={e.description} supporting={`${e.category} · ${fmtDate(e.date)}`} trailing={inr(e.amount)} trailingColor="var(--on-surface)" onClick={() => setEditing(e.id)} />
        ))}
      </div>
      {!sorted.length && <Empty message="No expenses recorded." />}
      {editing && <ExpenseEditor id={editing === 'new' ? null : editing} onClose={() => setEditing(null)} onDelete={(e) => { setEditing(null); setDeleting(e) }} />}
      {deleting && <Confirm title="Delete expense?" danger confirm="Delete" message={`"${deleting.description}" (${inr(deleting.amount)}) will be removed.`} onClose={() => setDeleting(null)}
        onConfirm={() => { mutate((d) => { d.expenses = d.expenses.filter((x) => x.id !== deleting.id); audit(d, 'finance', 'delete_expense', `expense #${deleting.id}`, { amount: String(deleting.amount) }) }); toast('Expense deleted') }} />}
    </div>
  )
}

function ExpenseEditor({ id, onClose, onDelete }) {
  const { data, mutate, toast } = useStore()
  const e = id ? data.expenses.find((x) => x.id === id) : null
  const [f, setF] = useState({ category: e?.category ?? 'Equipment', description: e?.description ?? '', amount: String(e?.amount ?? ''), date: e?.date ?? new Date().toISOString().slice(0, 10) })
  const set = (k) => (v) => setF((p) => ({ ...p, [k]: v }))
  const valid = f.description.trim() && Number(f.amount) > 0
  const save = () => {
    mutate((d) => {
      if (e) Object.assign(d.expenses.find((x) => x.id === id), { ...f, amount: Number(f.amount) })
      else { const nid = ++d.nextId; d.expenses.push({ id: nid, ...f, amount: Number(f.amount), addedBy: 'Neha Kapoor' }); audit(d, 'finance', 'create_expense', `expense #${nid}`, { category: f.category, amount: f.amount }) }
    })
    toast(e ? 'Expense updated' : 'Expense added')
    onClose()
  }
  return (
    <Dialog title={e ? 'Edit expense' : 'Add expense'} onClose={onClose} actions={<>
      {e && <button className="btn btn-text" style={{ color: 'var(--red)', marginRight: 'auto' }} onClick={() => onDelete(e)}>Delete</button>}
      <button className="btn btn-text" onClick={onClose}>Cancel</button><button className="btn btn-text" disabled={!valid} onClick={save}>Save</button>
    </>}>
      <Field label="Category" value={f.category} onChange={set('category')} options={CATEGORIES} />
      <Field label="Description" value={f.description} onChange={set('description')} />
      <div className="grid2"><Field label="Amount (₹)" value={f.amount} onChange={set('amount')} type="number" min="0" /><Field label="Date" value={f.date} onChange={set('date')} type="date" /></div>
    </Dialog>
  )
}

/** Payroll list shared by HR (finalize) and Finance (mark paid). */
export function PayrollScreen({ mode }) {
  const { data, mutate, toast } = useStore()
  const [month, setMonth] = useState(monthKey())
  const [confirm, setConfirm] = useState(null)
  const rows = payroll(data, month)
  const total = rows.reduce((t, r) => t + r.net, 0)
  const pending = rows.filter((r) => r.status === 'pending')
  const finalized = rows.filter((r) => r.status === 'finalized')
  const setStatus = (ids, status, label) => {
    mutate((d) => { ids.forEach((id) => { d.payrollStatus[id] = status }); audit(d, mode, status === 'finalized' ? 'finalize_payroll' : 'pay_payroll', `payroll ${month}`, { entries: String(ids.length) }) })
    toast(label)
  }
  return (
    <div className="page-pad">
      <OverviewHeader title="Payroll" summary={`${rows.length} guards · ${inr(total)} net for ${month}`} onRefresh={() => toast('Payroll refreshed')} />
      <MonthNav value={month} onChange={setMonth} />
      <MetricStrip items={[
        { label: 'Pending', value: pending.length, caption: 'Awaiting HR', color: 'var(--amber)' },
        { label: 'Finalized', value: finalized.length, caption: 'Ready to pay', color: 'var(--blue)' },
      ]} />
      {mode === 'hr' && pending.length > 0 && <button className="btn btn-primary btn-block" onClick={() => setConfirm({ title: 'Finalize payroll?', message: `Lock ${pending.length} pending entries for ${month} and send them to Finance for payment.`, run: () => setStatus(pending.map((r) => r.id), 'finalized', 'Payroll finalized') })}>Finalize {pending.length} pending</button>}
      {mode === 'finance' && finalized.length > 0 && <button className="btn btn-primary btn-block" onClick={() => setConfirm({ title: 'Pay all finalized?', message: `Mark ${finalized.length} finalized entries as paid (${inr(finalized.reduce((t, r) => t + r.net, 0))}).`, run: () => setStatus(finalized.map((r) => r.id), 'paid', 'Payroll marked paid') })}>Pay {finalized.length} finalized</button>}
      {rows.map((r) => (
        <Card key={r.id}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}><b style={{ flex: 1 }}>{r.guardName}</b><StatusPill status={r.status} /></div>
          <div className="small muted" style={{ marginTop: 6 }}>{r.hours} h{r.overtime ? ` + ${r.overtime} h overtime` : ''} · {inr(r.rate)}/h</div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 6 }}>
            <span className="small muted">Gross {inr(r.gross)} · Deductions {inr(r.deductions)}</span>
          </div>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 6 }}>
            <b style={{ fontSize: 17, color: 'var(--primary)' }}>{inr(r.net)}</b>
            {mode === 'finance' && r.status === 'finalized' && <button className="btn btn-outline btn-sm" onClick={() => setConfirm({ title: 'Mark as paid?', message: `${r.guardName} · ${inr(r.net)} for ${month}.`, run: () => setStatus([r.id], 'paid', 'Marked paid') })}>Mark paid</button>}
            {mode === 'hr' && r.status === 'pending' && <button className="btn btn-outline btn-sm" onClick={() => setStatus([r.id], 'finalized', `${r.guardName} finalized`)}>Finalize</button>}
          </div>
        </Card>
      ))}
      {confirm && <Confirm title={confirm.title} message={confirm.message} confirm="Confirm" onConfirm={confirm.run} onClose={() => setConfirm(null)} />}
    </div>
  )
}
