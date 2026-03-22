import Link from 'next/link'
import { notFound } from 'next/navigation'
import Breadcrumb from '@/components/Breadcrumb'
import ProductCard from '@/components/ProductCard'
import { getProductsByCategory, getCategoryBySlug, getCategories } from '@/lib/api'

export const revalidate = 60

export async function generateStaticParams() {
  try {
    const categories = await getCategories()
    return categories.map(c => ({ slug: c.slug }))
  } catch { return [] }
}

export async function generateMetadata({ params }) {
  try {
    const category = await getCategoryBySlug(params.slug)
    if (!category) return {}
    return {
      title: `${category.name} — Shop Online`,
      description: category.description ?? `Shop ${category.name} on Per-axis. Best prices, fast delivery.`,
      openGraph: { title: `${category.name} | Per-axis`, description: category.description ?? '' },
    }
  } catch { return {} }
}

export default async function CategoryPage({ params, searchParams }) {
  const category = await getCategoryBySlug(params.slug).catch(() => null)
  if (!category) notFound()

  const page   = Number(searchParams?.page ?? 0)
  const sort   = searchParams?.sort ?? 'newest'
  const { content = [], totalPages = 1, totalElements = 0 } = await getProductsByCategory(params.slug, { page, sort, limit: 24 }).catch(() => ({ content: [] }))

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <Breadcrumb crumbs={[{ label: 'Categories', href: '/categories' }, { label: category.name, href: `/categories/${params.slug}` }]} />

      {/* Category header */}
      <div className="mt-6 mb-10">
        <h1 className="text-3xl font-black text-gray-900">{category.name}</h1>
        {category.description && <p className="mt-2 text-gray-500 max-w-2xl">{category.description}</p>}
        <p className="text-sm text-gray-400 mt-1">{totalElements} products</p>
      </div>

      {/* Sort */}
      <div className="flex justify-end mb-6">
        <select defaultValue={sort} className="input max-w-xs">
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
        <div className="text-center py-20 text-gray-400">No products found in this category.</div>
      )}

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex justify-center gap-2 mt-12">
          {Array.from({ length: Math.min(totalPages, 10) }).map((_, i) => (
            <Link key={i} href={`?page=${i}&sort=${sort}`}
              className={`w-10 h-10 rounded-xl flex items-center justify-center text-sm font-semibold transition-colors ${i === page ? 'bg-primary-600 text-white' : 'bg-white border border-gray-200 text-gray-600 hover:border-primary-400'}`}>
              {i + 1}
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
