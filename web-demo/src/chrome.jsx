import { useEffect, useRef, useState } from 'react'
import { AlertTriangle, Bell, CheckCircle2, ChevronDown, Info, LogOut, Menu, MessageSquarePlus, Send, Sparkles, User, XCircle } from 'lucide-react'
import { useStore } from './store'
import { ROLES, chatReply } from './data'
import { Empty, Markdown, Sheet, ThemePicker, fmtStamp, tint } from './ui'

const asset = (p) => `${import.meta.env.BASE_URL}${p}`
export const LOGO = asset('logo.png')

/** The navy strip RootNavGraph.kt shows above every demo session. */
export function DemoBanner({ role, onSwitch, onExit }) {
  const [open, setOpen] = useState(false)
  return (
    <div className="demo-banner">
      <span className="demo-tag">DEMO</span>
      <button className="who" onClick={() => setOpen(!open)} aria-haspopup="menu">Viewing as <b>{ROLES[role].label}</b><ChevronDown size={16} /></button>
      <button className="exit" onClick={onExit}>Exit demo</button>
      {open && <>
        <div style={{ position: 'fixed', inset: 0, zIndex: 55 }} onClick={() => setOpen(false)} />
        <div className="menu" style={{ top: 40, left: 60 }} role="menu">
          {Object.entries(ROLES).map(([k, r]) => <button key={k} className={k === role ? 'on' : ''} onClick={() => { setOpen(false); onSwitch(k) }}>{r.label}</button>)}
        </div>
      </>}
    </div>
  )
}

export function TopBar({ title, onMenu, role, onNotifications, onLogout }) {
  const { data } = useStore()
  const unread = data.notifications[role].filter((n) => !n.read).length
  return (
    <div className="topbar">
      {onMenu && <button className="icon-btn" aria-label="Open menu" onClick={onMenu}><Menu size={24} /></button>}
      <h1 style={{ marginLeft: onMenu ? 6 : 12 }}>{title}</h1>
      <button className="icon-btn" aria-label="Notifications" onClick={onNotifications}><Bell size={24} fill="currentColor" />{unread > 0 && <span className="badge">{Math.min(unread, 99)}</span>}</button>
      {onLogout && <button className="icon-btn" aria-label="Log out" onClick={onLogout}><LogOut size={22} /></button>}
    </div>
  )
}

/** GkDrawerScaffold: logo, role title, nav items, Appearance picker, Log out. */
export function Drawer({ role, items, current, onPick, onClose, themeMode, setThemeMode, onLogout }) {
  return (
    <>
      <div className="scrim" onClick={onClose} />
      <aside className="drawer" aria-label="Navigation">
        <img className="logo" src={LOGO} alt="Garud Kavach" />
        <h2>{ROLES[role].title}</h2>
        <nav>
          {items.map(({ key, label, icon: Icon }) => (
            <button key={key} className={current === key ? 'on' : ''} onClick={() => { onPick(key); onClose() }}><Icon size={22} />{label}</button>
          ))}
        </nav>
        <hr />
        <div className="appearance">Appearance<ThemePicker mode={themeMode} setMode={setThemeMode} /></div>
        <nav style={{ marginTop: 12, paddingBottom: 16 }}><button className="logout" onClick={onLogout}><LogOut size={22} />Log out</button></nav>
      </aside>
    </>
  )
}

export function BottomNav({ items, current, onPick }) {
  return (
    <nav className="bottom-nav">
      {items.map(({ key, label, icon: Icon }) => (
        <button key={key} className={current === key ? 'on' : ''} onClick={() => onPick(key)}><span className="ind"><Icon size={22} /></span>{label}</button>
      ))}
    </nav>
  )
}

const NOTE_ICON = { SOS: [AlertTriangle, 'var(--red)'], ERROR: [XCircle, 'var(--red)'], WARNING: [AlertTriangle, 'var(--amber)'], SUCCESS: [CheckCircle2, 'var(--green)'], INFO: [Info, 'var(--blue)'] }

