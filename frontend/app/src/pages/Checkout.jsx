import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import api from '@/api/axios'
import { useCartStore } from '@/store/cartStore'
import { useAuthStore } from '@/store/authStore'
import toast from 'react-hot-toast'
import {
  CheckIcon, CheckCircleIcon, MapPinIcon, ShieldCheckIcon,
} from '@heroicons/react/24/outline'

const fmt = n => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)

// ── Step indicator ────────────────────────────────────────────
const STEP_LABELS = ['Address', 'Review', 'Payment']

function StepIndicator({ step }) {
  return (
    <div className="flex items-center mb-8">
      {STEP_LABELS.map((label, i) => {
        const done   = i < step
        const active = i === step
        return (
          <div key={label} className="flex items-center flex-1 last:flex-none">
            <div className="flex flex-col items-center gap-1">
              <div className={`w-9 h-9 rounded-full flex items-center justify-center font-bold transition-all duration-300 ${
                done   ? 'bg-success text-white shadow-sm' :
                active ? 'bg-brand-600 text-white shadow-glow' :
                         'bg-surface-100 text-surface-400'
              }`}>
                {done ? <CheckIcon className="w-5 h-5" /> : i + 1}
              </div>
              <span className={`text-xs font-semibold whitespace-nowrap ${
                done   ? 'text-success' :
                active ? 'text-brand-700' :
                         'text-surface-400'
              }`}>{label}</span>
            </div>
            {i < STEP_LABELS.length - 1 && (
              <div className={`flex-1 h-0.5 mx-3 mb-4 transition-all duration-300 ${done ? '' : 'bg-surface-200'}`}
                style={done ? { background: 'linear-gradient(135deg,#4f46e5 0%,#7c3aed 100%)' } : {}} />
            )}
          </div>
        )
      })}
    </div>
  )
}

// ── Animated success checkmark SVG ────────────────────────────
function AnimatedCheck() {
  return (
    <svg viewBox="0 0 80 80" className="w-24 h-24 mx-auto" fill="none">
      <circle cx="40" cy="40" r="38" fill="#d1fae5" stroke="#10b981" strokeWidth="2" />
      <path
        d="M24 40 l12 12 20-22"
        stroke="#10b981"
        strokeWidth="4"
        strokeLinecap="round"
        strokeLinejoin="round"
        style={{
          strokeDasharray: 60,
          strokeDashoffset: 0,
          animation: 'drawCheck 0.6s ease-out 0.2s both',
        }}
      />
      <style>{`@keyframes drawCheck { from { stroke-dashoffset: 60 } to { stroke-dashoffset: 0 } }`}</style>
    </svg>
  )
}

// ── Address card ──────────────────────────────────────────────
function AddressCard({ addr, selected, onSelect }) {
  return (
    <div
      onClick={() => onSelect(addr)}
      className={`relative rounded-2xl p-4 cursor-pointer transition-all duration-150 ${
        selected
          ? 'border-2 border-brand-500 bg-brand-50'
          : 'border-2 border-surface-200 hover:border-brand-300 hover:bg-brand-50/30'
      }`}
    >
      {selected && (
        <CheckCircleIcon className="absolute top-3 right-3 w-5 h-5 text-brand-600" />
      )}
      <p className="font-semibold text-sm text-surface-900">
        {addr.name}
        {addr.isDefault && <span className="badge-green ml-2">Default</span>}
      </p>
      <p className="text-sm text-surface-500 mt-1">
        {addr.addressLine1}{addr.addressLine2 ? `, ${addr.addressLine2}` : ''}
      </p>
      <p className="text-sm text-surface-500">{addr.city}, {addr.state} — {addr.pincode}</p>
      <p className="text-xs text-surface-400 mt-0.5">{addr.phone}</p>
    </div>
  )
}

