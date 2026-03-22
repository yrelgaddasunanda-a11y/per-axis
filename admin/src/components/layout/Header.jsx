import { useState } from 'react'
import { useLocation } from 'react-router-dom'
import { useAuth } from '../../contexts/AuthContext'
import {
  Bars3Icon, MagnifyingGlassIcon, BellIcon,
  ChevronDownIcon, PlusCircleIcon,
  ArrowRightOnRectangleIcon, UserCircleIcon,
} from '@heroicons/react/24/outline'

// ── Page title / breadcrumb map ───────────────────────────────
const PAGE_META = {
  '/':              { title: 'Dashboard',      parent: null },
  '/analytics':     { title: 'Analytics',      parent: 'Dashboard' },
  '/products':      { title: 'Products',       parent: null },
  '/orders':        { title: 'Orders',         parent: null },
  '/inventory':     { title: 'Inventory',      parent: null },
  '/coupons':       { title: 'Coupons',        parent: null },
  '/users':         { title: 'Users',          parent: null },
  '/support':       { title: 'Support',        parent: null },
  '/notifications': { title: 'Notifications',  parent: null },
  '/broadcasts':    { title: 'Broadcasts',     parent: 'Marketing' },
  '/ai':            { title: 'AI Management',  parent: 'System' },
  '/system':        { title: 'Health',         parent: 'System' },
  '/settings':      { title: 'Settings',       parent: 'System' },
}

function getPageMeta(pathname) {
  const key = Object.keys(PAGE_META)
    .filter(k => k !== '/')
    .find(k => pathname.startsWith(k))
  return PAGE_META[key ?? (pathname === '/' ? '/' : null)] ?? { title: 'Admin', parent: null }
}

// ── Quick-create dropdown items ───────────────────────────────
const QUICK_CREATE = [
  { label: 'New Product',      href: '/products/new' },
  { label: 'New Coupon',       href: '/coupons/new' },
  { label: 'Send Broadcast',   href: '/broadcasts/new' },
]

export default function Header({ onMobileMenuToggle, unreadCount = 0 }) {
  const { user, logout }      = useAuth()
  const location              = useLocation()
  const [profileOpen, setProfileOpen] = useState(false)
  const [quickOpen, setQuickOpen]     = useState(false)

  const meta        = getPageMeta(location.pathname)
  const initials    = `${user?.firstName?.[0] ?? ''}${user?.lastName?.[0] ?? ''}` || 'A'
  const displayName = `${user?.firstName ?? ''} ${user?.lastName ?? ''}`.trim() || 'Admin'

  return (
    <header className="h-16 bg-surface-900/80 backdrop-blur-md border-b border-surface-700/50 flex items-center px-6 gap-4 sticky top-0 z-20 flex-shrink-0">

      {/* Mobile hamburger */}
      <button
        onClick={onMobileMenuToggle}
        className="btn-icon lg:hidden"
        aria-label="Open menu"
      >
        <Bars3Icon className="w-5 h-5 text-surface-400" />
      </button>

      {/* Breadcrumb */}
      <div className="hidden sm:flex items-center gap-1.5 text-sm">
        {meta.parent && (
          <>
            <span className="text-surface-400 font-medium">{meta.parent}</span>
            <span className="text-surface-600">/</span>
          </>
        )}
        <span className="text-white font-semibold">{meta.title}</span>
      </div>

      {/* Search */}
      <div className="flex-1 max-w-xs ml-auto lg:ml-4 relative hidden sm:block">
        <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-500 pointer-events-none" />
        <input
          type="search"
          placeholder="Search..."
          className="w-full h-9 pl-9 pr-12 bg-surface-800 border border-surface-700 rounded-xl text-sm text-white placeholder-surface-500 focus:outline-none focus:ring-2 focus:ring-brand-500 focus:border-transparent transition-all"
        />
        <span className="absolute right-3 top-1/2 -translate-y-1/2 text-surface-600 text-xs font-mono pointer-events-none">
          ⌘K
        </span>
      </div>

      {/* Right actions */}
      <div className="flex items-center gap-1 ml-auto">

        {/* Notifications bell */}
        <button className="relative btn-icon" aria-label="Notifications">
          <BellIcon className="w-5 h-5 text-surface-400" />
          {unreadCount > 0 && (
            <span className="absolute top-1 right-1 min-w-[16px] h-4 bg-danger text-white text-[9px] font-bold rounded-full flex items-center justify-center px-0.5">
              {unreadCount > 99 ? '99+' : unreadCount}
            </span>
          )}
        </button>

        {/* Quick-create dropdown */}
        <div className="relative">
          <button
            onClick={() => { setQuickOpen(o => !o); setProfileOpen(false) }}
            className="btn-icon"
            aria-label="Quick create"
          >
            <PlusCircleIcon className="w-5 h-5 text-surface-400 hover:text-brand-400" />
          </button>
          {quickOpen && (
            <>
              <div className="fixed inset-0 z-10" onClick={() => setQuickOpen(false)} />
              <div className="absolute right-0 top-10 z-20 w-48 bg-surface-800 border border-surface-700 rounded-xl shadow-modal py-1 animate-fade-in">
                {QUICK_CREATE.map(({ label, href }) => (
                  <a
                    key={label}
                    href={href}
                    onClick={() => setQuickOpen(false)}
                    className="flex items-center px-4 py-2.5 text-sm text-surface-300 hover:text-white hover:bg-surface-700/60 transition-colors"
                  >
                    {label}
                  </a>
                ))}
              </div>
            </>
          )}
        </div>

        {/* Admin user menu */}
        <div className="relative">
          <button
            onClick={() => { setProfileOpen(o => !o); setQuickOpen(false) }}
            className="flex items-center gap-2 pl-2 pr-1 py-1 rounded-xl hover:bg-surface-800 transition-colors"
          >
            <div className="w-8 h-8 bg-gradient-brand rounded-full flex items-center justify-center text-white font-bold text-xs flex-shrink-0">
              {initials}
            </div>
            <span className="text-sm font-semibold text-white hidden md:block">{displayName}</span>
            <ChevronDownIcon className={`w-4 h-4 text-surface-500 transition-transform hidden md:block ${profileOpen ? 'rotate-180' : ''}`} />
          </button>

          {profileOpen && (
            <>
              <div className="fixed inset-0 z-10" onClick={() => setProfileOpen(false)} />
              <div className="absolute right-0 top-12 z-20 w-56 bg-surface-800 border border-surface-700 rounded-xl shadow-modal p-2 animate-fade-in">
                <div className="px-3 py-2 border-b border-surface-700 mb-1">
                  <p className="text-sm font-semibold text-white">{displayName}</p>
                  <p className="text-xs text-surface-400 truncate">{user?.email}</p>
                </div>
                <button
                  className="flex items-center gap-2 w-full px-3 py-2.5 text-sm text-surface-300 hover:text-white hover:bg-surface-700/60 rounded-lg transition-colors"
                >
                  <UserCircleIcon className="w-4 h-4" />
                  My Profile
                </button>
                <button
                  onClick={() => { setProfileOpen(false); logout?.() }}
                  className="flex items-center gap-2 w-full px-3 py-2.5 text-sm text-danger hover:bg-danger/10 rounded-lg transition-colors mt-0.5"
                >
                  <ArrowRightOnRectangleIcon className="w-4 h-4" />
                  Sign out
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </header>
  )
}
