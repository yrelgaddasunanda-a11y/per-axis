import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, useSearchParams, useNavigate } from 'react-router-dom'
import { format } from 'date-fns'
import api from '@/api/axios'
import toast from 'react-hot-toast'
import {
  ShoppingBagIcon, TruckIcon, XCircleIcon, EyeIcon,
} from '@heroicons/react/24/outline'

const fmt = n => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)
const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'

const STATUS_BADGE = {
  PENDING:    'badge-yellow',
  PROCESSING: 'badge-blue',
  SHIPPED:    'badge-blue',
  DELIVERED:  'badge-green',
  CANCELLED:  'badge-gray',
  REFUNDED:   'badge-gray',
}

const STATUS_TABS = ['All', 'PENDING', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED']

const CANCELLABLE = new Set(['PENDING', 'PROCESSING'])
const TRACKABLE   = new Set(['SHIPPED', 'PROCESSING'])

function imgSrc(img) { return img?.url ?? img ?? '/placeholder.jpg' }

// ── Skeleton loader ───────────────────────────────────────────
function OrderSkeleton() {
  return (
    <div className="card p-5 mb-3 animate-pulse space-y-3">
      <div className="flex justify-between">
        <div className="h-4 w-28 skeleton rounded" />
        <div className="h-4 w-16 skeleton rounded" />
      </div>
      <div className="flex gap-1.5">
        {[...Array(3)].map((_, i) => <div key={i} className="w-9 h-9 skeleton rounded-lg" />)}
      </div>
      <div className="h-3 w-40 skeleton rounded" />
    </div>
  )
}

export default function OrdersPage() {
  const [params, setParams] = useSearchParams()
  const navigate            = useNavigate()
  const qc                  = useQueryClient()

  const activeStatus = params.get('status') || 'All'
  const page         = Number(params.get('page') ?? 0)

  const { data, isLoading } = useQuery({
    queryKey: ['orders', activeStatus, page],
    queryFn:  () => api.get('/api/orders', {
      params: {
        page, size: 10,
        ...(activeStatus !== 'All' && { status: activeStatus }),
        sort: 'createdAt,desc',
      }
    }).then(r => r.data),
  })

  const orders     = data?.content ?? []
  const totalPages = data?.totalPages ?? 1

  const cancelOrder = useMutation({
    mutationFn: id => api.post(`/api/orders/${id}/cancel`),
    onSuccess: () => {
      toast.success('Order cancelled')
      qc.invalidateQueries({ queryKey: ['orders'] })
    },
    onError: () => toast.error('Could not cancel order. Please try again.'),
  })

  function handleCancel(e, id) {
    e.preventDefault()
    if (!window.confirm('Cancel this order?')) return
    cancelOrder.mutate(id)
  }

  function setTab(s) {
    setParams({ status: s === 'All' ? '' : s, page: '0' })
  }

  // ── Empty state ───────────────────────────────────────────────
  const isEmpty = !isLoading && orders.length === 0

  return (
    <div className="max-w-4xl space-y-6 animate-fade-up">
      <h1 className="page-title">My Orders</h1>

      {/* Filter pill tabs */}
      <div className="flex gap-2 flex-wrap">
        {STATUS_TABS.map(s => {
          const isActive = s === activeStatus || (s === 'All' && !params.get('status'))
          return (
            <button
              key={s}
              onClick={() => setTab(s)}
              className={`rounded-full px-4 py-1.5 text-sm font-semibold transition-all duration-150 ${
                isActive
                  ? 'bg-brand-600 text-white shadow-glow-sm'
                  : 'bg-surface-100 text-surface-600 hover:bg-surface-200'
              }`}
            >
              {s.charAt(0) + s.slice(1).toLowerCase().replace(/_/g, ' ')}
            </button>
          )
        })}
      </div>

      {/* Order list */}
      {isLoading ? (
        [...Array(5)].map((_, i) => <OrderSkeleton key={i} />)
      ) : isEmpty ? (
        <div className="card p-12 text-center space-y-4">
          <ShoppingBagIcon className="w-14 h-14 text-surface-200 mx-auto animate-float" />
          <p className="font-display font-semibold text-surface-700 text-lg">No orders found</p>
          <p className="text-surface-400 text-sm">
            {activeStatus === 'All' ? "You haven't placed any orders yet." : `No ${activeStatus.toLowerCase()} orders.`}
          </p>
          <a href={STOREFRONT} target="_blank" rel="noreferrer" className="btn-gold inline-flex mt-1">
            Start Shopping
          </a>
        </div>
      ) : (
        <div>
          {orders.map(o => {
            const id         = o.id ?? o._id
            const badge      = STATUS_BADGE[o.status] ?? 'badge-gray'
            const cancellable = CANCELLABLE.has(o.status)
            const trackable   = TRACKABLE.has(o.status)
            // Mini product images (up to 4)
            const thumbs = (o.items ?? []).slice(0, 4)

            return (
              <div
                key={id}
                className="card card-hover p-5 mb-3 cursor-pointer"
                onClick={() => navigate(`/orders/${id}`)}
              >
                {/* Top row */}
                <div className="flex items-start justify-between gap-3 flex-wrap">
                  <div>
                    <p className="font-mono text-sm text-surface-600 font-medium">
                      #{o.orderNumber ?? String(id).slice(-8).toUpperCase()}
                    </p>
                    <p className="text-xs text-surface-400 mt-0.5">
                      {o.createdAt && format(new Date(o.createdAt), 'dd MMM yyyy, h:mm a')}
                    </p>
                  </div>
                  <div className="flex items-center gap-3">
                    <span className="font-display font-bold text-brand-700">
                      {fmt(o.totalAmount)}
                    </span>
                    <span className={badge}>
                      {o.status?.charAt(0) + o.status?.slice(1).toLowerCase()}
                    </span>
                  </div>
                </div>

                {/* Product thumbnails (overlapping) */}
                {thumbs.length > 0 && (
                  <div className="flex items-center mt-3 -space-x-2">
                    {thumbs.map((item, idx) => (
                      <img
                        key={idx}
                        src={imgSrc(item.productImage ?? item.images?.[0])}
                        alt={item.productName ?? item.name ?? ''}
                        className="w-9 h-9 rounded-lg object-cover border-2 border-white flex-shrink-0"
                        onError={e => { e.currentTarget.src = '/placeholder.jpg' }}
                      />
                    ))}
                    {(o.items?.length ?? 0) > 4 && (
                      <div className="w-9 h-9 rounded-lg border-2 border-white bg-surface-100 flex items-center justify-center text-[10px] font-bold text-surface-500">
                        +{o.items.length - 4}
                      </div>
                    )}
                  </div>
                )}

                {/* Actions */}
                <div className="flex gap-2 mt-4" onClick={e => e.stopPropagation()}>
                  <Link to={`/orders/${id}`} className="btn-ghost text-sm gap-1.5">
                    <EyeIcon className="w-4 h-4" />
                    View Details
                  </Link>
                  {trackable && (
                    <button className="btn-ghost text-sm gap-1.5 text-blue-600 hover:bg-blue-50">
                      <TruckIcon className="w-4 h-4" />
                      Track
                    </button>
                  )}
                  {cancellable && (
                    <button
                      onClick={e => handleCancel(e, id)}
                      disabled={cancelOrder.isPending}
                      className="btn-ghost text-sm gap-1.5 text-danger hover:bg-danger-light ml-auto"
                    >
                      <XCircleIcon className="w-4 h-4" />
                      Cancel
                    </button>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      )}

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex gap-2 justify-center flex-wrap">
          {[...Array(Math.min(totalPages, 8))].map((_, i) => (
            <button
              key={i}
              onClick={() => setParams({ page: String(i), status: activeStatus })}
              className={`w-10 h-10 rounded-xl text-sm font-semibold transition-colors ${
                i === page
                  ? 'bg-brand-600 text-white shadow-glow-sm'
                  : 'bg-white border border-surface-200 text-surface-600 hover:border-brand-400'
              }`}
            >
              {i + 1}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
