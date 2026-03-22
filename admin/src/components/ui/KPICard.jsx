import { ArrowTrendingUpIcon, ArrowTrendingDownIcon } from '@heroicons/react/24/solid'
import clsx from 'clsx'

export default function KPICard({ title, value, change, changeLabel, icon: Icon, color = 'primary', loading }) {
  if (loading) return (
    <div className="card animate-pulse">
      <div className="h-4 w-24 bg-surface-200 dark:bg-surface-700 rounded mb-4" />
      <div className="h-8 w-32 bg-surface-200 dark:bg-surface-700 rounded mb-2" />
      <div className="h-3 w-20 bg-surface-200 dark:bg-surface-700 rounded" />
    </div>
  )

  const colors = {
    primary: 'text-primary-600 dark:text-primary-400 bg-primary-50 dark:bg-primary-900/20',
    violet:  'text-accent-600 dark:text-accent-400 bg-accent-50 dark:bg-accent-900/20',
    emerald: 'text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-900/20',
    amber:   'text-amber-600 dark:text-amber-400 bg-amber-50 dark:bg-amber-900/20',
    rose:    'text-rose-600 dark:text-rose-400 bg-rose-50 dark:bg-rose-900/20',
  }
  const isPositive = change >= 0
  const changeColor = isPositive ? 'text-emerald-600 dark:text-emerald-400' : 'text-red-500 dark:text-red-400'
  const TrendIcon = isPositive ? ArrowTrendingUpIcon : ArrowTrendingDownIcon

  return (
    <div className="card hover:shadow-card-hover transition-shadow cursor-default">
      <div className="flex items-start justify-between mb-4">
        <p className="text-sm text-surface-500 dark:text-surface-400 font-medium">{title}</p>
        {Icon && (
          <div className={clsx('p-2.5 rounded-xl', colors[color] || colors.primary)}>
            <Icon className="w-5 h-5" />
          </div>
        )}
      </div>
      <p className="text-3xl font-black text-surface-900 dark:text-white tracking-tight">{value}</p>
      {change !== undefined && (
        <div className="flex items-center gap-1.5 mt-2">
          <div className={clsx('flex items-center gap-0.5 text-xs font-semibold', changeColor)}>
            <TrendIcon className="w-3 h-3" />
            {Math.abs(change)}%
          </div>
          <span className="text-xs text-surface-400">{changeLabel || 'vs yesterday'}</span>
        </div>
      )}
    </div>
  )
}
