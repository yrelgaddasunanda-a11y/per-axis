import { MegaphoneIcon } from '@heroicons/react/24/outline'

export default function Broadcasts() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="page-title">Broadcasts</h1>
        <p className="text-surface-400 text-sm mt-1">Send push notifications and email campaigns to all users.</p>
      </div>
      <div className="card p-12 text-center">
        <MegaphoneIcon className="w-12 h-12 text-surface-600 mx-auto mb-3" />
        <p className="text-white font-semibold">Broadcast composer coming soon</p>
        <p className="text-surface-400 text-sm mt-1">Send targeted messages to user segments</p>
      </div>
    </div>
  )
}
