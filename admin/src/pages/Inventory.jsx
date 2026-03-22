import { ArchiveBoxIcon } from '@heroicons/react/24/outline'

export default function Inventory() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="page-title">Inventory</h1>
        <p className="text-surface-400 text-sm mt-1">Track stock levels and manage low-stock alerts.</p>
      </div>
      <div className="card p-12 text-center">
        <ArchiveBoxIcon className="w-12 h-12 text-surface-600 mx-auto mb-3" />
        <p className="text-white font-semibold">Inventory dashboard coming soon</p>
        <p className="text-surface-400 text-sm mt-1">Real-time stock tracking via inventory-service gRPC</p>
      </div>
    </div>
  )
}
