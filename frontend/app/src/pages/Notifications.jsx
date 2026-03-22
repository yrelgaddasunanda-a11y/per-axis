import { useNotificationStore } from '@/store/notificationStore'
import { format, formatDistanceToNow } from 'date-fns'
import {
  BellIcon, CheckIcon, ShoppingBagIcon,
  CurrencyRupeeIcon, MegaphoneIcon, Cog6ToothIcon,
} from '@heroicons/react/24/outline'
import EmptyState from '@/components/ui/EmptyState'

const TYPE_CONFIG = {
  ORDER:     { cls: 'bg-brand-100 text-brand-600',    icon: ShoppingBagIcon },
  PAYMENT:   { cls: 'bg-emerald-100 text-emerald-600', icon: CurrencyRupeeIcon },
  PROMOTION: { cls: 'bg-amber-100 text-amber-600',    icon: MegaphoneIcon },
  SYSTEM:    { cls: 'bg-surface-100 text-surface-500', icon: Cog6ToothIcon },
}

export default function NotificationsPage() {
  const { notifications, markRead, markAllRead } = useNotificationStore()
  const unread = notifications.filter(n => !n.read).length

  return (
    <div className="max-w-2xl space-y-5">
      {/* Header */}
      <div className="flex items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <h1 className="page-title">Notifications</h1>
          {unread > 0 && (
            <span className="badge-brand">{unread} new</span>
          )}
        </div>
        {unread > 0 && (
          <button
            onClick={markAllRead}
            className="btn-ghost text-sm flex items-center gap-1.5"
          >
            <CheckIcon className="w-4 h-4" />
            Mark all read
          </button>
        )}
      </div>

      {/* List */}
      {notifications.length === 0 ? (
        <EmptyState
          icon={BellIcon}
          title="All caught up!"
          description="No notifications right now. We'll let you know when something happens."
        />
      ) : (
        <div className="card divide-y divide-surface-50 p-0 overflow-hidden">
          {notifications.map(n => {
            const cfg  = TYPE_CONFIG[n.type] ?? TYPE_CONFIG.SYSTEM
            const Icon = cfg.icon
            const timeAgo = n.createdAt
              ? formatDistanceToNow(new Date(n.createdAt), { addSuffix: true })
              : ''

            return (
              <div
                key={n.id}
                onClick={() => !n.read && markRead(n.id)}
                className={`flex gap-4 p-4 transition-colors cursor-pointer select-none ${
                  !n.read
                    ? 'bg-brand-50/60 hover:bg-brand-50'
                    : 'hover:bg-surface-50'
                }`}
                role="button"
                tabIndex={0}
                aria-label={n.title ?? n.message}
              >
                {/* Icon circle */}
                <div className={`w-9 h-9 rounded-full flex items-center justify-center flex-shrink-0 ${cfg.cls}`}>
                  <Icon className="w-4 h-4" />
                </div>

                {/* Content */}
                <div className="flex-1 min-w-0">
                  <p className={`text-sm leading-snug ${!n.read ? 'font-bold text-surface-900' : 'font-medium text-surface-700'}`}>
                    {n.title ?? n.message}
                  </p>
                  {n.title && n.message && (
                    <p className="text-xs text-surface-500 mt-0.5 line-clamp-2">{n.message}</p>
                  )}
                  <p className="text-xs text-surface-400 mt-1">{timeAgo}</p>
                </div>

                {/* Unread dot */}
                {!n.read && (
                  <span className="w-2.5 h-2.5 rounded-full bg-brand-500 flex-shrink-0 mt-1.5 animate-pulse" />
                )}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
