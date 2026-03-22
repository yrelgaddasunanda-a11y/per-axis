import { useState } from 'react'
import { NavLink, useLocation } from 'react-router-dom'
import { useAuth } from '../../contexts/AuthContext'
import {
  ChartBarIcon, PresentationChartLineIcon,
  CubeIcon, ShoppingBagIcon, ArchiveBoxIcon, TagIcon,
  UsersIcon, LifebuoyIcon,
  BellIcon, MegaphoneIcon,
  SparklesIcon, ServerIcon, Cog6ToothIcon,
  ChevronLeftIcon, XMarkIcon,
  ArrowTopRightOnSquareIcon, ArrowRightOnRectangleIcon,
  SunIcon, MoonIcon,
} from '@heroicons/react/24/outline'

const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'

// ── Nav groups ────────────────────────────────────────────────
const NAV_GROUPS = [
  {
    label: 'OVERVIEW',
    items: [
      { to: '/',           label: 'Dashboard',  icon: ChartBarIcon,               end: true },
      { to: '/analytics',  label: 'Analytics',  icon: PresentationChartLineIcon },
    ],
  },
  {
    label: 'COMMERCE',
    items: [
      { to: '/products',   label: 'Products',   icon: CubeIcon },
      { to: '/orders',     label: 'Orders',     icon: ShoppingBagIcon },
      { to: '/inventory',  label: 'Inventory',  icon: ArchiveBoxIcon },
      { to: '/coupons',    label: 'Coupons',    icon: TagIcon },
    ],
  },
  {
    label: 'CUSTOMERS',
    items: [
      { to: '/users',      label: 'Users',      icon: UsersIcon },
      { to: '/support',    label: 'Support',    icon: LifebuoyIcon },
    ],
  },
  {
    label: 'MARKETING',
    items: [
      { to: '/notifications', label: 'Notifications', icon: BellIcon,        badge: true },
      { to: '/broadcasts',    label: 'Broadcasts',    icon: MegaphoneIcon },
    ],
  },
  {
    label: 'SYSTEM',
    items: [
      { to: '/ai',         label: 'AI',         icon: SparklesIcon },
      { to: '/system',     label: 'Health',     icon: ServerIcon },
      { to: '/settings',   label: 'Settings',   icon: Cog6ToothIcon },
    ],
  },
]

// ── Tooltip for collapsed nav items ──────────────────────────
function NavTooltip({ label }) {
  return (
    <div className="absolute left-full ml-3 bg-surface-700 text-white text-xs px-2 py-1 rounded-lg whitespace-nowrap z-50 pointer-events-none shadow-lg">
      {label}
    </div>
  )
}

// ── Individual nav item ───────────────────────────────────────
function NavItem({ to, label, icon: Icon, end, badge, collapsed, unreadCount, onClose }) {
  const [hovered, setHovered] = useState(false)

  return (
    <div
      className="relative"
      onMouseEnter={() => setHovered(true)}
      onMouseLeave={() => setHovered(false)}
    >
      <NavLink
        to={to}
        end={end}
        onClick={onClose}
        className={({ isActive }) =>
          `sidebar-item${isActive ? ' active' : ''} ${collapsed ? 'justify-center px-0' : ''}`
        }
      >
        {({ isActive }) => (
          <>
            <Icon className={`w-5 h-5 flex-shrink-0 ${isActive ? 'text-white' : 'text-surface-400'}`} />
            {!collapsed && <span className="flex-1">{label}</span>}
            {!collapsed && badge && unreadCount > 0 && (
              <span className="bg-danger text-white text-[10px] font-bold rounded-full px-1.5 py-px min-w-[18px] text-center">
                {unreadCount > 99 ? '99+' : unreadCount}
              </span>
            )}
            {collapsed && badge && unreadCount > 0 && (
              <span className="absolute top-1 right-1 w-2 h-2 bg-danger rounded-full" />
            )}
          </>
        )}
      </NavLink>
      {collapsed && hovered && <NavTooltip label={label} />}
    </div>
  )
}

// ── Dark mode hook ────────────────────────────────────────────
function useDarkMode() {
  const [dark, setDark] = useState(() => {
    if (typeof window === 'undefined') return true
    return localStorage.theme !== 'light'
  })
  const toggle = () => {
    const next = !dark
    setDark(next)
    document.documentElement.classList.toggle('dark', next)
    localStorage.theme = next ? 'dark' : 'light'
  }
  return [dark, toggle]
}

