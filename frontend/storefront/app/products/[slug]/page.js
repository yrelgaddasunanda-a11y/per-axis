import { Suspense } from 'react'
import Link from 'next/link'
import { notFound } from 'next/navigation'
import Image from 'next/image'
import Breadcrumb from '@/components/Breadcrumb'
import ProductCard from '@/components/ProductCard'
import RatingStars from '@/components/RatingStars'
import PriceDisplay from '@/components/PriceDisplay'
import { ProductGridSkeleton } from '@/components/SkeletonLoaders'
import { getProductBySlug, getTopProducts, getRelatedProducts, getProductReviews, getFrequentlyBoughtTogether } from '@/lib/api'
import { ShoppingCartIcon, HeartIcon, CheckIcon, ExclamationTriangleIcon } from '@heroicons/react/24/outline'

const APP = process.env.NEXT_PUBLIC_APP_URL

export const revalidate = 300

// ── generateStaticParams — pre-generate top 100 products ────────────────────
export async function generateStaticParams() {
  try {
    const products = await getTopProducts(100)
    return products.map(p => ({ slug: p.slug }))
  } catch { return [] }
}

// ── generateMetadata ─────────────────────────────────────────────────────────
export async function generateMetadata({ params }) {
  try {
    const product = await getProductBySlug(params.slug)
    if (!product) return {}

    const { name, brand, description, images = [], basePrice, salePrice } = product
    const price = salePrice ?? basePrice
    const imgUrl = images?.[0]?.url ?? images?.[0] ?? ''
    const desc = description?.replace(/<[^>]*>/g, '').slice(0, 160) ?? `Buy ${name} by ${brand} on Per-axis.`

    return {
      title: `${name}${brand ? ` by ${brand}` : ''} — Buy Online`,
      description: desc,
      openGraph: {
        title: `${name} | Per-axis`,
        description: desc,
        images: imgUrl ? [{ url: imgUrl, width: 800, height: 800, alt: name }] : [],
        type: 'website',
      },
      twitter: { card: 'summary_large_image', title: name, description: desc, images: imgUrl ? [imgUrl] : [] },
    }
  } catch { return {} }
}

// ── JSON-LD Product Schema ────────────────────────────────────────────────────
function ProductJsonLd({ product }) {
  const { name, brand, description, images = [], basePrice, salePrice, averageRating, totalReviews, stock, slug } = product
  const imgUrl = images?.[0]?.url ?? images?.[0] ?? ''
  const schema = {
    '@context': 'https://schema.org',
    '@type': 'Product',
    name,
    description: description?.replace(/<[^>]*>/g, '').slice(0, 500) ?? '',
    image: imgUrl,
    brand: { '@type': 'Brand', name: brand ?? 'Per-axis' },
    offers: {
      '@type': 'Offer',
      url: `${process.env.NEXT_PUBLIC_SITE_URL}/products/${slug}`,
      priceCurrency: 'INR',
      price: salePrice ?? basePrice,
      availability: stock > 0 ? 'https://schema.org/InStock' : 'https://schema.org/OutOfStock',
      seller: { '@type': 'Organization', name: 'Per-axis' },
    },
    ...(averageRating > 0 ? {
      aggregateRating: {
        '@type': 'AggregateRating',
        ratingValue: averageRating.toFixed(1),
        reviewCount: totalReviews,
      }
    } : {}),
  }
  return <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(schema) }} />
}

// ── Stock indicator ──────────────────────────────────────────────────────────
function StockIndicator({ stock }) {
  if (stock === 0) return (
    <div className="flex items-center gap-2 text-red-600">
      <ExclamationTriangleIcon className="w-4 h-4" />
      <span className="text-sm font-semibold">Out of Stock</span>
    </div>
  )
  if (stock <= 5) return (
    <div className="flex items-center gap-2 text-orange-600">
      <ExclamationTriangleIcon className="w-4 h-4" />
      <span className="text-sm font-semibold">Only {stock} left!</span>
    </div>
  )
  return (
    <div className="flex items-center gap-2 text-emerald-600">
      <CheckIcon className="w-4 h-4" />
      <span className="text-sm font-semibold">In Stock</span>
    </div>
  )
}

