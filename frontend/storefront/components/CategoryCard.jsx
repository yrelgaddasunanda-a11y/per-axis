import Image from 'next/image'
import Link from 'next/link'
import { ArrowRightIcon } from '@heroicons/react/24/outline'

export default function CategoryCard({ category }) {
  if (!category) return null
  const { slug, name, image, productCount, description } = category
  const imgSrc = image?.url ?? image ?? '/images/category-placeholder.jpg'

  return (
    <Link
      href={`/categories/${slug}`}
      className="group relative overflow-hidden rounded-2xl aspect-[4/5] block"
    >
      <Image
        src={imgSrc}
        alt={name}
        fill
        sizes="(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 20vw"
        className="object-cover group-hover:scale-110 transition-transform duration-700"
      />
      {/* Gradient overlay */}
      <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />

      {/* Content */}
      <div className="absolute bottom-0 left-0 right-0 p-4">
        <h3 className="text-white font-bold text-lg leading-tight">{name}</h3>
        {productCount != null && (
          <p className="text-gray-300 text-sm mt-0.5">{productCount} products</p>
        )}
        <div className="flex items-center gap-1 text-primary-400 text-sm font-semibold mt-2 opacity-0 group-hover:opacity-100 translate-y-2 group-hover:translate-y-0 transition-all duration-300">
          Shop Now <ArrowRightIcon className="w-4 h-4" />
        </div>
      </div>
    </Link>
  )
}
