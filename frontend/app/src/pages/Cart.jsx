import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useCartStore } from '@/store/cartStore'
import toast from 'react-hot-toast'
import {
  TrashIcon, PlusIcon, MinusIcon, ShoppingBagIcon,
  LockClosedIcon, TruckIcon, ArrowPathIcon, CheckCircleIcon,
} from '@heroicons/react/24/outline'

const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'
const FREE_SHIP_THRESHOLD = 499

const fmt = n =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency', currency: 'INR', maximumFractionDigits: 0,
  }).format(n)

const imgSrc = img => img?.url ?? img ?? '/placeholder.jpg'

// ── Razorpay badge SVG ────────────────────────────────────────
function RazorpayBadge() {
  return (
    <span className="flex items-center gap-1 text-surface-400 text-xs">
      <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" fill="currentColor">
        <path d="M14.8 2L9 14.5h4.3L10.5 22l9.5-11H16L20 2z" />
      </svg>
      Razorpay
    </span>
  )
}

// ── Empty State ───────────────────────────────────────────────
function EmptyCart() {
  return (
    <div className="min-h-[60vh] flex flex-col items-center justify-center gap-4 animate-fade-up">
      <ShoppingBagIcon className="w-20 h-20 text-surface-200 animate-float mx-auto" />
      <div className="text-center">
        <p className="font-display text-xl font-bold text-surface-700">Your cart feels lonely</p>
        <p className="text-sm text-surface-400 mt-1">Find something you love</p>
      </div>
      <a href={STOREFRONT} target="_blank" rel="noreferrer" className="btn-gold">
        Start Shopping
      </a>
      {/* Trust pills */}
      <div className="flex gap-2 flex-wrap justify-center mt-2">
        {[
          { icon: LockClosedIcon, label: 'Secure Checkout' },
          { icon: TruckIcon,      label: 'Free ₹499+'      },
          { icon: ArrowPathIcon,  label: '7-day Returns'   },
        ].map(({ icon: Icon, label }) => (
          <div
            key={label}
            className="bg-surface-50 border border-surface-100 rounded-full px-4 py-1.5 flex items-center gap-1.5 text-xs text-surface-500"
          >
            <Icon className="w-3 h-3 text-brand-600" />
            {label}
          </div>
        ))}
      </div>
    </div>
  )
}

// ── Cart Item Card ────────────────────────────────────────────
function CartItem({ item, onUpdate, onRemove }) {
  const price      = item.salePrice  ?? item.basePrice
  const isSale     = !!item.salePrice && item.salePrice < item.basePrice
  const lineTotal  = price * item.quantity
  const stock      = item.stock ?? 99
  const nearLimit  = item.quantity >= stock - 2 && stock < 99

  return (
    <div className="card card-hover p-4 sm:p-5 flex gap-4 mb-3 animate-fade-up">
      {/* Product image */}
      <a href={item.productUrl ?? STOREFRONT} target="_blank" rel="noreferrer">
        <img
          src={imgSrc(item.images?.[0])}
          alt={item.name}
          className="w-24 h-24 rounded-xl object-cover flex-shrink-0 cursor-pointer hover:opacity-90 transition-opacity"
          onError={e => { e.currentTarget.src = '/placeholder.jpg' }}
        />
      </a>

      {/* Details */}
      <div className="flex-1 min-w-0">
        <p className="font-display font-semibold text-sm text-surface-900 line-clamp-2">{item.name}</p>
        {item.variant && (
          <span className="badge-brand text-xs mt-1 inline-flex">{item.variant}</span>
        )}

        {/* Price */}
        <div className="flex items-baseline gap-2 mt-1.5">
          <span className={`font-display font-bold text-lg ${isSale ? 'text-danger' : 'text-surface-900'}`}>
            {fmt(lineTotal)}
          </span>
          {isSale && (
            <span className="price-original">{fmt(item.basePrice * item.quantity)}</span>
          )}
        </div>

        {/* Qty stepper + remove */}
        <div className="flex items-center mt-3 gap-3">
          <div className="flex items-center border border-surface-200 rounded-full overflow-hidden">
            <button
              onClick={() => onUpdate(item.key, item.quantity - 1)}
              disabled={item.quantity <= 1}
              className="w-9 h-9 flex items-center justify-center hover:bg-danger-light hover:text-danger transition-colors disabled:opacity-40"
            >
              <MinusIcon className="w-3.5 h-3.5" />
            </button>
            <span className="w-10 text-center font-bold font-mono text-sm select-none">
              {item.quantity}
            </span>
            <button
              onClick={() => onUpdate(item.key, item.quantity + 1)}
              disabled={item.quantity >= stock}
              className="w-9 h-9 flex items-center justify-center hover:bg-brand-50 hover:text-brand-600 transition-colors disabled:opacity-40"
            >
              <PlusIcon className="w-3.5 h-3.5" />
            </button>
          </div>

          {/* Near stock limit warning */}
          {nearLimit && (
            <span className="badge-yellow text-[10px]">
              Only {stock - item.quantity + 1} left!
            </span>
          )}

          {/* Remove button */}
          <button
            onClick={() => onRemove(item.key)}
            className="ml-auto p-2 rounded-xl text-surface-300 hover:text-danger hover:bg-danger-light transition-colors"
            aria-label="Remove item"
          >
            <TrashIcon className="w-4 h-4" />
          </button>
        </div>
      </div>
    </div>
  )
}

