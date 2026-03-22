import { useState, useEffect, useRef } from 'react'
import { MagnifyingGlassIcon, XMarkIcon } from '@heroicons/react/24/outline'

export default function SearchInput({
  value       = '',
  onChange,
  onSearch,
  isLoading   = false,
  placeholder = 'Search…',
  className   = '',
}) {
  const inputRef = useRef(null)

  // ── Debounce ──────────────────────────────────────────────
  useEffect(() => {
    const t = setTimeout(() => {
      onSearch?.(value)
    }, 300)
    return () => clearTimeout(t)
  }, [value]) // eslint-disable-line react-hooks/exhaustive-deps

  // ── ⌘K / Ctrl+K global shortcut ──────────────────────────
  useEffect(() => {
    function handleKey(e) {
      if ((e.metaKey || e.ctrlKey) && e.key === 'k') {
        e.preventDefault()
        inputRef.current?.focus()
      }
    }
    window.addEventListener('keydown', handleKey)
    return () => window.removeEventListener('keydown', handleKey)
  }, [])

  function clear() {
    onChange?.({ target: { value: '' } })
    onSearch?.('')
    inputRef.current?.focus()
  }

  return (
    <div className={`relative flex items-center ${className}`}>
      {/* Left icon */}
      <MagnifyingGlassIcon
        className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none z-10"
      />

      {/* Input */}
      <input
        ref={inputRef}
        type="search"
        value={value}
        onChange={onChange}
        placeholder={placeholder}
        className="input pl-10 pr-10 w-full"
        aria-label={placeholder}
      />

      {/* Right — spinner OR clear OR ⌘K hint */}
      <div className="absolute right-3 top-1/2 -translate-y-1/2 flex items-center gap-1">
        {isLoading ? (
          <span className="w-4 h-4 rounded-full border-2 border-surface-200 border-t-brand-500 animate-spin" />
        ) : value ? (
          <button
            type="button"
            onClick={clear}
            className="text-surface-400 hover:text-surface-700 transition-colors"
            aria-label="Clear search"
          >
            <XMarkIcon className="w-4 h-4" />
          </button>
        ) : (
          <span className="hidden sm:flex items-center text-[10px] text-surface-300 bg-surface-100 px-1.5 py-0.5 rounded font-mono leading-none select-none">
            ⌘K
          </span>
        )}
      </div>
    </div>
  )
}
