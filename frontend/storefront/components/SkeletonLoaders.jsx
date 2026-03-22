// SkeletonLoaders.jsx — shimmer placeholders for all major sections
export function ProductCardSkeleton() {
  return (
    <div className="card overflow-hidden">
      <div className="aspect-[4/3] skeleton" />
      <div className="p-4 space-y-2">
        <div className="h-3 w-16 skeleton rounded" />
        <div className="h-4 skeleton rounded" />
        <div className="h-4 w-3/4 skeleton rounded" />
        <div className="h-3 w-20 skeleton rounded" />
        <div className="flex justify-between mt-3">
          <div className="h-5 w-20 skeleton rounded" />
          <div className="h-8 w-8 skeleton rounded-xl" />
        </div>
      </div>
    </div>
  )
}

export function CategoryCardSkeleton() {
  return <div className="aspect-[4/5] rounded-2xl skeleton" />
}

export function HeroSkeleton() {
  return <div className="h-[500px] w-full skeleton" />
}

export function ProductGridSkeleton({ count = 6 }) {
  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-6">
      {Array.from({ length: count }).map((_, i) => <ProductCardSkeleton key={i} />)}
    </div>
  )
}

export function SectionSkeleton({ title = true }) {
  return (
    <div className="space-y-6">
      {title && <div className="h-8 w-48 skeleton rounded" />}
      <ProductGridSkeleton />
    </div>
  )
}

export function ProductDetailSkeleton() {
  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-12">
        <div className="space-y-3">
          <div className="aspect-square skeleton rounded-2xl" />
          <div className="flex gap-2">
            {[...Array(4)].map((_, i) => <div key={i} className="w-20 h-20 skeleton rounded-xl" />)}
          </div>
        </div>
        <div className="space-y-4">
          <div className="h-4 w-24 skeleton rounded" />
          <div className="h-8 skeleton rounded" />
          <div className="h-6 w-1/2 skeleton rounded" />
          <div className="h-10 w-36 skeleton rounded" />
          <div className="h-4 w-32 skeleton rounded" />
          <div className="space-y-2 mt-6">
            <div className="h-12 skeleton rounded-xl" />
            <div className="h-12 skeleton rounded-xl" />
          </div>
        </div>
      </div>
    </div>
  )
}
