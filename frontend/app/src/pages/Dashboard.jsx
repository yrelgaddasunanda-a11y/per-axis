import { useQuery } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router-dom'
import { format } from 'date-fns'
import api from '@/api/axios'
import { useAuthStore } from '@/store/authStore'
import { useWishlistStore } from '@/store/wishlistStore'
import {
  ShoppingBagIcon, HeartIcon, UserIcon, LifebuoyIcon,
  ChevronRightIcon, ArrowTopRightOnSquareIcon, CurrencyRupeeIcon,
} from '@heroicons/react/24/outline'

const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'

// ── Status helpers ────────────────────────────────────────────
const STATUS_BADGE = {
  PENDING:    'badge-yellow',
  PROCESSING: 'badge-blue',
  SHIPPED:    'badge-blue',
  DELIVERED:  'badge-green',
  CANCELLED:  'badge-gray',
  REFUNDED:   'badge-gray',
}
const STATUS_DOT = {
  PENDING:    'bg-amber-400',
  PROCESSING: 'bg-blue-500',
  SHIPPED:    'bg-blue-500',
  DELIVERED:  'bg-emerald-500',
  CANCELLED:  'bg-surface-300',
  REFUNDED:   'bg-surface-300',
}

// ── Greeting based on hour ────────────────────────────────────
function getGreeting() {
  const h = new Date().getHours()
  if (h >= 5  && h < 12) return 'Good morning ☀️'
  if (h >= 12 && h < 18) return 'Good afternoon 🌤️'
  return 'Good evening 🌙'
}

// ── Decorative SVG rings ──────────────────────────────────────
function DecorativeRings() {
  return (
    <svg
      viewBox="0 0 200 200"
      className="w-40 h-40 opacity-60 flex-shrink-0 hidden sm:block"
      aria-hidden="true"
    >
      <circle cx="100" cy="100" r="90" fill="none" stroke="#c7d2fe" strokeWidth="2" />
      <circle cx="100" cy="100" r="70" fill="none" stroke="#a5b4fc" strokeWidth="3" />
      <circle cx="100" cy="100" r="50" fill="#e0e7ff" fillOpacity="0.5" stroke="#818cf8" strokeWidth="2" />
      <circle cx="100" cy="100" r="28" fill="#c7d2fe" fillOpacity="0.7" />
      <circle cx="145" cy="55"  r="10" fill="#818cf8" fillOpacity="0.4" />
      <circle cx="55"  cy="150" r="7"  fill="#6366f1" fillOpacity="0.3" />
    </svg>
  )
}

// ── Quick action card ─────────────────────────────────────────
function QuickCard({ href, to, iconBg, icon: Icon, label, desc }) {
  const navigate = useNavigate()
  const isExternal = !!href

  function handleClick() {
    if (isExternal) window.open(href, '_blank', 'noreferrer')
    else navigate(to)
  }

  return (
    <div
      onClick={handleClick}
      className="card card-hover group p-5 flex flex-col gap-3 cursor-pointer"
    >
      <div className={`w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0 ${iconBg}`}>
        <Icon className="w-5 h-5 text-white" />
      </div>
      <div className="flex-1">
        <p className="font-display font-semibold text-surface-900 text-sm">{label}</p>
        <p className="text-xs text-surface-400 mt-0.5">{desc}</p>
      </div>
      <ChevronRightIcon className="w-4 h-4 text-surface-300 group-hover:text-brand-500 group-hover:translate-x-1 transition-all ml-auto mt-auto" />
    </div>
  )
}

