const formatINR = n =>
  new Intl.NumberFormat('en-IN', {
    style:               'currency',
    currency:            'INR',
    maximumFractionDigits: 0,
  }).format(n ?? 0)

const SIZE_MAP = {
  sm: 'text-sm',
  md: 'text-base',
  lg: 'text-xl',
}

export default function PriceDisplay({ basePrice, salePrice, size = 'md' }) {
  const sizeCls = SIZE_MAP[size] ?? SIZE_MAP.md
  const isSale  = salePrice != null && Number(salePrice) < Number(basePrice)

  if (isSale) {
    return (
      <span className="flex items-baseline gap-1.5 flex-wrap">
        <span className={`price-sale ${sizeCls}`}>{formatINR(salePrice)}</span>
        <span className="price-original">{formatINR(basePrice)}</span>
      </span>
    )
  }

  return (
    <span className={`price ${sizeCls} font-bold`}>
      {formatINR(basePrice)}
    </span>
  )
}
