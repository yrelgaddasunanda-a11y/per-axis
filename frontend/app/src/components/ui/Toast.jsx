import { useState, useEffect, useCallback, useRef } from 'react'
import {
  CheckCircleIcon, XCircleIcon, ExclamationTriangleIcon,
  InformationCircleIcon, XMarkIcon,
} from '@heroicons/react/24/outline'

// ── Toast store (singleton publish/subscribe) ─────────────────
let _addToast = null
export function _registerToastAdder(fn) { _addToast = fn }

const COLORS = {
  success: { icon: CheckCircleIcon,          circle: 'bg-emerald-100', iconCls: 'text-emerald-600', bar: 'bg-emerald-500' },
  error:   { icon: XCircleIcon,              circle: 'bg-red-100',     iconCls: 'text-red-600',     bar: 'bg-red-500' },
  warning: { icon: ExclamationTriangleIcon,  circle: 'bg-amber-100',   iconCls: 'text-amber-600',   bar: 'bg-amber-500' },
  info:    { icon: InformationCircleIcon,    circle: 'bg-brand-100',   iconCls: 'text-brand-600',   bar: 'bg-brand-500' },
}

// ── Imperative API ────────────────────────────────────────────
function createToast(type, message, description, duration = 4000) {
  _addToast?.({ id: Date.now() + Math.random(), type, message, description, duration })
}

export const toast = {
  success: (msg, desc) => createToast('success', msg, desc),
  error:   (msg, desc) => createToast('error',   msg, desc),
  warning: (msg, desc) => createToast('warning', msg, desc),
  info:    (msg, desc) => createToast('info',    msg, desc),
}

// ── Individual toast item ─────────────────────────────────────
function ToastItem({ item, onRemove }) {
  const { type, message, description, duration } = item
  const cfg    = COLORS[type] ?? COLORS.info
  const Icon   = cfg.icon
  const [pct, setPct] = useState(100)
  const startRef = useRef(Date.now())

  // Progress bar — shrinks to 0 over `duration`
  useEffect(() => {
    const tick = setInterval(() => {
      const elapsed = Date.now() - startRef.current
      const remaining = Math.max(0, 100 - (elapsed / duration) * 100)
      setPct(remaining)
      if (remaining <= 0) clearInterval(tick)
    }, 50)
    return () => clearInterval(tick)
  }, [duration])

  // Auto-dismiss
  useEffect(() => {
    const t = setTimeout(() => onRemove(item.id), duration + 300)
    return () => clearTimeout(t)
  }, [item.id, duration, onRemove])

  return (
    <div
      role="alert"
      aria-live="assertive"
      className="relative flex gap-3 items-start bg-white shadow-modal rounded-2xl px-4 py-3.5 min-w-72 max-w-sm border border-surface-100 animate-slide-in-right overflow-hidden"
    >
      {/* Icon circle */}
      <div className={`w-8 h-8 rounded-full flex items-center justify-center flex-shrink-0 ${cfg.circle}`}>
        <Icon className={`w-4 h-4 ${cfg.iconCls}`} />
      </div>

      {/* Text */}
      <div className="flex-1 min-w-0 pt-0.5">
        <p className="text-sm font-semibold text-surface-900 leading-tight">{message}</p>
        {description && (
          <p className="text-xs text-surface-500 mt-0.5 leading-relaxed">{description}</p>
        )}
      </div>

      {/* Dismiss */}
      <button
        onClick={() => onRemove(item.id)}
        className="flex-shrink-0 p-0.5 text-surface-400 hover:text-surface-700 transition-colors mt-0.5"
        aria-label="Dismiss"
      >
        <XMarkIcon className="w-4 h-4" />
      </button>

      {/* Progress bar */}
      <div
        className={`absolute bottom-0 left-0 h-1 rounded-b-2xl transition-all ease-linear ${cfg.bar}`}
        style={{ width: `${pct}%`, transitionDuration: '50ms' }}
      />
    </div>
  )
}

// ── Container — add to App.jsx root ──────────────────────────
export function ToastContainer() {
  const [toasts, setToasts] = useState([])

  const addToast = useCallback((item) => {
    setToasts(prev => {
      // Max 3 visible
      const next = [...prev, item]
      return next.length > 3 ? next.slice(next.length - 3) : next
    })
  }, [])

  const removeToast = useCallback((id) => {
    setToasts(prev => prev.filter(t => t.id !== id))
  }, [])

  // Register adder on mount
  useEffect(() => {
    _registerToastAdder(addToast)
    return () => _registerToastAdder(null)
  }, [addToast])

  if (!toasts.length) return null

  return (
    <div
      className="fixed z-[9999] flex flex-col gap-2 sm:top-4 sm:right-4 sm:items-end bottom-4 left-4 right-4 sm:left-auto items-stretch pointer-events-none"
      aria-label="Notifications"
    >
      {toasts.map(item => (
        <div key={item.id} className="pointer-events-auto">
          <ToastItem item={item} onRemove={removeToast} />
        </div>
      ))}
    </div>
  )
}

export default toast
