import { StarIcon } from '@heroicons/react/24/solid'
import { StarIcon as StarOutline } from '@heroicons/react/24/outline'
import clsx from 'clsx'

const sizes = { xs: 'w-3 h-3', sm: 'w-4 h-4', md: 'w-5 h-5', lg: 'w-6 h-6' }

export default function RatingStars({ rating = 0, size = 'sm', showNumber = false, maxStars = 5 }) {
  const rounded = Math.round(rating * 2) / 2   // rounds to nearest 0.5
  return (
    <div className="flex items-center gap-0.5">
      {Array.from({ length: maxStars }).map((_, i) => {
        const filled = rounded >= i + 1
        const half   = !filled && rounded >= i + 0.5
        return (
          <span key={i} className="relative inline-flex">
            <StarOutline className={clsx(sizes[size] ?? sizes.sm, 'text-gray-200')} />
            {(filled || half) && (
              <span className={clsx('absolute inset-0 overflow-hidden', half ? 'w-1/2' : 'w-full')}>
                <StarIcon className={clsx(sizes[size] ?? sizes.sm, 'text-amber-400')} />
              </span>
            )}
          </span>
        )
      })}
      {showNumber && <span className="ml-1 text-sm font-semibold text-gray-700">{rating.toFixed(1)}</span>}
    </div>
  )
}
