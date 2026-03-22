import { Outlet, NavLink, useNavigate, useLocation } from 'react-router-dom'
import { useState, useEffect } from 'react'
import {
  HomeIcon, ShoppingCartIcon, ShoppingBagIcon, HeartIcon,
  UserIcon, BellIcon, LifebuoyIcon, Bars3Icon, XMarkIcon,
  ArrowRightOnRectangleIcon, ArrowTopRightOnSquareIcon,
} from '@heroicons/react/24/outline'
import {
  HomeIcon as HomeIconSolid,
  ShoppingCartIcon as CartIconSolid,
  ShoppingBagIcon as BagIconSolid,
  HeartIcon as HeartIconSolid,
  UserIcon as UserIconSolid,
} from '@heroicons/react/24/solid'
import { useAuthStore } from '@/store/authStore'
import { useCartStore } from '@/store/cartStore'
import { useNotificationStore } from '@/store/notificationStore'

const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'

// ── Navigation config ──────────────────────────────────────────
const accountNav = [
  { to: '/dashboard', label: 'Dashboard',     icon: HomeIcon,           key: 'dashboard' },
  { to: '/cart',      label: 'Cart',          icon: ShoppingCartIcon,   key: 'cart',     badge: 'cart' },
  { to: '/orders',    label: 'Orders',        icon: ShoppingBagIcon,    key: 'orders' },
  { to: '/wishlist',  label: 'Wishlist',      icon: HeartIcon,          key: 'wishlist' },
]
const settingsNav = [
  { to: '/notifications', label: 'Notifications', icon: BellIcon,      key: 'notifs',   badge: 'notif' },
  { to: '/profile',       label: 'Profile',       icon: UserIcon,      key: 'profile' },
  { to: '/support',       label: 'Support',       icon: LifebuoyIcon,  key: 'support' },
]

// Bottom tab bar tabs (5 tabs for mobile)
const bottomTabs = [
  { to: '/dashboard', label: 'Home',    OutlineIcon: HomeIcon,         SolidIcon: HomeIconSolid },
  { to: '/cart',      label: 'Cart',    OutlineIcon: ShoppingCartIcon, SolidIcon: CartIconSolid, badge: 'cart' },
  { to: '/orders',    label: 'Orders',  OutlineIcon: ShoppingBagIcon,  SolidIcon: BagIconSolid },
  { to: '/wishlist',  label: 'Wishlist',OutlineIcon: HeartIcon,        SolidIcon: HeartIconSolid },
  { to: '/profile',   label: 'Profile', OutlineIcon: UserIcon,         SolidIcon: UserIconSolid },
]

// ── Badge pill ─────────────────────────────────────────────────
function Badge({ count, variant = 'brand' }) {
  if (!count) return null
  const cls = variant === 'gold'
    ? 'bg-gold-500 text-white'
    : 'bg-danger text-white'
  return (
    <span className={`${cls} text-[10px] font-bold rounded-full px-1.5 py-px min-w-[18px] text-center leading-tight`}>
      {count > 99 ? '99+' : count}
    </span>
  )
}