export default function DashboardPage() {
  const { user }          = useAuthStore()
  const firstName         = user?.firstName ?? user?.name?.split(' ')[0] ?? 'Shopper'

  // Fetch recent orders (max 3)
  const { data: ordersData } = useQuery({
    queryKey: ['dashboard-orders'],
    queryFn:  () => api.get('/api/orders?page=0&size=3&sort=createdAt,desc').then(r => r.data),
    staleTime: 60_000,
  })
  const orders = ordersData?.content ?? []

  // Fetch user stats
  const { data: stats } = useQuery({
    queryKey: ['user-stats', user?.id],
    queryFn:  () => api.get(`/api/users/${user?.id}/stats`).then(r => r.data),
    staleTime: 120_000,
    enabled:  !!user?.id,
  })

  // Wishlist count (from store if available, else stats)
  let wishlistItems = 0
  try {
    // eslint-disable-next-line react-hooks/rules-of-hooks
    const wStore = useWishlistStore?.getState?.()
    wishlistItems = wStore?.items?.length ?? stats?.wishlistCount ?? 0
  } catch {
    wishlistItems = stats?.wishlistCount ?? 0
  }

  const totalOrders = stats?.orderCount    ?? ordersData?.totalElements ?? orders.length
  const totalSpent  = stats?.totalSpent    ?? 0

  const quickActions = [
    { href: STOREFRONT,  iconBg: 'bg-gradient-brand',                                    icon: ArrowTopRightOnSquareIcon, label: 'Browse Store',  desc: 'Discover new arrivals' },
    { to: '/orders',     iconBg: 'bg-gradient-to-br from-violet-500 to-purple-700',      icon: ShoppingBagIcon,           label: 'My Orders',     desc: 'Track & manage orders' },
    { to: '/profile',    iconBg: 'bg-gradient-to-br from-emerald-500 to-teal-600',       icon: UserIcon,                  label: 'My Profile',    desc: 'Edit info & addresses' },
    { to: '/support',    iconBg: 'bg-gradient-to-br from-amber-400 to-orange-500',       icon: LifebuoyIcon,              label: 'Get Support',   desc: 'Raise a ticket or chat' },
  ]

  return (
    <div className="space-y-6 max-w-4xl">

      {/* ── SECTION 1: Welcome hero ──────────────────────── */}
      <div
        className="card-brand rounded-2xl p-6 animate-fade-up"
        style={{ backgroundImage: 'radial-gradient(at 40% 20%, hsla(240,100%,74%,0.18) 0px, transparent 50%), radial-gradient(at 80% 0%, hsla(258,100%,56%,0.12) 0px, transparent 50%)' }}
      >
        <div className="flex items-start justify-between gap-4">
          {/* Left: greeting + stats */}
          <div className="flex-1 min-w-0">
            <p className="text-sm font-medium text-surface-500">{getGreeting()}</p>
            <h1 className="font-display text-2xl font-bold text-surface-900 mt-1">
              Welcome, {firstName}!
            </h1>

            {/* Stat pills */}
            <div className="flex flex-wrap gap-2.5 mt-4">
              <div className="flex items-center gap-1.5 px-3 py-1.5 bg-white rounded-full shadow-sm border border-surface-100">
                <ShoppingBagIcon className="w-3.5 h-3.5 text-brand-600" />
                <span className="font-display font-bold text-brand-700 text-sm">{totalOrders}</span>
                <span className="text-surface-400 text-xs">Orders</span>
              </div>
              <div className="flex items-center gap-1.5 px-3 py-1.5 bg-white rounded-full shadow-sm border border-surface-100">
                <CurrencyRupeeIcon className="w-3.5 h-3.5 text-brand-600" />
                <span className="font-display font-bold text-brand-700 text-sm">
                  {totalSpent > 0 ? `₹${totalSpent.toLocaleString('en-IN')}` : '₹0'}
                </span>
                <span className="text-surface-400 text-xs">Spent</span>
              </div>
              <div className="flex items-center gap-1.5 px-3 py-1.5 bg-white rounded-full shadow-sm border border-surface-100">
                <HeartIcon className="w-3.5 h-3.5 text-brand-600" />
                <span className="font-display font-bold text-brand-700 text-sm">{wishlistItems}</span>
                <span className="text-surface-400 text-xs">Saved</span>
              </div>
            </div>

            {/* CTA */}
            <a
              href={STOREFRONT}
              target="_blank"
              rel="noreferrer"
              className="btn-gold mt-5 inline-flex"
            >
              Browse Store
              <ArrowTopRightOnSquareIcon className="w-4 h-4" />
            </a>
          </div>

          {/* Right: decorative rings */}
          <DecorativeRings />
        </div>
      </div>

      {/* ── SECTION 2: Recent orders ─────────────────────── */}
      <section
        className="card p-6 animate-fade-up"
        style={{ animationDelay: '100ms' }}
      >
        <div className="flex items-center justify-between mb-5">
          <h2 className="section-title">Your Orders</h2>
          <Link to="/orders" className="text-sm font-semibold text-brand-600 hover:underline">
            View all →
          </Link>
        </div>

        {orders.length > 0 ? (
          <div className="space-y-1">
            {orders.map((o, idx) => {
              const id     = o.id ?? o._id
              const dotCls = STATUS_DOT[o.status]  ?? 'bg-surface-300'
              const badge  = STATUS_BADGE[o.status] ?? 'badge-gray'
              const isLast = idx === orders.length - 1

              return (
                <Link
                  key={id}
                  to={`/orders/${id}`}
                  className="relative flex items-start gap-4 py-3 hover:bg-brand-50/40 rounded-xl px-3 -mx-3 transition-colors"
                >
                  {/* Timeline dot + line */}
                  <div className="relative flex-shrink-0 mt-1">
                    <div className={`w-3 h-3 rounded-full ${dotCls} ring-2 ring-white`} />
                    {!isLast && (
                      <div className="absolute left-1/2 -translate-x-1/2 top-4 w-px h-8 bg-surface-100" />
                    )}
                  </div>

                  {/* Order info */}
                  <div className="flex-1 min-w-0">
                    <p className="font-mono text-sm text-surface-700 font-medium">
                      #{o.orderNumber ?? String(id).slice(-8).toUpperCase()}
                    </p>
                    <p className="text-xs text-surface-400 mt-0.5">
                      {o.createdAt && format(new Date(o.createdAt), 'dd MMM yyyy')}
                    </p>
                  </div>

                  {/* Status + amount */}
                  <div className="flex flex-col items-end gap-1">
                    <span className={badge}>
                      {o.status?.charAt(0) + o.status?.slice(1).toLowerCase()}
                    </span>
                    <span className="font-display font-bold text-brand-700 text-sm">
                      ₹{o.totalAmount?.toLocaleString('en-IN') ?? '—'}
                    </span>
                  </div>
                </Link>
              )
            })}
          </div>
        ) : (
          /* Empty state */
          <div className="text-center py-8">
            <ShoppingBagIcon className="w-14 h-14 text-surface-200 mx-auto animate-float" />
            <p className="font-display font-semibold text-surface-700 mt-4">No orders yet</p>
            <p className="text-sm text-surface-400 mt-1">Discover amazing products on the store</p>
            <a
              href={STOREFRONT}
              target="_blank"
              rel="noreferrer"
              className="btn-gold mt-4 inline-flex"
            >
              Start Shopping
            </a>
          </div>
        )}
      </section>

      {/* ── SECTION 3: Quick actions ──────────────────────── */}
      <section
        className="animate-fade-up"
        style={{ animationDelay: '200ms' }}
      >
        <h2 className="section-title mb-4">Quick Actions</h2>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
          {quickActions.map((action) => (
            <QuickCard key={action.label} {...action} />
          ))}
        </div>
      </section>

    </div>
  )
}
