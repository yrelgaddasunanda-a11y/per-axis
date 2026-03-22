import { TagIcon } from '@heroicons/react/24/outline'

export default function Coupons() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="page-title">Coupons</h1>
        <p className="text-surface-400 text-sm mt-1">Create and manage discount codes for promotions.</p>
      </div>
      <div className="card p-12 text-center">
        <TagIcon className="w-12 h-12 text-surface-600 mx-auto mb-3" />
        <p className="text-white font-semibold">Coupon management coming soon</p>
        <p className="text-surface-400 text-sm mt-1">Create FLAT, PERCENT, and FREE_SHIPPING coupons</p>
      </div>
    </div>
  )
}
