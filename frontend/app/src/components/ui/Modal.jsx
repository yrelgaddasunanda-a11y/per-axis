import { useEffect, useRef } from 'react'
import ReactDOM from 'react-dom'
import { XMarkIcon } from '@heroicons/react/24/outline'

const SIZE_MAP = {
  sm:  'max-w-sm',   // 384px
  md:  'max-w-lg',   // 512px
  lg:  'max-w-2xl',  // 640px
  xl:  'max-w-3xl',  // 768px
}

export default function Modal({
  isOpen,
  onClose,
  title,
  children,
  size = 'md',
}) {
  const panelRef  = useRef(null)
  const maxW      = SIZE_MAP[size] ?? SIZE_MAP.md

  // ── Close on Escape ───────────────────────────────────────
  useEffect(() => {
    if (!isOpen) return
    function handleKey(e) {
      if (e.key === 'Escape') onClose?.()
    }
    window.addEventListener('keydown', handleKey)
    return () => window.removeEventListener('keydown', handleKey)
  }, [isOpen, onClose])

  // ── Focus trap ────────────────────────────────────────────
  useEffect(() => {
    if (!isOpen || !panelRef.current) return
    const focusable = panelRef.current.querySelectorAll(
      'button, input, textarea, select, a[href], [tabindex]:not([tabindex="-1"])'
    )
    const first = focusable[0]
    const last  = focusable[focusable.length - 1]

    // Focus first element
    first?.focus()

    function handleTab(e) {
      if (e.key !== 'Tab') return
      if (e.shiftKey) {
        if (document.activeElement === first) {
          e.preventDefault(); last?.focus()
        }
      } else {
        if (document.activeElement === last) {
          e.preventDefault(); first?.focus()
        }
      }
    }
    window.addEventListener('keydown', handleTab)
    return () => window.removeEventListener('keydown', handleTab)
  }, [isOpen])

  // ── Body scroll lock ──────────────────────────────────────
  useEffect(() => {
    if (isOpen) {
      document.body.style.overflow = 'hidden'
    } else {
      document.body.style.overflow = ''
    }
    return () => { document.body.style.overflow = '' }
  }, [isOpen])

  if (!isOpen) return null

  return ReactDOM.createPortal(
    <div
      className="fixed inset-0 bg-surface-900/60 backdrop-blur-sm z-50 flex items-center justify-center p-4 animate-fade-in"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      {/* Panel — stopPropagation prevents backdrop click closing when clicking inside */}
      <div
        ref={panelRef}
        className={`card shadow-modal animate-scale-in w-full ${maxW} flex flex-col max-h-[90vh]`}
        onClick={e => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-surface-100 flex-shrink-0">
          <h2 className="section-title">{title}</h2>
          <button
            onClick={onClose}
            className="btn-icon"
            aria-label="Close modal"
          >
            <XMarkIcon className="w-5 h-5 text-surface-400" />
          </button>
        </div>

        {/* Body */}
        <div className="px-6 py-4 overflow-y-auto flex-1">
          {children}
        </div>
      </div>
    </div>,
    document.body
  )
}
