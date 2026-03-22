import Link from 'next/link'
import ProductCard from '@/components/ProductCard'
import Breadcrumb from '@/components/Breadcrumb'
import { smartSearch, getTrendingSearches } from '@/lib/api'
import { MagnifyingGlassIcon, FireIcon } from '@heroicons/react/24/outline'

export const metadata = {
  title: 'Search — Per-axis',
  description: 'Search thousands of products on Per-axis.',
}

export default async function SearchPage({ searchParams }) {
  const q    = searchParams?.q?.trim() ?? ''
  const page = Number(searchParams?.page ?? 0)

  const [searchResult, trending] = await Promise.all([
    q ? smartSearch(q, {}, page, 24).catch(() => ({ hits: [], estimatedTotalHits: 0 })) : null,
    getTrendingSearches(8).catch(() => []),
  ])

  const hits          = searchResult?.hits ?? []
  const totalHits     = searchResult?.estimatedTotalHits ?? 0
  const noResults     = q && hits.length === 0
  const totalPages    = Math.ceil(totalHits / 24)

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <Breadcrumb crumbs={[{ label: q ? `Results for "${q}"` : 'Search', href: '/search' }]} />

      <div className="mt-6 mb-8">
        {q ? (
          <>
            <h1 className="text-2xl font-black text-gray-900">
              {noResults ? `No results for "${q}"` : `Results for "${q}"`}
            </h1>
            {!noResults && <p className="text-sm text-gray-500 mt-1">{totalHits} products found</p>}
          </>
        ) : (
          <h1 className="text-2xl font-black text-gray-900">Search Products</h1>
        )}
      </div>

      {/* Search bar */}
      <form action="/search" method="GET" className="mb-8 max-w-2xl">
        <div className="relative">
          <MagnifyingGlassIcon className="absolute left-4 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
          <input
            name="q"
            defaultValue={q}
            placeholder="Search for products, brands, categories…"
            className="input pl-12 py-4 text-base"
            autoFocus
          />
          <button type="submit" className="absolute right-2 top-1/2 -translate-y-1/2 btn-primary py-2 px-4 text-sm">
            Search
          </button>
        </div>
      </form>

      {/* Trending searches (shown when no query or no results) */}
      {(!q || noResults) && trending.length > 0 && (
        <div className="mb-10">
          <div className="flex items-center gap-2 mb-3">
            <FireIcon className="w-5 h-5 text-orange-500" />
            <h2 className="text-base font-bold text-gray-900">Trending Searches</h2>
          </div>
          <div className="flex flex-wrap gap-2">
            {trending.map(t => (
              <Link key={t.query} href={`/search?q=${encodeURIComponent(t.query)}`}
                className="px-4 py-2 rounded-full bg-gray-100 text-gray-700 text-sm font-medium hover:bg-primary-50 hover:text-primary-700 transition-colors">
                {t.query}
              </Link>
            ))}
          </div>
        </div>
      )}

      {/* No results suggestions */}
      {noResults && (
        <div className="flex flex-col items-center py-16 gap-4 text-center">
          <MagnifyingGlassIcon className="w-16 h-16 text-gray-200" />
          <p className="text-lg font-semibold text-gray-500">No products match your search</p>
          <p className="text-sm text-gray-400 max-w-sm">
            Try different keywords, check for typos, or browse our categories.
          </p>
          <div className="flex gap-3 mt-2">
            <Link href="/products" className="btn-primary">Browse All Products</Link>
            <Link href="/categories" className="btn-secondary">View Categories</Link>
          </div>
        </div>
      )}

      {/* Results grid */}
      {hits.length > 0 && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-6">
            {hits.map((p, i) => {
              const product = {
                id: p.id ?? p._id ?? i,
                slug: p.slug ?? p.id ?? String(i),
                name: p.name,
                brand: p.brand,
                images: p.images ?? [],
                basePrice: p.basePrice,
                salePrice: p.salePrice,
                averageRating: p.averageRating,
                totalReviews: p.totalReviews,
                stock: p.stock ?? 1,
                isOnSale: p.isOnSale,
              }
              return <ProductCard key={product.id} product={product} />
            })}
          </div>

          {/* Pagination */}
          {totalPages > 1 && (
            <div className="flex justify-center flex-wrap gap-2 mt-12">
              {page > 0 && <Link href={`?q=${encodeURIComponent(q)}&page=${page-1}`} className="btn-ghost text-sm">← Previous</Link>}
              {Array.from({ length: Math.min(totalPages, 10) }).map((_, i) => (
                <Link key={i} href={`?q=${encodeURIComponent(q)}&page=${i}`}
                  className={`w-10 h-10 rounded-xl flex items-center justify-center text-sm font-semibold transition-colors ${i === page ? 'bg-primary-600 text-white' : 'bg-white border border-gray-200 text-gray-600 hover:border-primary-400'}`}>
                  {i + 1}
                </Link>
              ))}
              {page < totalPages - 1 && <Link href={`?q=${encodeURIComponent(q)}&page=${page+1}`} className="btn-ghost text-sm">Next →</Link>}
            </div>
          )}
        </>
      )}
    </div>
  )
}
