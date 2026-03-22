import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { format } from 'date-fns'
import api from '@/api/axios'
import toast from 'react-hot-toast'
import {
  ArrowLeftIcon, DocumentArrowDownIcon,
  TruckIcon, CheckCircleIcon, ExclamationCircleIcon,
} from '@heroicons/react/24/outline'
import PriceDisplay from '@/components/ui/PriceDisplay'

const STATUS_CLS = {
  PENDING:    'badge-yellow',
  PROCESSING: 'badge-blue',
  SHIPPED:    'badge-blue',
  DELIVERED:  'badge-green',
  CANCELLED:  'badge-red',
}

const TIMELINE = ['PENDING', 'PROCESSING', 'SHIPPED', 'DELIVERED']

const fmt = n =>
  new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)

export default function OrderDetailPage() {
  const { id }   = useParams()
  const navigate = useNavigate()
  const qc       = useQueryClient()

  const { data: order, isLoading } = useQuery({
    queryKey: ['order', id],
    queryFn:  () => api.get(`/api/orders/${id}`).then(r => r.data),
  })

  const cancel = useMutation({
    mutationFn: () => api.post(`/api/orders/${id}/cancel`),
    onSuccess: () => {
      toast.success('Order cancelled')
      qc.invalidateQueries({ queryKey: ['order', id] })
      qc.invalidateQueries({ queryKey: ['orders'] })
    },
    onError: () => toast.error('Could not cancel order'),
  })

  /* ── Loading skeleton ───────────────────────────────────── */
  if (isLoading) {
    return (
      <div className="max-w-3xl space-y-4">
        {[...Array(5)].map((_, i) => (
          <div key={i} className="skeleton h-16 rounded-2xl" />
        ))}
      </div>
    )
  }

  if (!order) {
    return (
      <div className="max-w-3xl">
        <button onClick={() => navigate('/orders')} className="btn-ghost flex items-center gap-2 text-sm mb-6">
          <ArrowLeftIcon className="w-4 h-4" /> Back to Orders
        </button>
        <div className="card p-10 text-center">
          <ExclamationCircleIcon className="w-12 h-12 text-danger mx-auto mb-3" />
          <p className="font-semibold text-surface-700">Order not found</p>
          <p className="text-sm text-surface-400 mt-1">This order may have been removed or you may not have access.</p>
        </div>
      </div>
    )
  }

  const stepIdx = TIMELINE.indexOf(order.status)
  const isCancelled = order.status === 'CANCELLED'

  return (
    <div className="max-w-3xl space-y-6">

      {/* Back */}
      <button
        onClick={() => navigate('/orders')}
        className="btn-ghost flex items-center gap-2 text-sm"
      >
        <ArrowLeftIcon className="w-4 h-4" />
        Back to Orders
      </button>

      {/* ── Header card ─────────────────────────────────────── */}
      <div className="card p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <p className="text-xs text-surface-400 font-mono mb-0.5">
            Order #{order.orderNumber ?? id.slice(-8).toUpperCase()}
          </p>
          <h1 className="page-title text-lg">
            {fmt(order.totalAmount ?? 0)}
          </h1>
          <p className="text-surface-400 text-xs mt-1">
            Placed on {order.createdAt && format(new Date(order.createdAt), 'dd MMMM yyyy, h:mm a')}
          </p>
        </div>
        <span className={STATUS_CLS[order.status] ?? 'badge-gray'}>
          {order.status}
        </span>
      </div>

      {/* ── Timeline ────────────────────────────────────────── */}
      {!isCancelled && (
        <div className="card p-6">
          <h2 className="section-title mb-6">Order Timeline</h2>
          <div className="flex items-center">
            {TIMELINE.map((step, i) => (
              <div key={step} className="flex items-center flex-1 last:flex-none">
                {/* Circle */}
                <div className={`w-9 h-9 rounded-full flex items-center justify-center flex-shrink-0 text-sm font-bold transition-colors ${
                  i < stepIdx  ? 'bg-success text-white'
                  : i === stepIdx ? 'bg-brand-600 text-white shadow-glow-sm'
                  : 'bg-surface-100 text-surface-400'
                }`}>
                  {i < stepIdx ? <CheckCircleIcon className="w-5 h-5" /> : i + 1}
                </div>
                {/* Label */}
                <span className={`ml-2 text-xs font-semibold whitespace-nowrap ${
                  i === stepIdx ? 'text-brand-600'
                  : i < stepIdx ? 'text-surface-500'
                  : 'text-surface-300'
                }`}>
                  {step.charAt(0) + step.slice(1).toLowerCase()}
                </span>
                {/* Connector */}
                {i < TIMELINE.length - 1 && (
                  <div className={`flex-1 h-0.5 mx-3 rounded-full ${
                    i < stepIdx ? 'bg-success' : 'bg-surface-200'
                  }`} />
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* ── Items ───────────────────────────────────────────── */}
      <div className="card p-0 overflow-hidden">
        <div className="px-6 py-4 border-b border-surface-100">
          <h2 className="section-title">Items Ordered</h2>
        </div>
        <div className="divide-y divide-surface-50">
          {(order.items ?? []).map((item, i) => (
            <div key={i} className="flex gap-4 p-5">
              {/* Thumbnail */}
              <div className="w-16 h-16 rounded-xl bg-surface-50 overflow-hidden flex-shrink-0">
                <img
                  src={item.image ?? item.imageUrl ?? '/placeholder.jpg'}
                  alt={item.name}
                  className="w-full h-full object-cover"
                  onError={e => { e.currentTarget.src = '/placeholder.jpg' }}
                />
              </div>
              {/* Info */}
              <div className="flex-1 min-w-0">
                <p className="font-semibold text-sm text-surface-900 truncate">{item.name}</p>
                {item.variant && (
                  <p className="text-xs text-surface-400 mt-0.5">{item.variant}</p>
                )}
                <p className="text-sm text-surface-500 mt-1">
                  Qty: {item.quantity} × {fmt(item.price)}
                </p>
              </div>
              {/* Subtotal */}
              <p className="font-bold text-sm text-surface-900 whitespace-nowrap">
                {fmt(item.price * item.quantity)}
              </p>
            </div>
          ))}
        </div>

        {/* Order total row */}
        <div className="px-6 py-4 border-t border-surface-100 flex justify-between items-center">
          <span className="text-sm font-semibold text-surface-600">Order Total</span>
          <PriceDisplay basePrice={order.totalAmount ?? 0} size="md" />
        </div>
      </div>

      {/* ── Shipping address ────────────────────────────────── */}
      {order.shippingAddress && (
        <div className="card p-6">
          <div className="flex items-center gap-2 mb-3">
            <TruckIcon className="w-5 h-5 text-brand-600" />
            <h2 className="section-title">Shipping Address</h2>
          </div>
          <div className="text-sm text-surface-600 leading-relaxed">
            <p className="font-semibold text-surface-900">{order.shippingAddress.fullName}</p>
            <p>{order.shippingAddress.addressLine1}</p>
            {order.shippingAddress.addressLine2 && <p>{order.shippingAddress.addressLine2}</p>}
            <p>{order.shippingAddress.city}, {order.shippingAddress.state} — {order.shippingAddress.pincode}</p>
            {order.shippingAddress.phone && <p className="mt-1 text-surface-400">📞 {order.shippingAddress.phone}</p>}
          </div>
        </div>
      )}

      {/* ── Actions ─────────────────────────────────────────── */}
      <div className="flex flex-wrap gap-3">
        {['PENDING', 'PROCESSING'].includes(order.status) && (
          <button
            onClick={() => {
              if (window.confirm('Cancel this order? This cannot be undone.')) cancel.mutate()
            }}
            disabled={cancel.isPending}
            className="btn-danger text-sm"
          >
            {cancel.isPending ? 'Cancelling…' : 'Cancel Order'}
          </button>
        )}
        <button
          onClick={() => window.open(`/api/orders/${id}/invoice`, '_blank')}
          className="btn-ghost text-sm flex items-center gap-2"
        >
          <DocumentArrowDownIcon className="w-4 h-4" />
          Download Invoice
        </button>
      </div>
    </div>
  )
}
