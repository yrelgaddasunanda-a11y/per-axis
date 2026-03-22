import { Link } from 'react-router-dom'
import { InboxIcon } from '@heroicons/react/24/outline'

export default function EmptyState({
  icon: Icon = InboxIcon,
  title       = 'Nothing here yet',
  description,
  action,       // { label, onClick, href }
  size        = 'lg',
}) {
  const isLg = size === 'lg'

  return (
    <div
      className={`flex flex-col items-center text-center ${
        isLg
          ? 'min-h-64 justify-center py-16 px-8'
          : 'py-8 px-6'
      }`}
    >
      {/* Icon */}
      <div className={`text-surface-200 mb-4 ${isLg ? 'animate-float' : ''}`}>
        <Icon className={isLg ? 'w-16 h-16' : 'w-10 h-10'} />
      </div>

      {/* Title */}
      <h3
        className={`font-display font-semibold text-surface-700 ${isLg ? 'text-xl' : 'text-base'}`}
      >
        {title}
      </h3>

      {/* Description */}
      {description && (
        <p className={`text-surface-400 mt-1 max-w-xs ${isLg ? 'text-sm' : 'text-xs'}`}>
          {description}
        </p>
      )}

      {/* CTA */}
      {action && (
        <div className="mt-4">
          {action.href ? (
            <Link to={action.href} className="btn-gold">
              {action.label}
            </Link>
          ) : (
            <button onClick={action.onClick} className="btn-gold">
              {action.label}
            </button>
          )}
        </div>
      )}
    </div>
  )
}