/** core/notifications/.../NotificationBellWidget.kt */
export function NotificationSheet({ role, onClose }) {
  const { data, mutate } = useStore()
  const list = data.notifications[role]
  const markAll = () => mutate((d) => d.notifications[role].forEach((n) => { n.read = true }))
  return (
    <Sheet title="Notifications" onClose={onClose} head={
      <div className="sheet-head"><h3>Notifications</h3>{list.some((n) => !n.read) && <button className="btn btn-text btn-sm" onClick={markAll}>Mark all read</button>}</div>
    }>
      {list.map((n) => {
        const [Icon, color] = NOTE_ICON[n.type] ?? NOTE_ICON.INFO
        return (
          <div key={n.id} className="list-item click" onClick={() => mutate((d) => { d.notifications[role].find((x) => x.id === n.id).read = true })}>
            <div className="tile" style={{ borderRadius: '50%', background: tint(color, 15), color }}><Icon size={20} /></div>
            <div className="main">
              <div style={{ fontWeight: n.read ? 400 : 700, fontSize: 14.5, lineHeight: 1.4 }}>{n.message}</div>
              <div className="sup">{fmtStamp(n.createdAt)}</div>
            </div>
            {!n.read && <span className="dot" style={{ background: 'var(--primary)' }} />}
          </div>
        )
      })}
      {!list.length && <Empty message="You're all caught up." />}
    </Sheet>
  )
}

const QUICK = ['Start a new booking', 'What are your rates?', 'Request a callback']

/** shared/chat/.../presentation/ChatWidget.kt: FAB + assistant sheet with canned demo replies. */
export function ChatSheet({ onClose, onStartBooking, messages, setMessages }) {
  const [text, setText] = useState('')
  const [typing, setTyping] = useState(false)
  const body = useRef(null)
  useEffect(() => { body.current?.scrollTo({ top: body.current.scrollHeight, behavior: 'smooth' }) }, [messages, typing])
  const send = (raw) => {
    const t = raw.trim()
    if (!t || typing) return
    if (t === 'Start a new booking' && onStartBooking) { onStartBooking(); onClose(); return }
    setMessages((m) => [...m, { me: true, text: t, at: new Date().toISOString() }])
    setText('')
    setTyping(true)
    setTimeout(() => {
      const reply = t === 'Request a callback' ? 'Done! ✅ A member of our team will call you within **2 business hours**.' : chatReply(t)
      setMessages((m) => [...m, { me: false, text: reply, at: new Date().toISOString() }])
      setTyping(false)
    }, 900)
  }
  return (
    <Sheet title="Assistant" onClose={onClose} bodyStyle={{ padding: 0, display: 'flex', flexDirection: 'column', overflow: 'hidden', flex: 1 }} head={
      <div className="chat-head">
        <div className="avatar"><Sparkles size={22} /></div>
        <div style={{ flex: 1 }}><div className="name">Garud Kavach Assistant</div><div className="online"><span className="dot" style={{ background: 'var(--green)' }} />Online now</div></div>
        <button className="icon-btn" aria-label="New chat" onClick={() => setMessages([])}><MessageSquarePlus size={22} /></button>
      </div>
    }>
      <div className="chat-body" ref={body}>
        {!messages.length && <div className="empty" style={{ padding: '30px 10px' }}><div className="avatar" style={{ margin: '0 auto 12px', width: 64, height: 64 }}><Sparkles size={30} /></div><b style={{ color: 'var(--on-surface)' }}>Hi! How can I help you today?</b><div className="quick" style={{ justifyContent: 'center', marginTop: 12 }}>{QUICK.map((q) => <button key={q} onClick={() => send(q)}>{q}</button>)}</div></div>}
        {messages.map((m, i) => (
          <div key={i} className={`msg ${m.me ? 'me' : ''}`}>
            <div className="avatar sm">{m.me ? <User size={16} /> : <Sparkles size={16} />}</div>
            <div>
              <div className="bubble">{m.me ? m.text : <Markdown text={m.text} />}</div>
              {!m.me && i === messages.length - 1 && <div className="quick">{QUICK.map((q) => <button key={q} onClick={() => send(q)}>{q}</button>)}</div>}
              <div className="msg-time">{new Date(m.at).toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true })}</div>
            </div>
          </div>
        ))}
        {typing && <div className="msg"><div className="avatar sm"><Sparkles size={16} /></div><div className="bubble typing"><i /><i /><i /></div></div>}
      </div>
      <form className="chat-input" onSubmit={(e) => { e.preventDefault(); send(text) }}>
        <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Ask me anything…" aria-label="Message" />
        <button className="send" type="submit" disabled={!text.trim() || typing} aria-label="Send"><Send size={20} /></button>
      </form>
    </Sheet>
  )
}
