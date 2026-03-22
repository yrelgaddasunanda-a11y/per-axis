import { useState, useEffect, useCallback } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { formatDistanceToNow, format } from 'date-fns'
import {
  ResponsiveContainer, AreaChart, Area, LineChart, Line,
  PieChart, Pie, Cell, XAxis, YAxis, CartesianGrid, Tooltip,
} from 'recharts'
import {
  CurrencyRupeeIcon, ShoppingBagIcon, UsersIcon, ClockIcon,
  ArrowTrendingUpIcon, ArrowTrendingDownIcon,
} from '@heroicons/react/24/outline'
import { dashboardApi } from '../api'

const fmt = v =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(v)

// ── Colour palette ────────────────────────────────────────────
const CHART_COLORS = {
  brand:   '#818cf8',   // brand-400
  violet:  '#a78bfa',   // violet-400
  emerald: '#34d399',   // emerald-400
  amber:   '#fbbf24',   // amber-400
}

const PIE_COLORS = {
  PENDING:    '#6366f1',
  PROCESSING: '#3b82f6',
  SHIPPED:    '#f59e0b',
  DELIVERED:  '#10b981',
  CANCELLED:  '#ef4444',
}

// ─────────────────────────────────────────────────────────────
// Live indicator
// ─────────────────────────────────────────────────────────────
function LiveIndicator() {
  const [time, setTime] = useState(new Date())
  useEffect(() => {
    const id = setInterval(() => setTime(new Date()), 30_000)
    return () => clearInterval(id)
  }, [])
  return (
    <div className="flex items-center gap-2 text-xs text-surface-400">
      <span className="w-2 h-2 bg-success rounded-full animate-pulse" />
      Live · Updated {format(time, 'h:mm a')}
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// KPI card with inline sparkline
// ─────────────────────────────────────────────────────────────
function KpiCard({ label, value, change, icon: Icon, iconGradient, lineColor, sparkData, delay = 0 }) {
  const isUp     = change >= 0
  const sparkPoints = (sparkData ?? []).map(v => ({ v }))

  return (
    <div
      className="bg-surface-800 border border-surface-700/60 rounded-2xl p-6 relative overflow-hidden hover:border-brand-500/30 transition-colors animate-fade-up"
      style={{ animationDelay: `${delay}ms` }}
    >
      {/* Inline sparkline — top-right */}
      <div className="absolute right-4 top-6 w-24 h-12 pointer-events-none">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={sparkPoints}>
            <Line
              type="monotone"
              dataKey="v"
              stroke={lineColor}
              strokeWidth={2}
              dot={false}
              activeDot={false}
              isAnimationActive={false}
            />
          </LineChart>
        </ResponsiveContainer>
      </div>

      {/* Icon */}
      <div className={`w-10 h-10 rounded-xl flex items-center justify-center mb-4 ${iconGradient}`}>
        <Icon className="w-5 h-5 text-white" />
      </div>

      {/* Label */}
      <p className="kpi-label">{label}</p>

      {/* Value */}
      <p className="kpi-value">{value}</p>

      {/* Change badge */}
      {change !== undefined && (
        <p className={`mt-2 text-xs font-semibold inline-flex items-center gap-1 ${isUp ? 'kpi-change-up' : 'kpi-change-down'}`}>
          {isUp
            ? <ArrowTrendingUpIcon className="w-3 h-3" />
            : <ArrowTrendingDownIcon className="w-3 h-3" />}
          {Math.abs(change).toFixed(1)}% vs yesterday
        </p>
      )}
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// Revenue area chart with period tabs
// ─────────────────────────────────────────────────────────────
const PERIODS = ['7D', '30D', '90D', '1Y']
const PERIOD_MAP = { '7D': '7d', '30D': '30d', '90D': '90d', '1Y': '1y' }

function RevenueChart() {
  const [period, setPeriod] = useState('30D')

  const { data = [], isLoading } = useQuery({
    queryKey:  ['revenue-chart', period],
    queryFn:   () => dashboardApi.getRevenueChart(PERIOD_MAP[period]),
    staleTime: 60_000,
    refetchInterval: 60_000,
  })

  return (
    <div className="bg-surface-800 border border-surface-700/60 rounded-2xl p-6 lg:col-span-2">
      {/* Header */}
      <div className="flex items-center justify-between mb-5">
        <h2 className="text-white font-display font-semibold text-base">Revenue</h2>
        {/* Period tabs */}
        <div className="bg-surface-700 p-1 rounded-xl inline-flex gap-0.5">
          {PERIODS.map(p => (
            <button
              key={p}
              onClick={() => setPeriod(p)}
              className={`px-3 py-1.5 text-xs font-semibold rounded-lg transition-all ${
                p === period
                  ? 'bg-brand-600 text-white shadow-sm'
                  : 'text-surface-400 hover:text-white'
              }`}
            >
              {p}
            </button>
          ))}
        </div>
      </div>

      {/* Chart */}
      {isLoading ? (
        <div className="h-64 bg-surface-700/40 rounded-xl animate-pulse" />
      ) : (
        <ResponsiveContainer width="100%" height={260}>
          <AreaChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 5 }}>
            <defs>
              <linearGradient id="brandGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%"  stopColor="#6366f1" stopOpacity={0.4} />
                <stop offset="95%" stopColor="#6366f1" stopOpacity={0} />
              </linearGradient>
            </defs>
            <CartesianGrid strokeDasharray="3 3" stroke="rgba(51,65,85,0.4)" vertical={false} />
            <XAxis
              dataKey="date"
              tick={{ fill: '#64748b', fontSize: 11 }}
              tickLine={false}
              axisLine={false}
              tickFormatter={d => d ? d.slice(5) : ''}
            />
            <YAxis
              tick={{ fill: '#64748b', fontSize: 11 }}
              tickLine={false}
              axisLine={false}
              tickFormatter={v => `₹${(v / 1000).toFixed(0)}k`}
              width={48}
            />
            <Tooltip
              contentStyle={{ background: '#0f172a', border: 'none', borderRadius: 12, fontSize: 12, padding: '8px 12px' }}
              labelStyle={{ color: '#94a3b8', marginBottom: 4 }}
              itemStyle={{ color: '#818cf8' }}
              formatter={v => [`₹${Number(v).toLocaleString('en-IN')}`, 'Revenue']}
            />
            <Area
              type="monotone"
              dataKey="revenue"
              stroke="#818cf8"
              strokeWidth={2.5}
              fill="url(#brandGradient)"
              dot={false}
              activeDot={{ r: 5, fill: '#818cf8', stroke: '#0f172a', strokeWidth: 2 }}
            />
          </AreaChart>
        </ResponsiveContainer>
      )}
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// Custom donut centre label
// ─────────────────────────────────────────────────────────────
function DonutLabel({ cx, cy, total }) {
  return (
    <g>
      <text x={cx} y={cy - 8} textAnchor="middle" fill="#64748b" fontSize={11}>Total</text>
      <text x={cx} y={cy + 14} textAnchor="middle" fill="#ffffff" fontSize={22} fontWeight={700} fontFamily="'Plus Jakarta Sans', sans-serif">
        {total?.toLocaleString()}
      </text>
    </g>
  )
}

// ─────────────────────────────────────────────────────────────
// Order status pie chart
// ─────────────────────────────────────────────────────────────
function OrderStatusChart() {
  const { data: raw = [], isLoading } = useQuery({
    queryKey: ['status-distribution'],
    queryFn:  dashboardApi.getStatusDistribution,
    staleTime: 60_000,
    refetchInterval: 60_000,
  })

  const total = raw.reduce((s, d) => s + (d.count ?? 0), 0)

  return (
    <div className="bg-surface-800 border border-surface-700/60 rounded-2xl p-6">
      <h2 className="text-white font-display font-semibold text-base mb-5">Order Status</h2>

      {isLoading ? (
        <div className="h-48 bg-surface-700/40 rounded-xl animate-pulse" />
      ) : (
        <>
          <ResponsiveContainer width="100%" height={200}>
            <PieChart>
              <Pie
                data={raw}
                dataKey="count"
                nameKey="status"
                cx="50%"
                cy="50%"
                outerRadius={90}
                innerRadius={60}
                strokeWidth={0}
                labelLine={false}
                label={props => props.cx === undefined ? null :
                  <DonutLabel cx={props.cx} cy={props.cy} total={total} />
                }
              >
                {raw.map((entry, i) => (
                  <Cell key={i} fill={PIE_COLORS[entry.status] ?? '#6366f1'} />
                ))}
              </Pie>
              <Tooltip
                contentStyle={{ background: '#0f172a', border: 'none', borderRadius: 12, fontSize: 12 }}
                itemStyle={{ color: '#e2e8f0' }}
                formatter={(v, name) => [v.toLocaleString(), name]}
              />
            </PieChart>
          </ResponsiveContainer>

          {/* Custom legend */}
          <div className="space-y-1.5 mt-3">
            {raw.map(entry => (
              <div key={entry.status} className="flex items-center justify-between text-xs">
                <div className="flex items-center gap-2">
                  <span
                    className="w-2 h-2 rounded-full flex-shrink-0"
                    style={{ background: PIE_COLORS[entry.status] ?? '#6366f1' }}
                  />
                  <span className="text-surface-300 capitalize">
                    {entry.status?.charAt(0) + entry.status?.slice(1).toLowerCase()}
                  </span>
                </div>
                <span className="text-surface-300 font-semibold">{entry.count?.toLocaleString()}</span>
              </div>
            ))}
          </div>
        </>
      )}
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// Top products list
// ─────────────────────────────────────────────────────────────
function TopProducts() {
  const { data: products = [], isLoading } = useQuery({
    queryKey: ['top-products'],
    queryFn:  () => dashboardApi.getTopProducts(6),
    staleTime: 60_000,
    refetchInterval: 60_000,
  })

  return (
    <div className="bg-surface-800 border border-surface-700/60 rounded-2xl p-6">
      <div className="flex items-center justify-between mb-5">
        <h2 className="text-white font-display font-semibold text-base">Top Products</h2>
        <Link to="/products" className="text-xs text-brand-400 hover:underline font-semibold">View all →</Link>
      </div>

      {isLoading ? (
        <div className="space-y-3">
          {[...Array(5)].map((_, i) => (
            <div key={i} className="h-10 bg-surface-700/40 rounded-xl animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="space-y-0.5">
          {products.map((p, i) => {
            const isTrending = (p.revenueGrowth ?? 0) >= 0
            const imgSrc = p.productImage ?? p.images?.[0]?.url ?? p.images?.[0] ?? null

            return (
              <div
                key={p.productId ?? i}
                className="flex items-center gap-3 py-3 border-b border-surface-700/40 last:border-0 hover:bg-surface-700/30 rounded-xl px-2 -mx-2 transition-colors group"
              >
                {/* Rank */}
                <span className="text-xs text-surface-500 w-5 text-center flex-shrink-0">
                  {i + 1}
                </span>

                {/* Thumbnail */}
                {imgSrc ? (
                  <img
                    src={imgSrc}
                    alt={p.productName}
                    className="w-8 h-8 rounded-lg object-cover flex-shrink-0 bg-surface-700"
                    onError={e => { e.currentTarget.style.display = 'none' }}
                  />
                ) : (
                  <div className="w-8 h-8 rounded-lg bg-surface-700 flex items-center justify-center flex-shrink-0">
                    <span className="text-surface-500 text-[10px] font-bold">{String(p.productName ?? '?').charAt(0)}</span>
                  </div>
                )}

                {/* Name */}
                <p className="text-sm font-semibold text-white flex-1 min-w-0 truncate group-hover:text-brand-300 transition-colors">
                  {p.productName ?? `Product ${i + 1}`}
                </p>

                {/* Revenue */}
                <span className="text-sm font-bold text-brand-300 flex-shrink-0">
                  {fmt(p.totalRevenue ?? 0)}
                </span>

                {/* Trend icon */}
                {isTrending
                  ? <ArrowTrendingUpIcon className="w-4 h-4 text-emerald-400 flex-shrink-0" />
                  : <ArrowTrendingDownIcon className="w-4 h-4 text-danger flex-shrink-0" />}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// Recent activity feed
// ─────────────────────────────────────────────────────────────
const DOT_COLORS = {
  order:   'bg-brand-400',
  payment: 'bg-emerald-400',
  alert:   'bg-amber-400',
  user:    'bg-blue-400',
}

// Fallback demo events until API returns real data
const DEMO_EVENTS = [
  { type: 'order',   text: 'New order #ORD-1827 placed',              createdAt: new Date(Date.now() - 2 * 60_000) },
  { type: 'payment', text: 'Payment ₹3,499 verified for #ORD-1826',  createdAt: new Date(Date.now() - 8 * 60_000) },
  { type: 'user',    text: 'New user registered: Priya M.',            createdAt: new Date(Date.now() - 15 * 60_000) },
  { type: 'alert',   text: 'Low stock alert: Wireless Earbuds (3 left)', createdAt: new Date(Date.now() - 32 * 60_000) },
  { type: 'order',   text: 'Order #ORD-1825 shipped via Blue Dart',   createdAt: new Date(Date.now() - 61 * 60_000) },
]

function ActivityFeed() {
  const { data: events = DEMO_EVENTS } = useQuery({
    queryKey: ['recent-activity'],
    queryFn:  () => dashboardApi.getRecentActivity?.() ?? Promise.resolve(DEMO_EVENTS),
    staleTime: 30_000,
    refetchInterval: 30_000,
  })

  return (
    <div className="bg-surface-800 border border-surface-700/60 rounded-2xl p-6">
      <div className="flex items-center justify-between mb-5">
        <h2 className="text-white font-display font-semibold text-base">Recent Activity</h2>
        <span className="flex items-center gap-1.5 text-xs text-success">
          <span className="w-1.5 h-1.5 bg-success rounded-full animate-pulse" />
          Live
        </span>
      </div>

      <div className="space-y-0.5">
        {events.slice(0, 6).map((ev, i) => (
          <div
            key={i}
            className="flex items-start gap-3 py-2.5 border-b border-surface-700/30 last:border-0"
          >
            <span className={`w-2 h-2 rounded-full mt-1.5 flex-shrink-0 ${DOT_COLORS[ev.type] ?? 'bg-surface-400'}`} />
            <p className="text-sm text-surface-300 flex-1 leading-relaxed">{ev.text}</p>
            <span className="text-xs text-surface-500 flex-shrink-0 ml-2 mt-0.5 whitespace-nowrap">
              {formatDistanceToNow(new Date(ev.createdAt), { addSuffix: true })}
            </span>
          </div>
        ))}
      </div>
    </div>
  )
}

// ─────────────────────────────────────────────────────────────
// Main dashboard
// ─────────────────────────────────────────────────────────────
export default function Dashboard() {
  const { data: overview, isLoading } = useQuery({
    queryKey: ['dashboard-overview'],
    queryFn:  dashboardApi.getOverview,
    staleTime: 30_000,
    refetchInterval: 30_000,
  })

  // Build last-7 sparkline arrays from overview trends (fallback: random demo data)
  const makeSparkData = useCallback(seed =>
    overview?.sparklines?.[seed] ??
    Array.from({ length: 7 }, (_, i) => 30 + Math.sin(i + seed) * 20 + i * 3)
  , [overview])

  const kpis = [
    {
      label:        'Today Revenue',
      value:        fmt(overview?.todayRevenue ?? 0),
      change:       overview?.revenueGrowthPct ?? 0,
      icon:         CurrencyRupeeIcon,
      iconGradient: 'bg-gradient-brand',
      lineColor:    CHART_COLORS.brand,
      sparkData:    makeSparkData(0),
      delay:        0,
    },
    {
      label:        'Today Orders',
      value:        (overview?.todayOrders ?? 0).toLocaleString(),
      change:       overview?.orderGrowthPct ?? 0,
      icon:         ShoppingBagIcon,
      iconGradient: 'bg-gradient-to-br from-violet-500 to-purple-700',
      lineColor:    CHART_COLORS.violet,
      sparkData:    makeSparkData(1),
      delay:        75,
    },
    {
      label:        'Active Users',
      value:        (overview?.activeUsers ?? overview?.totalUsers ?? 0).toLocaleString(),
      change:       overview?.userGrowthPct ?? 0,
      icon:         UsersIcon,
      iconGradient: 'bg-gradient-to-br from-emerald-500 to-teal-600',
      lineColor:    CHART_COLORS.emerald,
      sparkData:    makeSparkData(2),
      delay:        150,
    },
    {
      label:        'Pending Orders',
      value:        (overview?.pendingOrders ?? 0).toLocaleString(),
      change:       undefined,
      icon:         ClockIcon,
      iconGradient: 'bg-gradient-to-br from-amber-400 to-orange-500',
      lineColor:    CHART_COLORS.amber,
      sparkData:    makeSparkData(3),
      delay:        225,
    },
  ]

  return (
    <div className="space-y-6 relative">

      {/* Live indicator */}
      <div className="absolute top-0 right-0">
        <LiveIndicator />
      </div>

      {/* ── KPI Row ──────────────────────────────────────── */}
      {isLoading ? (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-36 bg-surface-800 rounded-2xl animate-pulse" />
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 pt-6">
          {kpis.map(k => <KpiCard key={k.label} {...k} />)}
        </div>
      )}

      {/* ── Charts Row ───────────────────────────────────── */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <RevenueChart />
        <OrderStatusChart />
      </div>

      {/* ── Bottom Row ───────────────────────────────────── */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <TopProducts />
        <ActivityFeed />
      </div>
    </div>
  )
}