// ── Main Cart Page ────────────────────────────────────────────
export default function CartPage() {
  const { items, updateQty, removeItem, clearCart } = useCartStore()
  const [coupon,        setCoupon]        = useState('')
  const [discount,      setDiscount]      = useState(0)
  const [couponApplied, setCouponApplied] = useState(false)
  const [couponError,   setCouponError]   = useState('')

  const subtotal    = items.reduce((s, i) => s + (i.salePrice ?? i.basePrice) * i.quantity, 0)
  const shippingFee = subtotal >= FREE_SHIP_THRESHOLD ? 0 : 49
  const tax         = Math.round((subtotal - discount) * 0.18)
  const total       = subtotal - discount + shippingFee + tax
  const totalQty    = items.reduce((s, i) => s + i.quantity, 0)
  const progress    = Math.min((subtotal / FREE_SHIP_THRESHOLD) * 100, 100)

  function handleUpdate(key, qty) {
    if (qty < 1) { removeItem(key); return }
    updateQty(key, qty)
  }

  function handleClearAll() {
    if (window.confirm('Remove all items from your cart?')) {
      clearCart?.()
      toast.success('Cart cleared')
    }
  }

  function applyCoupon() {
    setCouponError('')
    const code = coupon.trim().toUpperCase()
    // Demo coupon logic — replace with real API call
    if (code === 'PERAXIS10') {
      const disc = Math.round(subtotal * 0.1)
      setDiscount(disc)
      setCouponApplied(true)
      toast.success(`Coupon applied! ₹${disc} off`)
    } else if (code === 'FIRST50') {
      setDiscount(50)
      setCouponApplied(true)
      toast.success('₹50 off applied!')
    } else {
      setCouponError('Invalid coupon code')
      setDiscount(0)
      setCouponApplied(false)
    }
  }

  if (items.length === 0) return <EmptyCart />

  return (
    <>
      <div className="max-w-5xl animate-fade-up">
        {/* Page header */}
        <div className="flex items-center justify-between mb-6">
          <h1 className="page-title flex items-center gap-3">
            Shopping Cart
            <span className="badge-gray font-medium">{totalQty} items</span>
          </h1>
          <button onClick={handleClearAll} className="btn-ghost text-sm">
            Clear all
          </button>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">

          {/* ── Left: cart items ──────────────────────────── */}
          <div className="lg:col-span-2">
            {items.map(item => (
              <CartItem
                key={item.key}
                item={item}
                onUpdate={handleUpdate}
                onRemove={removeItem}
              />
            ))}
          </div>

          {/* ── Right: order summary ──────────────────────── */}
          <div className="sticky top-24 space-y-4">
            <div className="card p-6 space-y-4">
              <h2 className="section-title">Order Summary</h2>

              {/* Shipping progress */}
              {subtotal < FREE_SHIP_THRESHOLD ? (
                <div>
                  <p className="text-sm text-surface-600 mb-2">
                    Add <span className="font-bold text-brand-600">₹{FREE_SHIP_THRESHOLD - subtotal}</span> more for FREE shipping 🚚
                  </p>
                  <div className="h-2 rounded-full bg-surface-100 overflow-hidden">
                    <div
                      className="h-full rounded-full transition-all duration-500 ease-out"
                      style={{
                        width: `${progress}%`,
                        background: 'linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%)',
                      }}
                    />
                  </div>
                </div>
              ) : (
                <div className="badge-green w-full justify-center py-2">
                  <CheckCircleIcon className="w-4 h-4" />
                  You qualify for FREE shipping!
                </div>
              )}

              {/* Line items */}
              <div className="space-y-2 text-sm">
                <div className="flex justify-between text-surface-600">
                  <span>Subtotal</span>
                  <span className="font-medium text-surface-900">{fmt(subtotal)}</span>
                </div>
                {couponApplied && (
                  <div className="flex justify-between text-emerald-600 font-semibold">
                    <span>Coupon ({coupon.toUpperCase()})</span>
                    <span>−{fmt(discount)}</span>
                  </div>
                )}
                <div className="flex justify-between text-surface-600">
                  <span>Shipping</span>
                  <span className={shippingFee === 0 ? 'text-emerald-600 font-semibold' : 'text-surface-900 font-medium'}>
                    {shippingFee === 0 ? 'FREE' : fmt(shippingFee)}
                  </span>
                </div>
                <div className="flex justify-between text-surface-600">
                  <span>GST (18%)</span>
                  <span className="font-medium text-surface-900">{fmt(tax)}</span>
                </div>
              </div>

              {/* Coupon input */}
              <div className="space-y-1.5">
                <div className="flex gap-2">
                  <input
                    value={coupon}
                    onChange={e => { setCoupon(e.target.value); setCouponError('') }}
                    onKeyDown={e => e.key === 'Enter' && applyCoupon()}
                    placeholder="Coupon code"
                    className="input text-sm flex-1"
                    disabled={couponApplied}
                  />
                  {couponApplied ? (
                    <button
                      onClick={() => { setDiscount(0); setCouponApplied(false); setCoupon('') }}
                      className="btn-secondary text-sm px-3"
                    >
                      Remove
                    </button>
                  ) : (
                    <button onClick={applyCoupon} className="btn-secondary text-sm px-3">
                      Apply
                    </button>
                  )}
                </div>
                {couponError && <p className="text-danger text-xs">{couponError}</p>}
              </div>

              {/* Divider + total */}
              <div className="border-t border-surface-100 pt-3 flex items-baseline justify-between">
                <span className="text-surface-700 font-semibold">Total</span>
                <span className="font-display text-2xl font-bold text-surface-900">{fmt(total)}</span>
              </div>

              {/* Checkout CTA */}
              <Link
                to="/checkout"
                className="btn-primary-lg w-full py-4 justify-center"
              >
                Proceed to Checkout →
              </Link>

              {/* Trust row */}
              <div className="flex items-center justify-center gap-4 pt-1">
                <span className="flex items-center gap-1 text-xs text-surface-400">
                  <LockClosedIcon className="w-3 h-3 text-surface-400" />
                  SSL Secured
                </span>
                <span className="w-px h-3 bg-surface-200" />
                <RazorpayBadge />
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* ── Mobile bottom checkout bar ──────────────────────── */}
      <div className="lg:hidden fixed bottom-0 left-0 right-0 z-40 bg-white border-t border-surface-100 px-4 py-3"
           style={{ paddingBottom: 'env(safe-area-inset-bottom)' }}>
        <div className="flex items-center justify-between gap-4">
          <div>
            <p className="text-xs text-surface-500">Total</p>
            <p className="font-display font-bold text-xl text-surface-900">{fmt(total)}</p>
          </div>
          <Link to="/checkout" className="btn-primary">
            Checkout →
          </Link>
        </div>
      </div>
    </>
  )
}
