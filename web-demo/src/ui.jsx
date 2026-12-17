import { useEffect } from 'react'
import { ChevronRight, Inbox, RefreshCw, X, AlertTriangle, CheckCircle2, Sun, Moon, MonitorSmartphone } from 'lucide-react'

// ── Formatting ────────────────────────────────────────────────────────────────────────────
const inrFmt = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 })
export const inr = (n) => inrFmt.format(n ?? 0)
export const inrShort = (n) => (n >= 1e5 ? `₹${(n / 1e5).toFixed(1)}L` : n >= 1e3 ? `₹${Math.round(n / 1e3)}K` : `₹${Math.round(n)}`)
export const fmtDate = (iso) => new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })
export const fmtShort = (iso) => new Date(iso).toLocaleDateString('en-IN', { day: '2-digit', month: 'short' })
export const fmtTime = (iso) => new Date(iso).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true })
export const fmtDateTime = (iso) => `${fmtDate(iso)}, ${fmtTime(iso)}`
export const fmtStamp = (iso) => { const d = new Date(iso); const p = (x) => String(x).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}` }
export const monthLabel = (key) => { const [y, m] = key.split('-').map(Number); return new Date(y, m - 1, 1).toLocaleDateString('en-IN', { month: 'short' }) }
export const daysUntil = (dateStr) => Math.ceil((new Date(dateStr) - new Date(new Date().toDateString())) / 86_400_000)
export const titleCase = (s) => s.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (c) => c.toUpperCase())
export const tint = (color, pct = 14) => `color-mix(in srgb, ${color} ${pct}%, transparent)`

export const STATUS_COLORS = {
  PENDING: 'var(--amber)', IN_PROGRESS: 'var(--blue)', RESOLVED: 'var(--green)', REJECTED: 'var(--red)',
  ACTIVE: 'var(--green)', INACTIVE: 'var(--slate)', ON_LEAVE: 'var(--amber)',
  pending: 'var(--amber)', approved: 'var(--green)', rejected: 'var(--red)', paid: 'var(--green)', finalized: 'var(--blue)',
  SCHEDULED: 'var(--blue)', COMPLETED: 'var(--green)', CANCELLED: 'var(--red)', MISSED: 'var(--red)',
}

// ── Building blocks ───────────────────────────────────────────────────────────────────────
export function Card({ children, onClick, className = '', style }) {
  return <div className={`card ${onClick ? 'click' : ''} ${className}`} onClick={onClick} style={style}>{children}</div>
}

export function OverviewHeader({ title, summary, onRefresh, right }) {
  return (
    <div className="ov-head">
      <div><h2>{title}</h2>{summary && <p>{summary}</p>}</div>
      {right}
      {onRefresh && <button className="icon-btn" aria-label="Refresh" onClick={onRefresh}><RefreshCw size={22} /></button>}
    </div>
  )
}

export function AttentionPanel({ title, message, urgent, action, onAction }) {
  const Icon = urgent ? AlertTriangle : CheckCircle2
  return (
    <div className={`attention ${urgent ? 'urgent' : ''}`}>
      <div className="t"><Icon size={26} />{title}</div>
      {message && <p>{message}</p>}
      {action && <button className="btn btn-primary" onClick={onAction}>{action}</button>}
    </div>
  )
}

// Long rupee amounts (₹1,00,73,937.00) shrink instead of wrapping mid-number in a half-width tile.
const metricSize = (v) => { const n = String(v).length; return typeof v === 'number' || n <= 12 ? undefined : n <= 14 ? 18 : 16 }

export function MetricStrip({ items }) {
  return (
    <div className="metrics">
      {items.map((m) => (
        <div className="metric" key={m.label}>
          <div className="l"><span className="dot" style={{ background: m.color }} />{m.label}</div>
          <div className="v" style={{ color: m.color, fontSize: metricSize(m.value) }}>{m.value}</div>
          {m.caption && <div className="c">{m.caption}</div>}
        </div>
      ))}
    </div>
  )
}

export function SectionHeader({ title, action, onAction }) {
  return (
    <div className="sec-head">
      <h3>{title}</h3>
      {action && <button className="btn btn-outline btn-sm" onClick={onAction}>{action}</button>}
    </div>
  )
}

export function ListItem({ icon: Icon, color = 'var(--primary)', title, supporting, trailing, trailingColor, onClick, chevron = !!onClick }) {
  return (
    <div className={`list-item ${onClick ? 'click' : ''}`} onClick={onClick}>
      {Icon && <div className="tile" style={{ background: tint(color), color }}><Icon size={22} /></div>}
      <div className="main">
        <div className="title">{title}</div>
        {supporting && <div className="sup">{supporting}</div>}
      </div>
      {trailing != null && <div className="trail" style={{ color: trailingColor }}>{trailing}</div>}
      {chevron && <ChevronRight size={18} className="muted" />}
    </div>
  )
}

export function StatusBreakdown({ items }) {
  const total = items.reduce((t, i) => t + i.count, 0) || 1
  return (
    <Card className="breakdown">
      <div className="bar">{items.filter((i) => i.count).map((i) => <span key={i.label} style={{ flex: i.count / total, background: i.color }} />)}</div>
      {items.map((i) => <div className="row" key={i.label}><span className="dot" style={{ background: i.color, width: 10, height: 10 }} />{i.label}<b>{i.count}</b></div>)}
    </Card>
  )
}

export function Pill({ children, color = 'var(--slate)' }) {
  return <span className="pill" style={{ color, background: tint(color, 16) }}>{children}</span>
}
export const StatusPill = ({ status }) => <Pill color={STATUS_COLORS[status]}>{titleCase(status)}</Pill>

export function Chips({ options, value, onChange }) {
  return (
    <div className="chips">
      {options.map((o) => {
        const [key, label] = Array.isArray(o) ? o : [o, o]
        return <button key={key} className={`chip ${value === key ? 'on' : ''}`} onClick={() => onChange(key)}>{label}</button>
      })}
    </div>
  )
}

export function Search({ value, onChange, placeholder, icon: Icon }) {
  return (
    <label className="search">
      {Icon && <Icon size={22} />}
      <input value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} />
    </label>
  )
}

export function Empty({ message = 'Nothing here yet.' }) {
  return <div className="empty"><div className="circle"><Inbox size={30} /></div>{message}</div>
}

export function Sheet({ title, onClose, children, head, bodyStyle }) {
  useEscape(onClose)
  return (
    <div className="sheet-wrap">
      <div className="scrim" onClick={onClose} />
      <div className="sheet" role="dialog" aria-label={title}>
        <div className="grab" />
        {head ?? (
          <div className="sheet-head">
            <h3>{title}</h3>
            <button className="icon-btn" aria-label="Close" onClick={onClose}><X size={20} /></button>
          </div>
        )}
        <div className="sheet-body" style={bodyStyle}>{children}</div>
      </div>
    </div>
  )
}

export function Dialog({ title, onClose, children, actions }) {
  useEscape(onClose)
  return (
    <div className="dialog-wrap">
      <div className="scrim" onClick={onClose} />
      <div className="dialog" role="dialog" aria-label={title}>
        <h3>{title}</h3>
        {children}
        <div className="actions">{actions}</div>
      </div>
    </div>
  )
}

export function Confirm({ title, message, confirm = 'Confirm', danger, onConfirm, onClose }) {
  return (
    <Dialog title={title} onClose={onClose} actions={<>
      <button className="btn btn-text" onClick={onClose}>Cancel</button>
      <button className={`btn btn-text`} style={danger ? { color: 'var(--red)' } : undefined} onClick={() => { onConfirm(); onClose() }}>{confirm}</button>
    </>}>
      <p className="muted" style={{ margin: 0, lineHeight: 1.5 }}>{message}</p>
    </Dialog>
  )
}

export function Field({ label, value, onChange, type = 'text', options, placeholder, ...rest }) {
  return (
    <div className="field">
      <label>{label}</label>
      {options ? (
        <select value={value} onChange={(e) => onChange(e.target.value)} {...rest}>
          {options.map((o) => { const [k, l] = Array.isArray(o) ? o : [o, o]; return <option key={k} value={k}>{l}</option> })}
        </select>
      ) : type === 'textarea' ? (
        <textarea value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} {...rest} />
      ) : (
        <input type={type} value={value} onChange={(e) => onChange(e.target.value)} placeholder={placeholder} {...rest} />
      )}
    </div>
  )
}

export function KV({ k, v }) { return <div className="kv"><span>{k}</span><b>{v}</b></div> }

export function ThemePicker({ mode, setMode }) {
  const opts = [['light', 'Light', Sun], ['system', 'Auto', MonitorSmartphone], ['dark', 'Dark', Moon]]
  return (
    <div className="segmented">
      {opts.map(([k, l, I]) => <button key={k} className={mode === k ? 'on' : ''} onClick={() => setMode(k)}><I size={16} />{l}</button>)}
    </div>
  )
}

function useEscape(onClose) {
  useEffect(() => {
    const h = (e) => e.key === 'Escape' && onClose?.()
    window.addEventListener('keydown', h)
    return () => window.removeEventListener('keydown', h)
  }, [onClose])
}

/** Renders the light markdown the Android chat widget supports: **bold**, *italic*, `code`, "- " bullets. */
export function Markdown({ text }) {
  const inline = (s) => s.split(/(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`)/g).map((p, i) =>
    p.startsWith('**') ? <b key={i}>{p.slice(2, -2)}</b> : p.startsWith('`') ? <code key={i}>{p.slice(1, -1)}</code> : p.startsWith('*') && p.length > 2 ? <i key={i}>{p.slice(1, -1)}</i> : p)
  const blocks = []
  text.split('\n').forEach((line) => {
    if (line.startsWith('- ')) {
      const last = blocks[blocks.length - 1]
      if (last?.type === 'ul') last.items.push(line.slice(2)); else blocks.push({ type: 'ul', items: [line.slice(2)] })
    } else if (line.trim()) blocks.push({ type: 'p', text: line })
  })
  return blocks.map((b, i) => b.type === 'ul' ? <ul key={i}>{b.items.map((t, j) => <li key={j}>{inline(t)}</li>)}</ul> : <p key={i}>{inline(b.text)}</p>)
}
