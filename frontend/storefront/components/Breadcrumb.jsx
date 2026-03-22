import Link from 'next/link'
import { ChevronRightIcon, HomeIcon } from '@heroicons/react/24/outline'

export default function Breadcrumb({ crumbs = [] }) {
  const all = [{ label: 'Home', href: '/' }, ...crumbs]
  return (
    <nav aria-label="Breadcrumb" className="flex items-center gap-1.5 text-sm text-gray-500 flex-wrap">
      {all.map((c, i) => {
        const isLast = i === all.length - 1
        return (
          <span key={i} className="flex items-center gap-1.5">
            {i === 0 && <HomeIcon className="w-3.5 h-3.5" />}
            {isLast
              ? <span className="text-gray-900 font-medium">{c.label}</span>
              : <Link href={c.href} className="hover:text-primary-600 transition-colors">{c.label}</Link>
            }
            {!isLast && <ChevronRightIcon className="w-3.5 h-3.5 text-gray-300" />}
          </span>
        )
      })}
    </nav>
  )
}
