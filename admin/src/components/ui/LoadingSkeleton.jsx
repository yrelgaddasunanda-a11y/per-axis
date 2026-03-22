export default function LoadingSkeleton({ rows = 5, cols = 5 }) {
  return (
    <div className="animate-pulse">
      <div className="overflow-hidden rounded-2xl border border-surface-100 dark:border-surface-700">
        <table className="w-full">
          <thead className="bg-surface-50 dark:bg-surface-800/50">
            <tr>
              {Array.from({ length: cols }).map((_, i) => (
                <th key={i} className="table-th">
                  <div className="h-3 bg-surface-200 dark:bg-surface-700 rounded w-20" />
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="bg-white dark:bg-surface-800 divide-y divide-surface-50 dark:divide-surface-700">
            {Array.from({ length: rows }).map((_, r) => (
              <tr key={r}>
                {Array.from({ length: cols }).map((_, c) => (
                  <td key={c} className="table-td">
                    <div className={`h-4 bg-surface-100 dark:bg-surface-700 rounded ${c === 0 ? 'w-32' : c === cols - 1 ? 'w-16' : 'w-24'}`} />
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}

export function CardSkeleton({ count = 4 }) {
  return (
    <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="card animate-pulse">
          <div className="h-3 w-20 bg-surface-200 dark:bg-surface-700 rounded mb-4" />
          <div className="h-8 w-28 bg-surface-200 dark:bg-surface-700 rounded mb-2" />
          <div className="h-3 w-16 bg-surface-200 dark:bg-surface-700 rounded" />
        </div>
      ))}
    </div>
  )
}
