import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react'
import { seed, syncAssignments } from './data'

const StoreContext = createContext(null)

/**
 * The whole demo lives in one in-memory object, like DemoStore on Android.
 * `mutate(fn)` hands `fn` a deep copy to edit, then publishes it.
 */
export function StoreProvider({ children }) {
  const [data, setData] = useState(seed)
  const [toastMsg, setToastMsg] = useState(null)
  const toastTimer = useRef(null)

  const mutate = useCallback((fn) => {
    setData((prev) => {
      const draft = structuredClone(prev)
      fn(draft)
      syncAssignments(draft)
      return draft
    })
  }, [])

  const toast = useCallback((msg) => {
    clearTimeout(toastTimer.current)
    setToastMsg(msg)
    toastTimer.current = setTimeout(() => setToastMsg(null), 2600)
  }, [])

  const reset = useCallback(() => setData(seed()), [])

  // Live-tracking clock: guards move every 3 s, as AdminSocketClient.runDemo does on Android.
  useEffect(() => {
    const id = setInterval(() => setData((prev) => ({ ...prev, tick: prev.tick + 1 })), 3000)
    return () => clearInterval(id)
  }, [])

  const value = useMemo(() => ({ data, mutate, toast, toastMsg, reset }), [data, mutate, toast, toastMsg, reset])
  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>
}

export const useStore = () => useContext(StoreContext)

/** Adds an audit-log row for an action taken in the demo, so the Audit Log screen reflects it. */
export function audit(d, role, action, target, details = {}) {
  const actor = { superadmin: d.staff.find((s) => s.id === 9001), manager: d.staff.find((s) => s.id === 9002), hr: d.staff.find((s) => s.id === 9003), finance: d.staff.find((s) => s.id === 9004) }[role]
  d.auditLogs.unshift({
    id: ++d.nextId, userName: actor?.name ?? 'Demo user', userEmail: actor?.email ?? '', action, target, details, createdAt: new Date().toISOString(),
  })
}
