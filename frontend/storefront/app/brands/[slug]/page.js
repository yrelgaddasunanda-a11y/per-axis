import Link from 'next/link'
import { notFound } from 'next/navigation'
import Breadcrumb from '@/components/Breadcrumb'
import ProductCard from '@/components/ProductCard'
import { getProductsByBrand, getBrandBySlug } from '@/lib/api'

export const revalidate = 300

export async function generateMetadata({ params }) {
  try {
    const brand = await getBrandBySlug(params.slug)
    if (!brand) return {}
    return {
      title: `${brand.name} Products — Per-axis`,
      description: brand.description ?? `Shop all ${brand.name} products on Per-axis. Best prices and authentic products.`,
      openGraph: { title: `${brand.name} | Per-axis`, description: brand.description ?? '' },
    }
  } catch { return {} }
}

export default async function BrandPage({ params, searchParams }) {
  const brand = await getBrandBySlug(params.slug).catch(() => null)
  if (!brand) notFound()

  const page = Number(searchParams?.page ?? 0)
  const sort = searchParams?.sort ?? 'newest'
  const { content = [], totalPages = 1, totalElements = 0 } = await getProductsByBrand(params.slug, { page, sort, limit: 24 }).catch(() => ({ content: [] }))

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <Breadcrumb crumbs={[{ label: 'Products', href: '/products' }, { label: brand.name, href: `/brands/${params.slug}` }]} />

      <div className="mt-6 mb-10 flex items-center gap-6">
        {brand.logo && (
          <div className="w-20 h-20 rounded-2xl bg-white border border-gray-100 p-3 shadow-sm flex items-center justify-center">
            <img src={brand.logo?.url ?? brand.logo} alt={brand.name} className="max-w-full max-h-full object-contain" />
          </div>
        )}
        <div>
          <h1 className="text-3xl font-black text-gray-900">{brand.name}</h1>
          {brand.description && <p className="mt-1 text-gray-500 max-w-2xl">{brand.description}</p>}
          <p className="text-sm text-gray-400 mt-1">{totalElements} products</p>
        </div>
      </div>

      {/* Sort */}
      <div className="flex justify-end mb-6">
        <select defaultValue={sort} className="input max-w-xs text-sm">
          {[['newest','Newest First'],['bestseller','Best Sellers'],['price_asc','Price: Low → High'],['price_desc','Price: High → Low']].map(([v,l]) => (
            <option key={v} value={v}>{l}</option>
          ))}
        </select>
      </div>

      {/* Grid */}
      {content.length > 0 ? (
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-6">
          {content.map(p => <ProductCard key={p.id ?? p._id} product={p} />)}
        </div>
      ) : (
        <div className="text-center py-20 text-gray-400">
          <p className="text-lg font-semibold">No products found for {brand.name}.</p>
          <Link href="/products" className="btn-primary mt-4 inline-flex">Browse All Products</Link>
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
    </div>
  )
}
