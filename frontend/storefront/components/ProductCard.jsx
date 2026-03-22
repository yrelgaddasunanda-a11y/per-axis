'use client'

import Image from 'next/image'
import Link from 'next/link'
import { useState } from 'react'
import { HeartIcon } from '@heroicons/react/24/outline'
import { HeartIcon as HeartSolid } from '@heroicons/react/24/solid'

const APP = process.env.NEXT_PUBLIC_APP_URL || ''

export default function ProductCard({ product, prefetch = true }) {
  const [wishlisted, setWishlisted] = useState(false)
  if (!product) return null

  const {
    slug, name, brand, images = [], basePrice, salePrice,
    averageRating = 0, totalReviews = 0, stock = 0,
    isOnSale, isNew,
  } = product

  const imgSrc  = images?.[0]?.url ?? images?.[0] ?? '/images/placeholder.jpg'
  const inStock = stock > 0
  const isSale  = isOnSale || (salePrice && salePrice < basePrice)

  function handleAddToCart(e) {
    e.preventDefault()
    if (!inStock) return
    // Redirect to app cart — replace with API call when available
    window.open(`${APP}/cart?add=${encodeURIComponent(slug)}`, '_self')
  }

  function handleWishlist(e) {
    e.preventDefault()
    setWishlisted(w => !w)
    window.open(`${APP}/wishlist?add=${encodeURIComponent(slug)}`, '_self')
  }

  return (
    <div className="group relative card overflow-hidden card-hover cursor-pointer">

      {/* ── Image square ──────────────────────────────── */}
      <div className="relative aspect-square overflow-hidden bg-surface-50">
        <Image
          src={imgSrc}
          alt={name}
          fill
          sizes="(max-width:640px) 100vw, (max-width:1024px) 50vw, 25vw"
          className="object-cover group-hover:scale-110 transition-transform duration-500"
          onError={() => {}}
        />

        {/* Badges */}
        {isSale && (
          <span className="absolute top-2 left-2 bg-danger text-white text-[10px] font-bold px-2 py-0.5 rounded-full z-10">
            SALE
          </span>
        )}
        {isNew && (
          <span className={`absolute top-2 ${isSale ? 'left-12' : 'left-2'} bg-brand-600 text-white text-[10px] font-bold px-2 py-0.5 rounded-full z-10`}>
            NEW
          </span>
        )}

        {/* Dim overlay */}
        <div className="absolute inset-0 bg-black/0 group-hover:bg-black/15 transition-colors duration-300 z-10" />

        {/* Wishlist heart — top right, fades in on hover */}
        <button
          onClick={handleWishlist}
          className="absolute top-2 right-2 z-20 p-1.5 bg-white rounded-full shadow-sm opacity-0 group-hover:opacity-100 transition-opacity"
          aria-label={wishlisted ? 'Remove from wishlist' : 'Add to wishlist'}
        >
          {wishlisted
            ? <HeartSolid className="w-4 h-4 text-danger" />
            : <HeartIcon className="w-4 h-4 text-surface-400 hover:text-danger transition-colors" />}
        </button>

        {/* Add to Cart — slides up on group hover */}
        <button
          onClick={handleAddToCart}
          disabled={!inStock}
          className="absolute bottom-0 left-0 right-0 z-20 translate-y-full group-hover:translate-y-0 transition-transform duration-200 bg-brand-600 hover:bg-brand-700 disabled:bg-surface-400 text-white text-sm font-semibold py-3 text-center"
        >
          {inStock ? 'Add to Cart' : 'Out of Stock'}
        </button>

        {/* Out-of-stock overlay */}
        {!inStock && (
          <div className="absolute inset-0 z-10 bg-surface-900/40 flex items-center justify-center">
            <span className="text-white text-sm font-bold">Out of Stock</span>
          </div>
        )}
      </div>

      {/* ── Info ─────────────────────────────────────── */}
      <Link href={`/products/${slug}`} prefetch={prefetch} className="block p-4">
        {/* Brand */}
        {brand && (
          <p className="text-[10px] font-bold text-brand-600 uppercase tracking-widest mb-1 truncate">
            {brand}
          </p>
        )}

        {/* Name */}
        <h3
          className="line-clamp-2 mb-2 leading-snug text-sm font-semibold text-surface-900 group-hover:text-brand-700 transition-colors"
          style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
        >
          {name}
        </h3>

        {/* Star rating */}
        {averageRating > 0 && (
          <div className="flex items-center gap-1 mb-2">
            <span className="text-amber-400 text-xs leading-none">
              {'★'.repeat(Math.round(averageRating))}{'☆'.repeat(5 - Math.round(averageRating))}
            </span>
            <span className="text-xs text-surface-400">({totalReviews})</span>
          </div>
        )}

        {/* Price */}
        <div className="flex items-baseline gap-1.5">
          {isSale && salePrice ? (
            <>
              <span className="price-sale">₹{salePrice.toLocaleString('en-IN')}</span>
              <span className="price-original">₹{basePrice.toLocaleString('en-IN')}</span>
            </>
          ) : (
            <span className="price">₹{basePrice.toLocaleString('en-IN')}</span>
          )}
        </div>
      </Link>
    </div>
  )
}
