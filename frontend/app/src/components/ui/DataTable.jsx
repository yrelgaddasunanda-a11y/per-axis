import { useState } from 'react'
import {
  ChevronUpIcon, ChevronDownIcon,
  ChevronLeftIcon, ChevronRightIcon,
} from '@heroicons/react/24/outline'
import EmptyState from './EmptyState'

// ── Skeleton row ──────────────────────────────────────────────
function SkeletonRow({ cols }) {
  return (
    <tr>
      {Array.from({ length: cols }).map((_, i) => (
        <td key={i} className="px-4 py-3.5">
          <div className="skeleton h-4 rounded" />
        </td>
      ))}
    </tr>
  )
}

// ── Sort icon ─────────────────────────────────────────────────
function SortIcon({ active, direction }) {
  if (!active) {
    return (
      <span className="ml-1 flex flex-col opacity-30">
        <ChevronUpIcon className="w-2.5 h-2.5 -mb-0.5" />
        <ChevronDownIcon className="w-2.5 h-2.5" />
      </span>
    )
  }
  return direction === 'asc'
    ? <ChevronUpIcon className="ml-1 w-3.5 h-3.5 text-brand-600 inline-block" />
    : <ChevronDownIcon className="ml-1 w-3.5 h-3.5 text-brand-600 inline-block" />
}

// ── Pagination ────────────────────────────────────────────────
function Pagination({ page, total, pageSize, onChange }) {
  const totalPages = Math.ceil(total / pageSize) || 1
  const startRow   = page * pageSize + 1
  const endRow     = Math.min(startRow + pageSize - 1, total)

  const pages = []
  const start = Math.max(0, page - 2)
  const end   = Math.min(totalPages - 1, page + 2)
  for (let i = start; i <= end; i++) pages.push(i)

  return (
    <div className="flex items-center justify-between px-4 py-3 border-t border-surface-100">
      {/* Showing X-Y of Z */}
      <p className="text-sm text-surface-400">
        {total > 0 ? `Showing ${startRow}–${endRow} of ${total.toLocaleString()}` : '0 results'}
      </p>

      <div className="flex items-center gap-1">
        {/* Prev */}
        <button
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
          className="w-8 h-8 rounded-lg flex items-center justify-center border border-surface-200 text-surface-400 hover:border-brand-400 hover:text-brand-600 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
          aria-label="Previous page"
        >
          <ChevronLeftIcon className="w-4 h-4" />
        </button>

        {/* Page numbers */}
        {start > 0 && (
          <>
            <button onClick={() => onChange(0)} className="w-8 h-8 rounded-lg border border-surface-200 text-xs text-surface-500 hover:border-brand-400 hover:text-brand-600 transition-colors">
              1
            </button>
            {start > 1 && <span className="text-surface-300 text-xs px-0.5">…</span>}
          </>
        )}
        {pages.map(pg => (
          <button
            key={pg}
            onClick={() => onChange(pg)}
            className={`w-8 h-8 rounded-lg text-xs font-semibold transition-colors ${
              pg === page
                ? 'bg-brand-600 text-white border border-brand-600'
                : 'border border-surface-200 text-surface-500 hover:border-brand-400 hover:text-brand-600'
            }`}
          >
            {pg + 1}
          </button>
        ))}
        {end < totalPages - 2 && <span className="text-surface-300 text-xs px-0.5">…</span>}
        {end < totalPages - 1 && (
          <button onClick={() => onChange(totalPages - 1)} className="w-8 h-8 rounded-lg border border-surface-200 text-xs text-surface-500 hover:border-brand-400 hover:text-brand-600 transition-colors">
            {totalPages}
          </button>
        )}

        {/* Next */}
        <button
          disabled={page >= totalPages - 1}
          onClick={() => onChange(page + 1)}
          className="w-8 h-8 rounded-lg flex items-center justify-center border border-surface-200 text-surface-400 hover:border-brand-400 hover:text-brand-600 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
          aria-label="Next page"
        >
          <ChevronRightIcon className="w-4 h-4" />
        </button>
      </div>
    </div>
  )
}

// ── DataTable ─────────────────────────────────────────────────
/**
 * @param {Array<{key: string, label: string, render?: fn, sortable?: boolean}>} columns
 * @param {Array<object>} data
 * @param {boolean} loading
 * @param {string} emptyText
 * @param {function(key, direction)} onSort
 * @param {{ page, total, pageSize, onChange }} pagination
 */
export default function DataTable({
  columns     = [],
  data        = [],
  loading     = false,
  emptyText   = 'No data found',
  onSort,
  pagination,
}) {
  const [sortKey, setSortKey]   = useState(null)
  const [sortDir, setSortDir]   = useState('asc')

  function handleSort(key) {
    if (!onSort) return
    const newDir = sortKey === key && sortDir === 'asc' ? 'desc' : 'asc'
    setSortKey(key)
    setSortDir(newDir)
    onSort(key, newDir)
  }

  return (
    <div className="w-full">
      <div className="overflow-x-auto">
        <table className="w-full">
          {/* Sticky header */}
          <thead className="sticky top-0 z-10 bg-surface-50/90 backdrop-blur-sm">
            <tr className="border-b border-surface-100">
              {columns.map(col => (
                <th
                  key={col.key}
                  className={`px-4 py-3 text-left text-[10px] uppercase tracking-widest text-surface-400 font-semibold whitespace-nowrap select-none ${
                    col.sortable && onSort ? 'cursor-pointer hover:text-brand-600 transition-colors' : ''
                  }`}
                  onClick={col.sortable ? () => handleSort(col.key) : undefined}
                >
                  <span className="inline-flex items-center">
                    {col.label}
                    {col.sortable && onSort && (
                      <SortIcon
                        active={sortKey === col.key}
                        direction={sortDir}
                      />
                    )}
                  </span>
                </th>
              ))}
            </tr>
          </thead>

          <tbody>
            {loading ? (
              // Skeleton rows
              Array.from({ length: 5 }).map((_, i) => (
                <SkeletonRow key={i} cols={columns.length} />
              ))
            ) : data.length === 0 ? (
              <tr>
                <td colSpan={columns.length}>
                  <EmptyState
                    title={emptyText}
                    size="sm"
                  />
                </td>
              </tr>
            ) : (
              data.map((row, rowIdx) => (
                <tr
                  key={row.id ?? row._id ?? rowIdx}
                  className="border-b border-surface-50 hover:bg-surface-50 transition-colors last:border-0"
                >
                  {columns.map(col => (
                    <td key={col.key} className="px-4 py-3.5 text-sm text-surface-700">
                      {col.render ? col.render(row[col.key], row) : (row[col.key] ?? '—')}
                    </td>
                  ))}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      {pagination && !loading && data.length > 0 && (
        <Pagination {...pagination} />
      )}
    </div>
  )
}
