import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useParams, useNavigate, Link } from 'react-router-dom'
import { useState } from 'react'
import { ordersApi } from '../api'
import StatusBadge from '../components/ui/StatusBadge'
import toast from 'react-hot-toast'
import { ArrowLeftIcon } from '@heroicons/react/24/outline'
import ConfirmDialog from '../components/ui/ConfirmDialog'

const ORDER_STATUSES = ['PENDING','CONFIRMED','PROCESSING','SHIPPED','DELIVERED','CANCELLED']

export default function OrderDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [newStatus, setNewStatus] = useState('')
  const [trackingNumber, setTrackingNumber] = useState('')
  const [trackingUrl, setTrackingUrl] = useState('')
  const [refundAmount, setRefundAmount] = useState('')
  const [refundReason, setRefundReason] = useState('')
  const [confirmRefund, setConfirmRefund] = useState(false)

  const { data: order, isLoading } = useQuery({
    queryKey: ['order', id],
    queryFn: () => ordersApi.get(id),
  })

  const statusMutation = useMutation({
    mutationFn: () => ordersApi.updateStatus(id, { status: newStatus, trackingNumber, trackingUrl }),
    onSuccess: () => { toast.success('Order status updated'); qc.invalidateQueries(['order', id]) },
    onError: () => toast.error('Failed to update status'),
  })

  const refundMutation = useMutation({
    mutationFn: () => ordersApi.refund(id, { amount: parseFloat(refundAmount), reason: refundReason }),
    onSuccess: () => { toast.success('Refund initiated'); setConfirmRefund(false); qc.invalidateQueries(['order', id]) },
    onError: () => toast.error('Refund failed'),
  })

  if (isLoading) return <div className="animate-pulse space-y-4">
    {[120,80,200].map((h,i) => <div key={i} style={{height:h}} className="bg-surface-200 dark:bg-surface-700 rounded-2xl" />)}
  </div>
  if (!order) return <div className="text-center py-20"><p className="text-surface-400">Order not found</p></div>

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="btn-secondary py-2">
          <ArrowLeftIcon className="w-4 h-4" /> Back
        </button>
        <div>
          <h1 className="section-title">Order #{order.orderNumber}</h1>
          <p className="text-sm text-surface-400">{order.createdAt}</p>
        </div>
        <StatusBadge status={order.status} className="ml-auto" />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Order Summary */}
        <div className="card">
          <h2 className="section-title mb-4">Summary</h2>
          <div className="space-y-2 text-sm">
            {[
              ['Subtotal',  `₹${Number(order.subtotal ?? 0).toLocaleString()}`],
              ['Tax (GST)', `₹${Number(order.taxAmount ?? 0).toLocaleString()}`],
              ['Shipping',  `₹${Number(order.shippingAmount ?? 0).toLocaleString()}`],
              ['Discount',  `-₹${Number(order.discountAmount ?? 0).toLocaleString()}`],
            ].map(([k,v]) => (
              <div key={k} className="flex justify-between text-surface-600 dark:text-surface-400">
                <span>{k}</span><span>{v}</span>
              </div>
            ))}
            <div className="flex justify-between font-bold text-base border-t border-surface-100 dark:border-surface-700 pt-2">
              <span>Total</span>
              <span className="text-primary-600 dark:text-primary-400">₹{Number(order.totalAmount ?? 0).toLocaleString()}</span>
            </div>
          </div>
          {order.trackingNumber && (
            <div className="mt-4 p-3 bg-surface-50 dark:bg-surface-700 rounded-xl">
              <p className="text-xs text-surface-500">Tracking: <span className="font-medium">{order.trackingNumber}</span></p>
            </div>
          )}
        </div>

        {/* Update Status */}
        <div className="card">
          <h2 className="section-title mb-4">Update Status</h2>
          <div className="space-y-3">
            <div>
              <label className="label">New Status</label>
              <select value={newStatus} onChange={e => setNewStatus(e.target.value)} className="input">
                <option value="">Select status…</option>
                {ORDER_STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            <div>
              <label className="label">Tracking Number</label>
              <input value={trackingNumber} onChange={e => setTrackingNumber(e.target.value)} placeholder="e.g. 1Z999AA1" className="input" />
            </div>
            <div>
              <label className="label">Tracking URL</label>
              <input value={trackingUrl} onChange={e => setTrackingUrl(e.target.value)} placeholder="https://..." className="input" />
            </div>
            <button onClick={() => statusMutation.mutate()} disabled={!newStatus || statusMutation.isPending} className="btn-primary w-full justify-center">
              {statusMutation.isPending ? 'Updating…' : 'Update Status'}
            </button>
          </div>
        </div>
      </div>

      {/* Items */}
      <div className="card">
        <h2 className="section-title mb-4">Order Items</h2>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead><tr className="border-b border-surface-100 dark:border-surface-700">
              <th className="table-th">Product</th><th className="table-th">SKU</th>
              <th className="table-th text-right">Qty</th><th className="table-th text-right">Unit Price</th>
              <th className="table-th text-right">Total</th>
            </tr></thead>
            <tbody>
              {(order.items ?? []).map((item, i) => (
                <tr key={i} className="border-b border-surface-50 dark:border-surface-700/50 last:border-0">
                  <td className="table-td font-medium">{item.productName || item.name}</td>
                  <td className="table-td text-surface-400">{item.sku}</td>
                  <td className="table-td text-right">{item.qty ?? item.quantity}</td>
                  <td className="table-td text-right">₹{Number(item.unitPrice).toLocaleString()}</td>
                  <td className="table-td text-right font-semibold">₹{Number(item.total ?? item.totalPrice).toLocaleString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Refund */}
      <div className="card border-red-100 dark:border-red-900/30">
        <h2 className="section-title mb-4 text-red-600 dark:text-red-400">Initiate Refund</h2>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Amount (₹)</label>
            <input type="number" value={refundAmount} onChange={e => setRefundAmount(e.target.value)} placeholder="0.00" className="input" />
          </div>
          <div>
            <label className="label">Reason</label>
            <input value={refundReason} onChange={e => setRefundReason(e.target.value)} placeholder="Defective product..." className="input" />
          </div>
        </div>
        <button onClick={() => setConfirmRefund(true)} disabled={!refundAmount} className="btn-danger mt-3">
          Initiate Refund
        </button>
      </div>

      <ConfirmDialog
        isOpen={confirmRefund}
        title="Confirm Refund"
        message={`Refund ₹${refundAmount} for order #${order.orderNumber}? This cannot be undone.`}
        confirmLabel="Initiate Refund"
        onConfirm={() => refundMutation.mutate()}
        onCancel={() => setConfirmRefund(false)}
      />
    </div>
  )
}