// ── Sidebar content (shared desktop + mobile) ─────────────────
function SidebarContent({ collapsed, setCollapsed, onClose, unreadCount = 3 }) {
  const { user, logout } = useAuth()
  const [dark, toggleDark] = useDarkMode()

  const initials = `${user?.firstName?.[0] ?? ''}${user?.lastName?.[0] ?? ''}` || 'A'
  const displayName = `${user?.firstName ?? ''} ${user?.lastName ?? ''}`.trim() || 'Admin'

  return (
    <div className="flex flex-col h-full bg-surface-950 border-r border-surface-800">

      {/* ── Top: logo + collapse toggle ───────────────────── */}
      <div className="h-16 flex items-center px-5 border-b border-surface-800/80 gap-3">
        {collapsed ? (
          <div className="w-8 h-8 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-sm mx-auto cursor-pointer"
               onClick={() => setCollapsed(false)}>
            P
          </div>
        ) : (
          <>
            <div className="flex items-center gap-2.5 flex-1 min-w-0">
              <div className="w-8 h-8 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-sm flex-shrink-0">
                P
              </div>
              <span className="font-display font-bold text-white text-base tracking-tight truncate">
                Per-axis
              </span>
              <span className="bg-surface-700 text-surface-400 text-[10px] px-2 py-0.5 rounded font-semibold flex-shrink-0">
                Admin
              </span>
            </div>
            {/* Close on mobile */}
            <button onClick={onClose} className="btn-icon lg:hidden">
              <XMarkIcon className="w-4 h-4 text-surface-400" />
            </button>
          </>
        )}
        {/* Desktop collapse toggle */}
        {!collapsed && (
          <button
            onClick={() => setCollapsed(true)}
            className="btn-icon hidden lg:flex text-surface-600 hover:text-white"
          >
            <ChevronLeftIcon className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* ── User section ──────────────────────────────────── */}
      <div className={`px-4 py-3 border-b border-surface-800/60 ${collapsed ? 'flex justify-center' : ''}`}>
        <div className={`flex items-center gap-3 ${collapsed ? '' : ''}`}>
          {/* Avatar with online dot */}
          <div className="relative flex-shrink-0">
            <div className="w-9 h-9 bg-gradient-brand rounded-full flex items-center justify-center text-white font-bold text-sm">
              {initials}
            </div>
            <span className="absolute bottom-0 right-0 w-2.5 h-2.5 bg-success rounded-full border-2 border-surface-950 animate-pulse" />
          </div>
          {!collapsed && (
            <div className="min-w-0">
              <p className="text-sm font-semibold text-white truncate">{displayName}</p>
              <p className="text-xs text-surface-400 truncate">{user?.role ?? 'Administrator'}</p>
            </div>
          )}
        </div>
      </div>

      {/* ── Navigation ────────────────────────────────────── */}
      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-0.5 scrollbar-thin">
        {NAV_GROUPS.map(({ label, items }) => (
          <div key={label}>
            {!collapsed && <p className="sidebar-section">{label}</p>}
            {collapsed && <div className="my-2 h-px bg-surface-800" />}
            <div className="space-y-0.5">
              {items.map(item => (
                <NavItem
                  key={item.to}
                  {...item}
                  collapsed={collapsed}
                  unreadCount={unreadCount}
                  onClose={onClose}
                />
              ))}
            </div>
          </div>
        ))}
      </nav>

      {/* ── Bottom actions ────────────────────────────────── */}
      <div className="p-4 border-t border-surface-800 space-y-1">
        {/* Dark mode toggle */}
        <button
          onClick={toggleDark}
          className={`sidebar-item w-full ${collapsed ? 'justify-center' : ''}`}
        >
          {dark
            ? <SunIcon className="w-5 h-5 text-surface-400" />
            : <MoonIcon className="w-5 h-5 text-surface-400" />}
          {!collapsed && <span>{dark ? 'Light Mode' : 'Dark Mode'}</span>}
        </button>

        {/* View store */}
        <a
          href={STOREFRONT}
          target="_blank"
          rel="noopener noreferrer"
          className={`sidebar-item ${collapsed ? 'justify-center' : ''}`}
        >
          <ArrowTopRightOnSquareIcon className="w-5 h-5 text-surface-400" />
          {!collapsed && <span>View Store</span>}
        </a>

        {/* Logout */}
        <button
          onClick={logout}
          className={`sidebar-item w-full text-surface-400 hover:text-danger hover:bg-danger/10 ${collapsed ? 'justify-center' : ''}`}
        >
          <ArrowRightOnRectangleIcon className="w-5 h-5" />
          {!collapsed && <span>Logout</span>}
        </button>
      </div>
    </div>
  )
}

// ── Main export ───────────────────────────────────────────────
export default function Sidebar({ collapsed, setCollapsed, mobileOpen, setMobileOpen, unreadCount }) {
  return (
    <>
      {/* Desktop sidebar */}
      <aside
        className={`hidden lg:block flex-shrink-0 transition-all duration-200 ${collapsed ? 'w-16' : 'w-64'}`}
        style={{ position: 'sticky', top: 0, height: '100vh', overflowY: 'auto' }}
      >
        <SidebarContent
          collapsed={collapsed}
          setCollapsed={setCollapsed}
          onClose={() => {}}
          unreadCount={unreadCount}
        />
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden" aria-modal="true">
          <div
            className="absolute inset-0 bg-black/60 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="absolute left-0 inset-y-0 w-64 animate-slide-in-left shadow-2xl">
            <SidebarContent
              collapsed={false}
              setCollapsed={() => {}}
              onClose={() => setMobileOpen(false)}
              unreadCount={unreadCount}
            />
          </aside>
        </div>
      )}
    </>
  )
}
