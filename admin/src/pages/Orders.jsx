import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { format } from 'date-fns'
import { ordersApi } from '../api'
import toast from 'react-hot-toast'
import {
  MagnifyingGlassIcon, ArrowDownTrayIcon, EyeIcon,
  ArrowPathIcon, XCircleIcon,
} from '@heroicons/react/24/outline'

const STATUS_TABS = ['All', 'PENDING', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED']

const STATUS_BADGE = {
  PENDING:    'badge-yellow',
  PROCESSING: 'badge-blue',
  SHIPPED:    'badge-blue',
  DELIVERED:  'badge-green',
  CANCELLED:  'badge-gray',
  REFUNDED:   'badge-gray',
}

const PAYMENT_DOT = {
  PAID:    'bg-emerald-400',
  PENDING: 'bg-amber-400',
  FAILED:  'bg-danger',
  REFUNDED:'bg-surface-400',
}

const fmt = v => `₹${Number(v ?? 0).toLocaleString('en-IN')}`
const imgSrc = img => img?.url ?? img ?? null

function CustomerCell({ order }) {
  const name    = order.customerName ?? order.userName ?? `User #${String(order.userId ?? '?').slice(-4)}`
  const email   = order.customerEmail ?? order.userEmail ?? ''
  const initial = name.charAt(0).toUpperCase()

  return (
    <div className="flex items-center gap-2.5">
      <div className="w-8 h-8 rounded-full bg-gradient-to-br from-brand-500 to-violet-600 flex items-center justify-center text-white text-xs font-bold flex-shrink-0">
        {initial}
      </div>
      <div className="min-w-0">
        <p className="text-sm font-semibold text-white truncate max-w-[120px]">{name}</p>
        {email && <p className="text-xs text-surface-400 truncate max-w-[120px]">{email}</p>}
      </div>
    </div>
  )
}

function ItemThumbs({ items = [] }) {
  const visible = items.slice(0, 4)
  const extra   = items.length - 4
  return (
    <div className="flex items-center -space-x-1.5">
      {visible.map((item, i) => {
        const src = imgSrc(item.productImage ?? item.images?.[0])
        return src ? (
          <img key={i} src={src} alt="" onError={e => e.currentTarget.style.display='none'}
            className="w-7 h-7 rounded-lg object-cover border-2 border-surface-800 flex-shrink-0" />
        ) : (
          <div key={i} className="w-7 h-7 rounded-lg border-2 border-surface-800 bg-surface-600 flex items-center justify-center text-[9px] text-surface-400 font-bold flex-shrink-0">
            {String(item.productName ?? '?').charAt(0)}
          </div>
        )
      })}
      {extra > 0 && (
        <div className="w-7 h-7 rounded-lg border-2 border-surface-800 bg-surface-600 flex items-center justify-center text-[9px] text-surface-400 font-bold flex-shrink-0">
          +{extra}
        </div>
      )}
    </div>
  )
}

export default function AdminOrders() {
  const [activeTab, setActiveTab] = useState('All')
  const [search, setSearch]       = useState('')
  const [page, setPage]           = useState(0)
  const qc = useQueryClient()

  const params = {
    page, size: 20,
    ...(activeTab !== 'All' && { status: activeTab }),
    ...(search && { search }),
    sort: 'createdAt,desc',
  }

  const { data, isLoading } = useQuery({
    queryKey:  ['admin-orders', params],
    queryFn:   () => ordersApi.list(params),
    staleTime: 30_000,
    refetchInterval: 30_000,
  })

  const orders   = data?.content ?? []
  const total    = data?.totalElements ?? 0
  const maxPage  = data?.totalPages ?? 1

  const cancelOrder = useMutation({
    mutationFn: id => ordersApi.cancel?.(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['admin-orders'] }); toast.success('Order cancelled') },
    onError: () => toast.error('Could not cancel order'),
  })

  async function exportCsv() {
    try {
      const blob = await ordersApi.exportCsv?.({ status: activeTab !== 'All' ? activeTab : undefined })
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url; a.download = 'orders.csv'; a.click()
      URL.revokeObjectURL(url)
    } catch { toast.error('Export failed') }
  }

  return (
    <div className="space-y-5">

      {/* Header */}
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <h1 className="font-display text-xl font-bold text-white flex items-center gap-3">
          Orders
          <span className="badge-gray">{total.toLocaleString()}</span>
        </h1>
        <button onClick={exportCsv} className="btn-secondary text-sm">
          <ArrowDownTrayIcon className="w-4 h-4" />
          Export CSV
        </button>
      </div>

      {/* Search + Status tabs row */}
      <div className="flex gap-3 flex-wrap items-center">
        <div className="relative">
          <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-500 pointer-events-none" />
          <input
            value={search}
            onChange={e => { setSearch(e.target.value); setPage(0) }}
            placeholder="Search order #, customer…"
            className="pl-9 pr-4 h-9 bg-surface-700 border border-surface-600 text-white placeholder-surface-500 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-brand-500 w-60 transition-all"
          />
        </div>
        <div className="flex gap-1.5 flex-wrap">
          {STATUS_TABS.map(tab => (
            <button
              key={tab}
              onClick={() => { setActiveTab(tab); setPage(0) }}
              className={`rounded-full px-4 py-1.5 text-sm font-semibold whitespace-nowrap transition-all ${
                tab === activeTab
                  ? 'bg-brand-600 text-white shadow-glow-sm'
                  : 'bg-surface-700 text-surface-400 hover:text-white hover:bg-surface-600'
              }`}
            >
              {tab.charAt(0) + tab.slice(1).toLowerCase()}
            </button>
          ))}
        </div>
      </div>

      {/* Table */}
      <div className="w-full bg-surface-800 border border-surface-700/60 rounded-2xl overflow-hidden">
        {isLoading ? (
          <div className="space-y-px">
            {[...Array(8)].map((_, i) => (
              <div key={i} className="h-[68px] bg-surface-700/30 animate-pulse" />
            ))}
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead>
                  <tr className="border-b border-surface-700">
                    {['Order #', 'Customer', 'Items', 'Total', 'Payment', 'Status', 'Date', ''].map(h => (
                      <th key={h} className="text-left px-4 py-3 text-[10px] uppercase tracking-widest text-surface-400 font-semibold whitespace-nowrap">
                        {h}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {orders.length === 0 && (
                    <tr>
                      <td colSpan={8} className="py-16 text-center text-surface-500 text-sm">
                        No orders found
                      </td>
                    </tr>
                  )}
                  {orders.map(o => {
                    const id           = o.id ?? o._id
                    const badge        = STATUS_BADGE[o.status] ?? 'badge-gray'
                    const payDot       = PAYMENT_DOT[o.paymentStatus ?? 'PENDING'] ?? 'bg-surface-400'
                    const cancellable  = ['PENDING', 'PROCESSING'].includes(o.status)

                    return (
                      <tr key={id} className="border-b border-surface-700/40 hover:bg-surface-700/30 transition-colors group">

                        {/* Order # */}
                        <td className="px-4 py-3.5">
                          <Link to={`/orders/${id}`} className="font-mono text-sm text-brand-300 hover:text-brand-200 hover:underline">
                            #{o.orderNumber ?? String(id).slice(-8).toUpperCase()}
                          </Link>
                        </td>

                        {/* Customer */}
                        <td className="px-4 py-3.5">
                          <CustomerCell order={o} />
                        </td>

                        {/* Item thumbnails */}
                        <td className="px-4 py-3.5">
                          <ItemThumbs items={o.items ?? []} />
                        </td>

                        {/* Total */}
                        <td className="px-4 py-3.5">
                          <span className="font-bold text-white text-sm">{fmt(o.totalAmount)}</span>
                        </td>

                        {/* Payment method */}
                        <td className="px-4 py-3.5">
                          <div className="flex items-center gap-1.5">
                            <span className={`w-2 h-2 rounded-full ${payDot} flex-shrink-0`} />
                            <span className="text-xs text-surface-400 capitalize">
                              {(o.paymentMethod ?? o.paymentStatus ?? 'Pending').toLowerCase().replace(/_/g, ' ')}
                            </span>
                          </div>
                        </td>

                        {/* Status */}
                        <td className="px-4 py-3.5">
                          <span className={badge}>
                            {o.status?.charAt(0) + o.status?.slice(1).toLowerCase()}
                          </span>
                        </td>

                        {/* Date */}
                        <td className="px-4 py-3.5">
                          <span className="text-xs text-surface-400 whitespace-nowrap">
                            {o.createdAt ? format(new Date(o.createdAt), 'dd MMM, h:mm a') : '—'}
                          </span>
                        </td>

                        {/* Actions */}
                        <td className="px-4 py-3.5">
                          <div className="flex items-center gap-1.5 opacity-0 group-hover:opacity-100 transition-opacity">
                            <Link to={`/orders/${id}`} className="btn-icon text-brand-400 hover:bg-brand-500/10" title="View">
                              <EyeIcon className="w-4 h-4" />
                            </Link>
                            <button
                              onClick={() => toast('Status update coming soon')}
                              className="btn-icon text-surface-400 hover:text-white"
                              title="Update status"
                            >
                              <ArrowPathIcon className="w-4 h-4" />
                            </button>
                            {cancellable && (
                              <button
                                onClick={() => { if (window.confirm('Cancel this order?')) cancelOrder.mutate(id) }}
                                className="btn-icon text-danger hover:bg-danger/10"
                                title="Cancel"
                              >
                                <XCircleIcon className="w-4 h-4" />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>

            {/* Pagination */}
            <div className="flex items-center justify-between px-4 py-3 border-t border-surface-700/40">
              <p className="text-sm text-surface-400">Page {page + 1} of {maxPage}</p>
              <div className="flex gap-2">
                <button disabled={page === 0} onClick={() => setPage(p => p - 1)}
                  className="h-8 px-3 rounded-lg bg-surface-700 border border-surface-600 text-surface-300 text-xs disabled:opacity-40 hover:border-brand-500 transition-colors">
                  ← Prev
                </button>
                <button disabled={page >= maxPage - 1} onClick={() => setPage(p => p + 1)}
                  className="h-8 px-3 rounded-lg bg-surface-700 border border-surface-600 text-surface-300 text-xs disabled:opacity-40 hover:border-brand-500 transition-colors">
                  Next →
                </button>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  )
}