// ── Sidebar content (shared between desktop + mobile drawer) ───
function SidebarContent({ onClose }) {
  const { user, logout }   = useAuthStore()
  const { items }          = useCartStore()
  const { unreadCount }    = useNotificationStore()
  const cartCount          = items.reduce((s, i) => s + i.quantity, 0)
  const initials           = (user?.name || user?.firstName || 'U').charAt(0).toUpperCase()
  const displayName        = user?.name || user?.firstName || 'User'

  const NavGroup = ({ label, items }) => (
    <div>
      <p className="sidebar-section">{label}</p>
      <div className="space-y-0.5">
        {items.map(({ to, label, icon: Icon, badge }) => (
          <NavLink
            key={to}
            to={to}
            onClick={onClose}
            className={({ isActive }) =>
              `sidebar-item${isActive ? ' active border-l-4 border-brand-500' : ''}`
            }
          >
            {({ isActive }) => (
              <>
                <Icon className={`w-5 h-5 flex-shrink-0 ${isActive ? 'text-white' : 'text-surface-400'}`} />
                <span className="flex-1">{label}</span>
                {badge === 'cart' && <Badge count={cartCount} variant="gold" />}
                {badge === 'notif' && <Badge count={unreadCount} />}
              </>
            )}
          </NavLink>
        ))}
      </div>
    </div>
  )

  return (
    <div className="flex flex-col h-full bg-surface-900 bg-mesh-dark">
      {/* Logo row */}
      <div className="flex items-center gap-3 px-5 py-5 border-b border-surface-700/50">
        <a href={STOREFRONT} className="flex items-center gap-2.5 flex-1 min-w-0">
          <div className="w-8 h-8 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-sm shadow-glow-sm flex-shrink-0">
            P
          </div>
          <span className="font-display font-bold text-lg text-white tracking-tight">
            Per<span className="text-brand-400">-axis</span>
          </span>
        </a>
        {onClose && (
          <button
            onClick={onClose}
            className="btn-icon lg:hidden"
            aria-label="Close menu"
          >
            <XMarkIcon className="w-5 h-5" />
          </button>
        )}
      </div>

      {/* User chip */}
      <div className="px-4 py-3 border-b border-surface-700/50">
        <div className="flex items-center gap-3 px-3 py-2.5 rounded-xl bg-surface-800/60">
          <div className="w-9 h-9 rounded-full bg-gradient-brand flex items-center justify-center text-white font-bold text-sm flex-shrink-0 shadow-glow-sm">
            {initials}
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-sm font-semibold text-white truncate">{displayName}</p>
            <p className="text-xs text-surface-400 truncate">{user?.email}</p>
          </div>
        </div>
      </div>

      {/* Navigation */}
      <nav className="flex-1 px-3 py-4 space-y-1 overflow-y-auto">
        <NavGroup label="MY ACCOUNT" items={accountNav} />
        <NavGroup label="SETTINGS"   items={settingsNav} />
      </nav>

      {/* Bottom actions */}
      <div className="p-4 border-t border-surface-700/50 space-y-1">
        <a
          href={STOREFRONT}
          target="_blank"
          rel="noopener noreferrer"
          className="flex items-center gap-3 px-3 py-2 text-sm text-surface-400 hover:text-white transition-colors rounded-xl hover:bg-surface-700/40"
        >
          <ArrowTopRightOnSquareIcon className="w-4 h-4" />
          Browse Store
        </a>
        <button
          onClick={logout}
          className="flex items-center gap-3 w-full px-3 py-2 text-sm font-medium text-red-400 hover:text-red-300 hover:bg-red-500/10 rounded-xl transition-all duration-150"
        >
          <ArrowRightOnRectangleIcon className="w-5 h-5" />
          Sign Out
        </button>
      </div>
    </div>
  )
}

