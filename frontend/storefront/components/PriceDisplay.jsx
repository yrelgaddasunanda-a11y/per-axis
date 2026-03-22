import clsx from 'clsx'

const fmt = (n) => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)

const sizeCls = {
  xs:  { sale: 'text-sm font-bold', base: 'text-xs',  strike: 'text-xs' },
  sm:  { sale: 'text-base font-bold', base: 'text-sm', strike: 'text-xs' },
  md:  { sale: 'text-xl font-bold',  base: 'text-base', strike: 'text-sm' },
  lg:  { sale: 'text-3xl font-bold', base: 'text-xl',  strike: 'text-sm' },
}

export default function PriceDisplay({ basePrice, salePrice, size = 'md' }) {
  const cls  = sizeCls[size] ?? sizeCls.md
  const sale = salePrice && salePrice < basePrice

  if (!basePrice && basePrice !== 0) return null

  if (sale) {
    const discount = Math.round((1 - salePrice / basePrice) * 100)
    return (
      <div className="flex flex-wrap items-baseline gap-1.5">
        <span className={clsx(cls.sale, 'text-primary-700')}>{fmt(salePrice)}</span>
        <span className={clsx(cls.strike, 'text-gray-400 line-through')}>{fmt(basePrice)}</span>
        <span className="badge-sale text-xs">{discount}% off</span>
      </div>
    )
  }

  return <span className={clsx(cls.base, 'font-semibold text-gray-900')}>{fmt(basePrice)}</span>
}