// ── Page ─────────────────────────────────────────────────────────────────────
export default async function ProductDetailPage({ params }) {
  const product = await getProductBySlug(params.slug).catch(() => null)
  if (!product) notFound()

  const {
    id, _id, name, brand, description, images = [], basePrice, salePrice,
    averageRating = 0, totalReviews = 0, stock = 0, category,
    specifications = {}, variants = [], slug,
  } = product

  const productId = id ?? _id
  const mainImage = images?.[0]?.url ?? images?.[0] ?? '/images/placeholder.jpg'

  const [related, reviews] = await Promise.all([
    getRelatedProducts(productId, 6).catch(() => []),
    getProductReviews(productId, { limit: 5 }).catch(() => ({ content: [] })),
  ])

  const reviewList = reviews?.content ?? []

  return (
    <>
      <ProductJsonLd product={product} />

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
        <Breadcrumb crumbs={[
          { label: 'Products', href: '/products' },
          ...(category ? [{ label: category, href: `/categories/${category.toLowerCase().replace(/\s+/g, '-')}` }] : []),
          { label: name, href: `/products/${slug}` },
        ]} />
      </div>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pb-16">
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-12 lg:gap-16">

          {/* ── Image Gallery ── */}
          <div className="space-y-4">
            <div className="relative aspect-square rounded-2xl overflow-hidden bg-gray-50 border border-gray-100">
              <Image
                src={mainImage}
                alt={name}
                fill
                sizes="(max-width: 1024px) 100vw, 50vw"
                className="object-contain p-4"
                priority
              />
              {salePrice && salePrice < basePrice && (
                <div className="absolute top-4 left-4 badge-sale text-sm px-3 py-1">
                  {Math.round((1 - salePrice / basePrice) * 100)}% OFF
                </div>
              )}
            </div>
            {/* Thumbnail strip */}
            {images.length > 1 && (
              <div className="flex gap-3 overflow-x-auto pb-1">
                {images.slice(0, 6).map((img, i) => {
                  const src = img?.url ?? img
                  return (
                    <div key={i} className="flex-shrink-0 w-20 h-20 rounded-xl overflow-hidden border-2 border-gray-100 hover:border-primary-400 transition-colors cursor-pointer">
                      <Image src={src} alt={`${name} view ${i+1}`} width={80} height={80} className="object-cover w-full h-full" />
                    </div>
                  )
                })}
              </div>
            )}
          </div>

          {/* ── Product Info ── */}
          <div className="space-y-6">
            {brand && <p className="text-sm font-semibold text-primary-600 uppercase tracking-wider">{brand}</p>}
            <h1 className="text-3xl font-black text-gray-900 leading-tight">{name}</h1>

            {/* Rating */}
            {averageRating > 0 && (
              <div className="flex items-center gap-3">
                <RatingStars rating={averageRating} size="md" showNumber />
                <span className="text-sm text-gray-500">({totalReviews} reviews)</span>
              </div>
            )}

            {/* Price */}
            <PriceDisplay basePrice={basePrice} salePrice={salePrice} size="lg" />

            {/* Stock */}
            <StockIndicator stock={stock} />

            {/* Variants section */}
            {variants.length > 0 && (
              <div className="space-y-4">
                {variants.map(v => (
                  <div key={v.name}>
                    <p className="text-sm font-semibold text-gray-700 mb-2">{v.name}</p>
                    <div className="flex flex-wrap gap-2">
                      {v.options?.map(opt => (
                        <button key={opt} className="px-4 py-2 rounded-xl border-2 border-gray-200 text-sm font-medium hover:border-primary-500 hover:text-primary-600 transition-colors">
                          {opt}
                        </button>
                      ))}
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Quantity + Actions — redirect to app */}
            <div className="space-y-3 pt-2">
              <a
                href={`${APP}/cart?add=${slug}`}
                className={`flex w-full items-center justify-center gap-3 py-4 rounded-2xl font-bold text-lg transition-all duration-200 ${stock > 0 ? 'btn-primary' : 'bg-gray-200 text-gray-400 cursor-not-allowed'}`}
              >
                <ShoppingCartIcon className="w-5 h-5" />
                {stock > 0 ? 'Add to Cart' : 'Out of Stock'}
              </a>
              <a
                href={`${APP}/wishlist?add=${slug}`}
                className="flex w-full items-center justify-center gap-3 py-4 rounded-2xl btn-secondary"
              >
                <HeartIcon className="w-5 h-5" /> Save to Wishlist
              </a>
            </div>

            {/* Trust badges */}
            <div className="grid grid-cols-2 gap-3 pt-2">
              {[['🚚','Free shipping ₹499+'],['↩️','7-day returns'],['🔒','Secure checkout'],['💬','24/7 support']].map(([icon, txt]) => (
                <div key={txt} className="flex items-center gap-2 text-xs text-gray-600">
                  <span>{icon}</span> {txt}
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* ── Description Tabs ── */}
        <section className="mt-16">
          <div className="border-b border-gray-200">
            <div className="flex gap-8">
              {['Description', 'Specifications', 'Reviews', 'Shipping'].map((t, i) => (
                <button key={t} className={`pb-3 text-sm font-semibold border-b-2 transition-colors ${i === 0 ? 'border-primary-600 text-primary-600' : 'border-transparent text-gray-500 hover:text-gray-700'}`}>
                  {t} {t === 'Reviews' && totalReviews > 0 ? `(${totalReviews})` : ''}
                </button>
              ))}
            </div>
          </div>
          <div className="py-8 prose prose-gray max-w-none text-sm leading-relaxed">
            {description ? (
              <div dangerouslySetInnerHTML={{ __html: description }} />
            ) : (
              <p className="text-gray-500">Product description coming soon.</p>
            )}
          </div>
        </section>

        {/* ── Reviews ── */}
        {reviewList.length > 0 && (
          <section className="mt-8">
            <h2 className="section-title mb-6">Customer Reviews</h2>
            {/* Rating breakdown */}
            <div className="flex items-center gap-6 mb-8 p-6 bg-gray-50 rounded-2xl">
              <div className="text-center">
                <p className="text-5xl font-black text-gray-900">{averageRating.toFixed(1)}</p>
                <RatingStars rating={averageRating} size="md" />
                <p className="text-sm text-gray-500 mt-1">{totalReviews} reviews</p>
              </div>
            </div>
            <div className="space-y-6">
              {reviewList.map((r, i) => (
                <div key={i} className="border-b border-gray-100 pb-6">
                  <div className="flex items-center gap-3 mb-2">
                    <div className="w-9 h-9 rounded-full bg-primary-100 text-primary-700 flex items-center justify-center font-bold text-sm">
                      {(r.userName ?? r.userId ?? 'A')[0].toUpperCase()}
                    </div>
                    <div>
                      <p className="text-sm font-semibold text-gray-900">{r.userName ?? 'Anonymous'}</p>
                      <RatingStars rating={r.rating} size="xs" />
                    </div>
                    <span className="ml-auto text-xs text-gray-400">{new Date(r.createdAt).toLocaleDateString('en-IN')}</span>
                  </div>
                  {r.title && <p className="text-sm font-semibold mt-2">{r.title}</p>}
                  <p className="text-sm text-gray-600 mt-1">{r.comment}</p>
                </div>
              ))}
            </div>
          </section>
        )}

        {/* ── Related Products ── */}
        {related.length > 0 && (
          <section className="mt-16">
            <h2 className="section-title mb-6">Similar Products</h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6 gap-4">
              {related.slice(0, 6).map(r => (
                <Link key={r.productId} href={`/products/${r.productId}`} className="card p-3 hover:shadow-md transition-shadow">
                  <p className="text-xs text-gray-600 text-center mt-2 font-medium line-clamp-2">{r.name ?? r.productId}</p>
                </Link>
              ))}
            </div>
          </section>
        )}
      </div>
    </>
  )
}