// ── Main layout ────────────────────────────────────────────────
export default function AppLayout() {
  const [drawerOpen, setDrawerOpen]   = useState(false)
  const location                       = useLocation()
  const { user }                       = useAuthStore()
  const { items }                      = useCartStore()
  const { unreadCount }                = useNotificationStore()
  const cartCount                      = items.reduce((s, i) => s + i.quantity, 0)

  // Close drawer on route change
  useEffect(() => { setDrawerOpen(false) }, [location.pathname])

  // Prevent body scroll when drawer is open
  useEffect(() => {
    document.body.style.overflow = drawerOpen ? 'hidden' : ''
    return () => { document.body.style.overflow = '' }
  }, [drawerOpen])

  return (
    <div className="min-h-screen flex bg-surface-50">

      {/* ── Desktop Sidebar ──────────────────────────────────── */}
      <aside className="hidden lg:flex w-64 flex-col fixed inset-y-0 left-0 z-30 border-r border-surface-700/50">
        <SidebarContent />
      </aside>

      {/* ── Mobile Drawer ────────────────────────────────────── */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 lg:hidden" aria-modal="true" role="dialog">
          {/* Backdrop */}
          <div
            className="absolute inset-0 bg-black/50 backdrop-blur-sm"
            onClick={() => setDrawerOpen(false)}
          />
          {/* Drawer panel */}
          <aside className="absolute left-0 inset-y-0 w-72 shadow-2xl animate-slide-in-left">
            <SidebarContent onClose={() => setDrawerOpen(false)} />
          </aside>
        </div>
      )}

      {/* ── Main content ─────────────────────────────────────── */}
      <main className="flex-1 lg:ml-64 min-w-0">

        {/* Mobile top bar */}
        <header className="lg:hidden sticky top-0 z-20 h-14 flex items-center px-4 gap-3 bg-white/80 backdrop-blur-md border-b border-surface-100/60">
          <button
            onClick={() => setDrawerOpen(true)}
            className="btn-icon -ml-1"
            aria-label="Open menu"
          >
            <Bars3Icon className="w-5 h-5 text-surface-700" />
          </button>

          {/* Logo */}
          <span className="font-display font-bold text-lg text-surface-900 tracking-tight">
            Per<span className="text-brand-600">-axis</span>
          </span>

          {/* Right icons */}
          <div className="ml-auto flex items-center gap-1">
            <NavLink to="/notifications" className="relative btn-icon">
              <BellIcon className="w-5 h-5 text-surface-600" />
              {unreadCount > 0 && (
                <span className="notif-dot">{unreadCount > 9 ? '9+' : unreadCount}</span>
              )}
            </NavLink>
            <NavLink to="/cart" className="relative btn-icon">
              <ShoppingCartIcon className="w-5 h-5 text-surface-600" />
              {cartCount > 0 && (
                <span className="notif-dot bg-gold-500">{cartCount > 9 ? '9+' : cartCount}</span>
              )}
            </NavLink>
          </div>
        </header>

        {/* Page content with route fade-up transition */}
        <div className="p-4 sm:p-6 lg:p-8 pb-24 lg:pb-8">
          <div key={location.pathname} className="animate-fade-up">
            <Outlet />
          </div>
        </div>
      </main>

      {/* ── Mobile Bottom Tab Bar ────────────────────────────── */}
      <nav
        className="lg:hidden fixed bottom-0 inset-x-0 z-50 bg-white/90 backdrop-blur-md border-t border-surface-100/60"
        style={{ paddingBottom: 'env(safe-area-inset-bottom)' }}
      >
        <div className="flex">
          {bottomTabs.map(({ to, label, OutlineIcon, SolidIcon, badge }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                `flex-1 flex flex-col items-center justify-center py-2 gap-0.5 relative transition-colors ${
                  isActive ? 'text-brand-600' : 'text-surface-400'
                }`
              }
            >
              {({ isActive }) => (
                <>
                  {/* Cart badge */}
                  {badge === 'cart' && cartCount > 0 && (
                    <span className="absolute top-1 right-[18%] w-4 h-4 bg-gold-500 text-white text-[9px] font-bold rounded-full flex items-center justify-center z-10">
                      {cartCount > 9 ? '9+' : cartCount}
                    </span>
                  )}

                  {/* Icon */}
                  {isActive
                    ? <SolidIcon className="w-6 h-6" />
                    : <OutlineIcon className="w-6 h-6" />
                  }

                  {/* Label */}
                  <span className="text-[10px] font-medium leading-none">{label}</span>

                  {/* Active dot indicator */}
                  {isActive && (
                    <span className="w-1 h-1 rounded-full bg-brand-600" />
                  )}
                </>
              )}
            </NavLink>
          ))}
        </div>
      </nav>
    </div>
  )
}
