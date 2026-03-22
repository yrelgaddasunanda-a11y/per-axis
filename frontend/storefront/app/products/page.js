import Link from 'next/link'
import ProductCard from '@/components/ProductCard'
import Breadcrumb from '@/components/Breadcrumb'
import { getProducts, getCategories } from '@/lib/api'
import { MagnifyingGlassIcon, AdjustmentsHorizontalIcon } from '@heroicons/react/24/outline'

export const revalidate = 60

export const metadata = {
  title: 'All Products — Shop Online',
  description: 'Browse thousands of products across all categories. Filter by price, brand, rating and more.',
}

const SORT_OPTIONS = [
  { value: 'newest',      label: 'Newest First' },
  { value: 'bestseller',  label: 'Best Sellers' },
  { value: 'price_asc',   label: 'Price: Low → High' },
  { value: 'price_desc',  label: 'Price: High → Low' },
  { value: 'rating',      label: 'Most Reviewed' },
]

export default async function ProductsPage({ searchParams }) {
  const page     = Number(searchParams?.page ?? 0)
  const sort     = searchParams?.sort ?? 'newest'
  const category = searchParams?.category ?? undefined
  const brand    = searchParams?.brand ?? undefined
  const sale     = searchParams?.sale === 'true' ? true : undefined
  const featured = searchParams?.featured === 'true' ? true : undefined
  const search   = searchParams?.q ?? undefined

  const [{ content = [], totalPages = 1, totalElements = 0 }, categories] = await Promise.all([
    getProducts({ page, sort, limit: 24, categorySlug: category, brandSlug: brand, isOnSale: sale, isFeatured: featured, search }).catch(() => ({ content: [] })),
    getCategories().catch(() => []),
  ])

  const activeFiltersCount = [category, brand, sale, featured].filter(Boolean).length

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <Breadcrumb crumbs={[{ label: 'Products', href: '/products' }]} />

      <div className="flex items-start gap-8 mt-6">

        {/* ─ Filter Sidebar ─ */}
        <aside className="hidden lg:block w-64 flex-shrink-0 space-y-6">
          <div className="card p-5 space-y-5">
            <div className="flex items-center justify-between">
              <h2 className="font-bold text-gray-900 flex items-center gap-2">
                <AdjustmentsHorizontalIcon className="w-5 h-5 text-primary-600" /> Filters
              </h2>
              {activeFiltersCount > 0 && (
                <Link href="/products" className="text-xs text-primary-600 hover:underline">Clear all ({activeFiltersCount})</Link>
              )}
            </div>

            {/* Categories */}
            <div>
              <h3 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">Category</h3>
              <div className="space-y-1.5 max-h-48 overflow-y-auto">
                {categories.slice(0, 15).map(c => (
                  <Link key={c.id ?? c._id} href={`/products?category=${c.slug}`}
                    className={`block text-sm px-2 py-1.5 rounded-lg transition-colors ${category === c.slug ? 'bg-primary-50 text-primary-700 font-semibold' : 'text-gray-600 hover:bg-gray-50'}`}>
                    {c.name}
                  </Link>
                ))}
              </div>
            </div>

            {/* Price range */}
            <div>
              <h3 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">Price</h3>
              <div className="space-y-2">
                {[['0-500','Under ₹500'],['500-1000','₹500–₹1,000'],['1000-5000','₹1,000–₹5,000'],['5000-','Above ₹5,000']].map(([v,l]) => (
                  <label key={v} className="flex items-center gap-2 text-sm text-gray-600 cursor-pointer">
                    <input type="radio" name="price" value={v} className="accent-primary-600" /> {l}
                  </label>
                ))}
              </div>
            </div>

            {/* Availability */}
            <div>
              <h3 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">Availability</h3>
              <label className="flex items-center gap-2 text-sm text-gray-600 cursor-pointer">
                <input type="checkbox" defaultChecked className="accent-primary-600" /> In Stock Only
              </label>
            </div>

            {/* Quick links */}
            <div>
              <h3 className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-3">Quick Filters</h3>
              <div className="space-y-1.5">
                <Link href="/products?sale=true"     className={`block text-sm px-2 py-1.5 rounded-lg transition-colors ${sale ? 'bg-red-50 text-red-700 font-semibold' : 'text-gray-600 hover:bg-gray-50'}`}>🏷️ On Sale</Link>
                <Link href="/products?featured=true" className={`block text-sm px-2 py-1.5 rounded-lg transition-colors ${featured ? 'bg-primary-50 text-primary-700 font-semibold' : 'text-gray-600 hover:bg-gray-50'}`}>⭐ Featured</Link>
                <Link href="/products?sort=newest"   className="block text-sm px-2 py-1.5 rounded-lg text-gray-600 hover:bg-gray-50 transition-colors">🆕 New Arrivals</Link>
                <Link href="/products?sort=bestseller" className="block text-sm px-2 py-1.5 rounded-lg text-gray-600 hover:bg-gray-50 transition-colors">🔥 Best Sellers</Link>
              </div>
            </div>
          </div>
        </aside>

        {/* ─ Main content ─ */}
        <main className="flex-1 min-w-0">
          {/* Header bar */}
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 mb-6">
            <div>
              <h1 className="text-2xl font-black text-gray-900">
                {category ? `${category.charAt(0).toUpperCase() + category.slice(1)}` : sale ? 'On Sale' : 'All Products'}
              </h1>
              <p className="text-sm text-gray-500">{totalElements} products</p>
            </div>
            <div className="flex items-center gap-3">
              <select defaultValue={sort} className="input text-sm max-w-[180px]">
                {SORT_OPTIONS.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
              </select>
            </div>
          </div>

          {/* Active filter chips */}
          {activeFiltersCount > 0 && (
            <div className="flex flex-wrap gap-2 mb-5">
              {category && <span className="badge bg-primary-100 text-primary-700">Category: {category} <Link href="/products" className="ml-1 hover:text-primary-900">×</Link></span>}
              {sale && <span className="badge bg-red-100 text-red-700">On Sale <Link href="/products" className="ml-1 hover:text-red-900">×</Link></span>}
            </div>
          )}

          {/* Product grid */}
          {content.length > 0 ? (
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-6">
              {content.map(p => <ProductCard key={p.id ?? p._id} product={p} />)}
            </div>
          ) : (
            <div className="flex flex-col items-center py-20 gap-4 text-gray-400">
              <MagnifyingGlassIcon className="w-12 h-12" />
              <p className="text-lg font-semibold">No products found</p>
              <Link href="/products" className="btn-primary">Browse all products</Link>
            </div>
          )}

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex justify-center flex-wrap gap-2 mt-12">
              {page > 0 && <Link href={`?page=${page-1}&sort=${sort}`} className="btn-ghost text-sm">← Previous</Link>}
              {Array.from({ length: Math.min(totalPages, 10) }).map((_, i) => (
                <Link key={i} href={`?page=${i}&sort=${sort}`}
                  className={`w-10 h-10 rounded-xl flex items-center justify-center text-sm font-semibold transition-colors ${i === page ? 'bg-primary-600 text-white' : 'bg-white border border-gray-200 text-gray-600 hover:border-primary-400'}`}>
                  {i + 1}
                </Link>
              ))}
              {page < totalPages - 1 && <Link href={`?page=${page+1}&sort=${sort}`} className="btn-ghost text-sm">Next →</Link>}
            </div>
          )}
        </main>
      </div>
    </div>
  )
}
