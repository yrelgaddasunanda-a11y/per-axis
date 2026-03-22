import { useCartStore } from '@/store/cartStore'
import { useWishlistStore } from '@/store/wishlistStore'
import { HeartIcon } from '@heroicons/react/24/outline'
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid'
import toast from 'react-hot-toast'

const STOREFRONT = import.meta.env.VITE_STOREFRONT_URL || 'https://peraxis.vaddinaveenkumar.dev'
const fmt = n => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)
const imgSrc = img => img?.url ?? img ?? '/placeholder.jpg'

// ── Product card ──────────────────────────────────────────────
function WishCard({ product, onRemove, onAddToCart }) {
  const id        = product.id ?? product._id
  const image     = imgSrc(product.images?.[0])
  const price     = product.salePrice ?? product.basePrice
  const isSale    = !!product.salePrice && product.salePrice < product.basePrice
  const outOfStock = product.stock === 0

  return (
    <div className="card overflow-hidden group cursor-pointer card-hover animate-fade-up">
      {/* Image container */}
      <div className="aspect-square overflow-hidden bg-surface-50 relative">
        <img
          src={image}
          alt={product.name}
          className="w-full h-full object-cover group-hover:scale-110 transition-transform duration-500"
          onError={e => { e.currentTarget.src = '/placeholder.jpg' }}
        />

        {/* Remove from wishlist */}
        <button
          onClick={e => { e.stopPropagation(); onRemove(id) }}
          className="absolute top-2 right-2 w-7 h-7 bg-white rounded-full flex items-center justify-center shadow-sm hover:scale-110 transition-transform"
          aria-label="Remove from wishlist"
        >
          <HeartSolid className="w-4 h-4 text-danger" />
        </button>

        {/* Out of stock overlay */}
        {outOfStock && (
          <div className="absolute inset-0 bg-surface-900/50 flex items-center justify-center">
            <span className="text-white text-sm font-bold tracking-wide">Out of Stock</span>
          </div>
        )}

        {/* Add to Cart overlay (slides up on hover) */}
        {!outOfStock && (
          <button
            onClick={e => { e.stopPropagation(); onAddToCart(product, id) }}
            className="absolute bottom-0 left-0 right-0 translate-y-full group-hover:translate-y-0 transition-transform duration-200 bg-brand-600 hover:bg-brand-700 text-white text-sm font-semibold py-3 text-center"
          >
            Add to Cart
          </button>
        )}
      </div>

      {/* Info */}
      <div className="p-3">
        {product.brand && (
          <p className="text-2xs font-bold text-surface-400 uppercase tracking-widest truncate">
            {product.brand}
          </p>
        )}
        <p className="font-display font-semibold text-sm text-surface-900 line-clamp-2 mt-0.5 leading-snug">
          {product.name}
        </p>
        <div className="flex items-baseline gap-1.5 mt-1">
          <span className={`font-display font-bold ${isSale ? 'price-sale' : 'price'}`}>
            {fmt(price)}
          </span>
          {isSale && product.basePrice && (
            <span className="price-original">{fmt(product.basePrice)}</span>
          )}
        </div>
      </div>
    </div>
  )
}

// ── Empty state ───────────────────────────────────────────────
function EmptyWishlist() {
  return (
    <div className="min-h-[60vh] flex flex-col items-center justify-center gap-4 animate-fade-up">
      <HeartIcon className="w-16 h-16 text-surface-200 animate-float" />
      <div className="text-center">
        <p className="font-display text-xl font-bold text-surface-700">Your wishlist is empty</p>
        <p className="text-sm text-surface-400 mt-1">Save items you love for later</p>
      </div>
      <a href={STOREFRONT} target="_blank" rel="noreferrer" className="btn-gold mt-1">
        Start Exploring
      </a>
    </div>
  )
}

export default function WishlistPage() {
  const { items, removeItem }  = useWishlistStore()
  const { addItem }            = useCartStore()

  if (items.length === 0) return <EmptyWishlist />

  function handleAddToCart(product, id) {
    addItem(product, 1)
    removeItem(id)
    toast.success('Moved to cart!')
  }

  function handleRemove(id) {
    removeItem(id)
    toast.success('Removed from wishlist')
  }

  return (
    <div className="max-w-5xl animate-fade-up">
      {/* Header */}
      <div className="flex items-center justify-between mb-6">
        <h1 className="page-title flex items-center gap-3">
          My Wishlist
          <span className="badge-brand font-medium">
            {items.length} {items.length === 1 ? 'item' : 'items'}
          </span>
        </h1>
        <a
          href={STOREFRONT}
          target="_blank"
          rel="noreferrer"
          className="btn-ghost text-sm hidden sm:flex"
        >
          Browse more →
        </a>
      </div>

      {/* Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
        {items.map(product => (
          <WishCard
            key={product.id ?? product._id}
            product={product}
            onRemove={handleRemove}
            onAddToCart={handleAddToCart}
          />
        ))}
      </div>
    </div>
  )
}