export default function CheckoutPage() {
  const [step, setStep]               = useState(0)
  const [selectedAddress, setAddr]    = useState(null)
  const [placedOrder, setPlacedOrder] = useState(null)
  const { items, clear }              = useCartStore()
  const { user }                      = useAuthStore()
  const navigate                      = useNavigate()

  const subtotal = items.reduce((s, i) => s + (i.salePrice ?? i.basePrice) * i.quantity, 0)
  const shipping = subtotal >= 499 ? 0 : 49
  const tax      = Math.round(subtotal * 0.18)
  const total    = subtotal + shipping + tax

  const { data: addresses = [] } = useQuery({
    queryKey: ['addresses'],
    queryFn:  () => api.get('/api/users/me/addresses').then(r => r.data?.content ?? r.data ?? []),
  })

  // Auto-select default address
  useEffect(() => {
    const def = addresses.find(a => a.isDefault) ?? addresses[0]
    if (def && !selectedAddress) setAddr(def)
  }, [addresses])

  // Confetti on success
  useEffect(() => {
    if (step === 3) {
      import('canvas-confetti').then(({ default: confetti }) => {
        confetti({
          particleCount: 100,
          spread: 70,
          origin: { y: 0.6 },
          colors: ['#4f46e5', '#7c3aed', '#d97706'],
        })
      }).catch(() => {/* canvas-confetti not installed — skip */})
    }
  }, [step])

  async function initiatePayment() {
    try {
      const { data: order } = await api.post('/api/payments/initiate', {
        amount:    total * 100,
        currency:  'INR',
        addressId: selectedAddress?.id,
        items:     items.map(i => ({ productId: i.productId, quantity: i.quantity, variant: i.variant })),
      })
      const options = {
        key:         import.meta.env.VITE_RAZORPAY_KEY_ID,
        amount:      order.amount,
        currency:    order.currency,
        name:        'Per-axis',
        description: 'Order Payment',
        order_id:    order.razorpayOrderId,
        prefill:     { name: `${user?.firstName ?? ''} ${user?.lastName ?? ''}`.trim(), email: user?.email, contact: user?.phone },
        theme:       { color: '#4f46e5' },
        handler: async (response) => {
          try {
            const { data: verified } = await api.post('/api/payments/verify', {
              razorpayOrderId:   response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            })
            clear?.()
            setPlacedOrder(verified.order ?? verified)
            setStep(3)
          } catch {
            toast.error('Payment verification failed. Please contact support.')
          }
        },
        modal: { ondismiss: () => { toast.error('Payment cancelled.'); setStep(1) } },
      }
      const rzp = new window.Razorpay(options)
      rzp.on('payment.failed', r => toast.error(`Payment failed: ${r.error.description}`))
      rzp.open()
    } catch {
      toast.error('Failed to initiate payment. Please try again.')
      setStep(1)
    }
  }

  // ── Success state ─────────────────────────────────────────────
  if (step === 3) {
    return (
      <div className="max-w-lg mx-auto text-center space-y-6 py-12 animate-fade-up">
        <AnimatedCheck />
        <h1 className="font-display text-4xl font-bold text-surface-900">Order Placed! 🎉</h1>
        <p className="text-surface-500">Your order has been placed and is being processed.</p>
        <div className="inline-block font-mono bg-brand-50 border border-brand-200 px-4 py-2 rounded-xl text-brand-700 font-semibold">
          #{placedOrder?.orderNumber ?? String(placedOrder?.id ?? '').slice(-8).toUpperCase()}
        </div>
        <div className="flex gap-3 justify-center flex-wrap">
          <button onClick={() => navigate(`/orders/${placedOrder?.id}`)} className="btn-primary">
            Track Order
          </button>
          <button onClick={() => navigate('/dashboard')} className="btn-secondary">
            Keep Shopping
          </button>
        </div>
      </div>
    )
  }

  return (
    <div className="max-w-3xl animate-fade-up">
      <h1 className="page-title mb-6">Checkout</h1>
      <StepIndicator step={step} />

      {/* ── Step 0: Address ──────────────────────────────── */}
      {step === 0 && (
        <div className="space-y-4">
          <h2 className="section-title">Select Delivery Address</h2>
          {addresses.map(addr => (
            <AddressCard
              key={addr.id}
              addr={addr}
              selected={selectedAddress?.id === addr.id}
              onSelect={setAddr}
            />
          ))}

          {/* Add address dashed card */}
          <Link
            to="/profile?tab=addresses"
            className="block border-2 border-dashed border-surface-200 hover:border-brand-400 hover:bg-brand-50/20 rounded-2xl p-4 text-center text-sm text-surface-400 hover:text-brand-600 transition-all duration-150 cursor-pointer"
          >
            <MapPinIcon className="w-5 h-5 mx-auto mb-1 opacity-50" />
            + Add new address
          </Link>

          {addresses.length === 0 && (
            <p className="text-surface-400 text-sm text-center">
              No saved addresses.{' '}
              <Link to="/profile" className="text-brand-600 underline">Add one in Profile →</Link>
            </p>
          )}

          <button
            onClick={() => {
              if (!selectedAddress) { toast.error('Please select a delivery address'); return }
              setStep(1)
            }}
            className="btn-primary-lg mt-2"
          >
            Continue to Review →
          </button>
        </div>
      )}

      {/* ── Step 1: Review ───────────────────────────────── */}
      {step === 1 && (
        <div className="space-y-4">
          <h2 className="section-title">Review Your Order</h2>

          {/* Items list */}
          <div className="card divide-y divide-surface-50 overflow-hidden">
            {items.map(item => (
              <div key={item.key} className="flex gap-4 p-4">
                <img
                  src={item.images?.[0]?.url ?? item.images?.[0] ?? '/placeholder.jpg'}
                  alt={item.name}
                  className="w-14 h-14 rounded-xl object-cover flex-shrink-0 bg-surface-50"
                />
                <div className="flex-1 min-w-0">
                  <p className="font-display font-semibold text-sm text-surface-900 line-clamp-1">{item.name}</p>
                  {item.variant && <span className="badge-brand text-xs mt-0.5 inline-flex">{item.variant}</span>}
                  <p className="text-sm font-medium text-surface-600 mt-1">
                    {fmt(item.salePrice ?? item.basePrice)} × {item.quantity}
                  </p>
                </div>
                <p className="font-display font-bold text-brand-700 text-sm flex-shrink-0">
                  {fmt((item.salePrice ?? item.basePrice) * item.quantity)}
                </p>
              </div>
            ))}
          </div>

          {/* Delivery address summary */}
          <div className="card p-4 flex gap-3">
            <MapPinIcon className="w-5 h-5 text-brand-600 flex-shrink-0 mt-0.5" />
            <div className="text-sm">
              <p className="font-semibold text-surface-900">Delivering to {selectedAddress?.name}</p>
              <p className="text-surface-500 mt-0.5">
                {selectedAddress?.addressLine1}, {selectedAddress?.city} {selectedAddress?.pincode}
              </p>
            </div>
          </div>

          {/* Price breakdown */}
          <div className="card p-5 space-y-2 text-sm">
            {[
              ['Subtotal',   fmt(subtotal)],
              ['Shipping',   shipping === 0 ? 'FREE' : fmt(shipping)],
              ['GST (18%)', fmt(tax)],
            ].map(([k, v]) => (
              <div key={k} className="flex justify-between text-surface-600">
                <span>{k}</span>
                <span className={`font-medium ${v === 'FREE' ? 'text-emerald-600' : 'text-surface-900'}`}>{v}</span>
              </div>
            ))}
            <div className="flex justify-between font-display font-bold text-base border-t border-surface-100 pt-2 mt-1">
              <span className="text-surface-900">Total</span>
              <span className="text-brand-700">{fmt(total)}</span>
            </div>
          </div>

          <div className="flex gap-3">
            <button onClick={() => setStep(0)} className="btn-ghost">← Back</button>
            <button
              onClick={() => { setStep(2); initiatePayment() }}
              className="btn-gold flex-1"
            >
              Pay {fmt(total)} →
            </button>
          </div>
        </div>
      )}

      {/* ── Step 2: Payment processing ───────────────────── */}
      {step === 2 && (
        <div className="text-center py-16 space-y-5 animate-fade-up">
          <div className="relative w-16 h-16 mx-auto">
            <div className="w-16 h-16 border-4 border-brand-100 rounded-full" />
            <div className="absolute inset-0 w-16 h-16 border-4 border-t-brand-600 border-r-transparent border-b-transparent border-l-transparent rounded-full animate-spin" />
          </div>
          <div>
            <p className="font-display font-semibold text-surface-900 text-lg">Opening payment window…</p>
            <p className="text-sm text-surface-400 mt-1">Complete your payment in the Razorpay window.</p>
          </div>
          <div className="flex items-center justify-center gap-2 text-xs text-surface-400">
            <ShieldCheckIcon className="w-4 h-4 text-emerald-500" />
            256-bit SSL encrypted — your data is safe
          </div>
          <button onClick={() => setStep(1)} className="btn-ghost text-sm">← Go back</button>
        </div>
      )}
    </div>
  )
}
