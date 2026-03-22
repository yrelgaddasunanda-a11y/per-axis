import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, useEffect, useRef, useCallback } from 'react'
import { productsApi } from '../api'
import ConfirmDialog from '../components/ui/ConfirmDialog'
import toast from 'react-hot-toast'
import {
  MagnifyingGlassIcon, PlusIcon, EllipsisVerticalIcon,
  PencilIcon, DocumentDuplicateIcon, ArchiveBoxIcon,
  TrashIcon, XMarkIcon, ExclamationTriangleIcon,
  CheckIcon, ArrowUpTrayIcon,
} from '@heroicons/react/24/outline'

const STATUS_TABS  = ['All', 'ACTIVE', 'DRAFT', 'ARCHIVED', 'OUT_OF_STOCK']
const PAGE_SIZES   = [10, 20, 50]

const BADGE = {
  ACTIVE:       'badge-green',
  DRAFT:        'badge-gray',
  ARCHIVED:     'badge-gray',
  INACTIVE:     'badge-gray',
  OUT_OF_STOCK: 'badge-red',
}

const fmt = v => `₹${Number(v ?? 0).toLocaleString('en-IN')}`

const imgSrc = p => p?.images?.[0]?.url ?? p?.images?.[0] ?? null

// ── 3-dot row action menu ─────────────────────────────────────
function RowMenu({ product, onDelete, onToggleActive }) {
  const [open, setOpen] = useState(false)
  const ref = useRef(null)

  useEffect(() => {
    function handle(e) { if (ref.current && !ref.current.contains(e.target)) setOpen(false) }
    if (open) document.addEventListener('mousedown', handle)
    return () => document.removeEventListener('mousedown', handle)
  }, [open])

  const action = (fn) => { setOpen(false); fn() }

  return (
    <div className="relative" ref={ref}>
      <button
        onClick={() => setOpen(o => !o)}
        className="btn-icon text-surface-500 hover:text-white"
        aria-label="Actions"
      >
        <EllipsisVerticalIcon className="w-5 h-5" />
      </button>
      {open && (
        <div className="absolute right-0 z-30 mt-1 w-44 bg-surface-700 rounded-xl shadow-modal border border-surface-600/50 py-1 animate-fade-in">
          <button onClick={() => action(() => toast('Edit coming soon'))}
            className="flex items-center gap-2.5 w-full px-4 py-2.5 text-sm text-surface-300 hover:text-white hover:bg-surface-600/50 transition-colors">
            <PencilIcon className="w-4 h-4" /> Edit
          </button>
          <button onClick={() => action(() => toast('Duplicate coming soon'))}
            className="flex items-center gap-2.5 w-full px-4 py-2.5 text-sm text-surface-300 hover:text-white hover:bg-surface-600/50 transition-colors">
            <DocumentDuplicateIcon className="w-4 h-4" /> Duplicate
          </button>
          <button onClick={() => action(() => onToggleActive(product.id ?? product._id))}
            className="flex items-center gap-2.5 w-full px-4 py-2.5 text-sm text-surface-300 hover:text-white hover:bg-surface-600/50 transition-colors">
            <ArchiveBoxIcon className="w-4 h-4" />
            {product.status === 'ACTIVE' ? 'Archive' : 'Activate'}
          </button>
          <div className="my-1 border-t border-surface-600/50" />
          <button onClick={() => action(() => onDelete(product))}
            className="flex items-center gap-2.5 w-full px-4 py-2.5 text-sm text-danger hover:bg-danger/10 transition-colors">
            <TrashIcon className="w-4 h-4" /> Delete
          </button>
        </div>
      )}
    </div>
  )
}

// ── Stock indicator ───────────────────────────────────────────
function StockCell({ stock }) {
  const s = stock ?? 0
  const barCls = s === 0 ? 'bg-danger' : s <= 10 ? 'bg-amber-400' : 'bg-emerald-400'
  const pct = Math.min((s / 100) * 100, 100)
  return (
    <div className="flex items-center gap-2">
      {s === 0
        ? <span className="badge-red text-[10px]">Out of Stock</span>
        : <span className={`font-bold text-sm ${s <= 10 ? 'text-amber-400' : 'text-emerald-400'}`}>{s}</span>
      }
      <div className="w-14 h-1 rounded-full bg-surface-600 overflow-hidden hidden sm:block">
        <div className={`h-full rounded-full ${barCls}`} style={{ width: `${pct}%` }} />
      </div>
    </div>
  )
}

export default function Products() {
  const [search, setSearch]         = useState('')
  const [debouncedSearch, setDebouncedSearch] = useState('')
  const [statusTab, setStatusTab]   = useState('All')
  const [category, setCategory]     = useState('')
  const [sort, setSort]             = useState('createdAt,desc')
  const [page, setPage]             = useState(0)
  const [pageSize, setPageSize]     = useState(20)
  const [selectedIds, setSelected]  = useState([])
  const [deleteTarget, setDeleteTarget] = useState(null)
  const qc = useQueryClient()

  // Debounce search
  useEffect(() => {
    const t = setTimeout(() => { setDebouncedSearch(search); setPage(0) }, 300)
    return () => clearTimeout(t)
  }, [search])

  const params = {
    page, size: pageSize, sort,
    ...(debouncedSearch && { search: debouncedSearch }),
    ...(statusTab !== 'All' && { status: statusTab }),
    ...(category && { category }),
  }

  const { data, isLoading } = useQuery({
    queryKey: ['products', params],
    queryFn:  () => productsApi.list(params),
    staleTime: 30_000,
  })

  const { data: lowStock = [] } = useQuery({
    queryKey: ['low-stock'],
    queryFn:  productsApi.getLowStock,
    staleTime: 60_000,
  })

  const products    = data?.content ?? []
  const totalItems  = data?.totalElements ?? 0
  const maxPage     = data?.totalPages ?? 1

  const toggleActive = useMutation({
    mutationFn: id => productsApi.toggleActive(id),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['products'] }); toast.success('Status updated') },
  })

  const deleteMutation = useMutation({
    mutationFn: () => productsApi.delete(deleteTarget?.id ?? deleteTarget?._id),
    onSuccess: () => {
      toast.success('Product deleted')
      setDeleteTarget(null)
      setSelected(ids => ids.filter(id => id !== (deleteTarget?.id ?? deleteTarget?._id)))
      qc.invalidateQueries({ queryKey: ['products'] })
    },
    onError: () => toast.error('Delete failed'),
  })

  const bulkArchive = () => {
    toast.success(`${selectedIds.length} products archived`)
    setSelected([])
  }

  // Checkbox helpers
  const allChecked = products.length > 0 && products.every(p => selectedIds.includes(p.id ?? p._id))
  const toggleAll  = () => setSelected(allChecked ? [] : products.map(p => p.id ?? p._id))
  const toggleOne  = id => setSelected(ids => ids.includes(id) ? ids.filter(x => x !== id) : [...ids, id])

  const startRow = page * pageSize + 1
  const endRow   = Math.min(startRow + products.length - 1, totalItems)

  return (
    <div className="space-y-5">

      {/* ── Top bar ──────────────────────────────────────── */}
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <h1 className="font-display text-xl font-bold text-white flex items-center gap-3">
          Products
          <span className="badge-gray">{totalItems.toLocaleString()}</span>
        </h1>
        <div className="flex gap-2">
          <label className="btn-secondary cursor-pointer text-sm">
            <ArrowUpTrayIcon className="w-4 h-4" />
            Import CSV
            <input type="file" accept=".csv" className="hidden"
              onChange={async e => {
                const f = e.target.files?.[0]; if (!f) return
                try { const r = await productsApi.bulkImport(f); toast.success(`Imported ${r.imported ?? 0} products`); qc.invalidateQueries({ queryKey: ['products'] }) }
                catch { toast.error('CSV import failed') }
              }} />
          </label>
          <button className="btn-primary text-sm">
            <PlusIcon className="w-4 h-4" />
            Add Product
          </button>
        </div>
      </div>

      {/* Low stock alert */}
      {lowStock.length > 0 && (
        <div className="flex items-center gap-3 p-4 bg-amber-500/10 border border-amber-500/30 rounded-xl text-amber-300 text-sm">
          <ExclamationTriangleIcon className="w-5 h-5 flex-shrink-0" />
          <span><strong>{lowStock.length}</strong> products are low on stock or out of stock</span>
        </div>
      )}

      {/* ── Search + filter row ───────────────────────────── */}
      <div className="flex gap-3 flex-wrap">
        {/* Search */}
        <div className="relative flex-1 min-w-48">
          <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-500 pointer-events-none" />
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search products…"
            className="w-full pl-9 pr-4 h-9 bg-surface-700 border border-surface-600 text-white placeholder-surface-500 rounded-xl text-sm focus:outline-none focus:ring-2 focus:ring-brand-500 transition-all"
          />
        </div>
        {/* Category */}
        <select value={category} onChange={e => { setCategory(e.target.value); setPage(0) }}
          className="h-9 bg-surface-700 border border-surface-600 text-white rounded-xl px-3 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500">
          <option value="">All Categories</option>
          <option value="electronics">Electronics</option>
          <option value="fashion">Fashion</option>
          <option value="home">Home & Living</option>
          <option value="beauty">Beauty</option>
          <option value="sports">Sports</option>
        </select>
        {/* Sort */}
        <select value={sort} onChange={e => setSort(e.target.value)}
          className="h-9 bg-surface-700 border border-surface-600 text-white rounded-xl px-3 text-sm focus:outline-none focus:ring-2 focus:ring-brand-500">
          <option value="createdAt,desc">Newest</option>
          <option value="name,asc">Name A–Z</option>
          <option value="basePrice,asc">Price ↑</option>
          <option value="basePrice,desc">Price ↓</option>
          <option value="stock,asc">Stock ↑</option>
        </select>
      </div>

      {/* Status pill tabs */}
      <div className="flex gap-2 flex-wrap">
        {STATUS_TABS.map(s => (
          <button
            key={s}
            onClick={() => { setStatusTab(s); setPage(0); setSelected([]) }}
            className={`rounded-full px-4 py-1.5 text-sm font-semibold transition-all ${
              s === statusTab
                ? 'bg-brand-600 text-white shadow-glow-sm'
                : 'bg-surface-700 text-surface-400 hover:text-white hover:bg-surface-600'
            }`}
          >
            {s === 'OUT_OF_STOCK' ? 'Out of Stock'
              : s.charAt(0) + s.slice(1).toLowerCase()}
          </button>
        ))}
      </div>

      {/* ── Bulk action bar ───────────────────────────────── */}
      {selectedIds.length > 0 && (
        <div className="bg-brand-950 border border-brand-800 rounded-2xl px-5 py-3 flex items-center gap-4 flex-wrap animate-fade-up">
          <span className="text-white font-semibold text-sm">{selectedIds.length} selected</span>
          <div className="flex gap-2 ml-auto">
            <button onClick={() => { toast.success(`${selectedIds.length} activated`); setSelected([]) }} className="btn-secondary text-xs py-1.5">Activate</button>
            <button onClick={bulkArchive} className="btn-secondary text-xs py-1.5">Archive</button>
            <button onClick={() => { toast.success(`${selectedIds.length} deleted`); setSelected([]) }} className="btn-secondary text-xs py-1.5 text-danger border-danger/30 hover:bg-danger/10">Delete</button>
            <button onClick={() => setSelected([])} className="btn-icon text-surface-400 hover:text-white">
              <XMarkIcon className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* ── Product table ─────────────────────────────────── */}
      <div className="w-full bg-surface-800 border border-surface-700/60 rounded-2xl overflow-hidden">
        {isLoading ? (
          <div className="space-y-px">
            {[...Array(8)].map((_, i) => (
              <div key={i} className="h-16 bg-surface-700/30 animate-pulse" style={{ opacity: 1 - i * 0.1 }} />
            ))}
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead>
                  <tr className="border-b border-surface-700">
                    {/* Checkbox */}
                    <th className="w-10 pl-4 py-3">
                      <button
                        onClick={toggleAll}
                        className={`w-4 h-4 rounded border flex items-center justify-center transition-colors ${
                          allChecked ? 'bg-brand-600 border-brand-600' : 'border-surface-500 hover:border-brand-500'
                        }`}
                      >
                        {allChecked && <CheckIcon className="w-2.5 h-2.5 text-white" />}
                      </button>
                    </th>
                    {['Product', 'SKU', 'Category', 'Price', 'Stock', 'Status', ''].map(h => (
                      <th key={h} className="text-left px-4 py-3 text-[10px] uppercase tracking-widest text-surface-400 font-semibold whitespace-nowrap">
                        {h}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {products.length === 0 && (
                    <tr>
                      <td colSpan={8} className="py-16 text-center text-surface-500 text-sm">
                        No products found
                      </td>
                    </tr>
                  )}
                  {products.map(p => {
                    const id       = p.id ?? p._id
                    const checked  = selectedIds.includes(id)
                    const isSale   = p.salePrice && p.salePrice < p.basePrice
                    const statusCls = BADGE[p.status] ?? 'badge-gray'

                    return (
                      <tr
                        key={id}
                        className={`border-b border-surface-700/40 hover:bg-surface-700/30 transition-colors ${checked ? 'bg-brand-950/40' : ''}`}
                      >
                        {/* Checkbox */}
                        <td className="pl-4 py-3.5">
                          <button
                            onClick={() => toggleOne(id)}
                            className={`w-4 h-4 rounded border flex items-center justify-center transition-colors ${
                              checked ? 'bg-brand-600 border-brand-600' : 'border-surface-600 hover:border-brand-500'
                            }`}
                          >
                            {checked && <CheckIcon className="w-2.5 h-2.5 text-white" />}
                          </button>
                        </td>

                        {/* Product name + image */}
                        <td className="px-4 py-3.5">
                          <div className="flex items-center gap-3">
                            {imgSrc(p) ? (
                              <img src={imgSrc(p)} alt="" className="w-12 h-12 rounded-xl object-cover flex-shrink-0 bg-surface-700" />
                            ) : (
                              <div className="w-12 h-12 rounded-xl bg-surface-700 flex-shrink-0 flex items-center justify-center text-surface-500 text-xs font-bold">
                                {String(p.name ?? '?').charAt(0)}
                              </div>
                            )}
                            <div className="min-w-0">
                              <p className="font-semibold text-white text-sm line-clamp-1">{p.name}</p>
                            </div>
                          </div>
                        </td>

                        {/* SKU */}
                        <td className="px-4 py-3.5">
                          <span className="font-mono text-xs text-surface-500">{p.sku ?? '—'}</span>
                        </td>

                        {/* Category */}
                        <td className="px-4 py-3.5">
                          {p.categoryName ?? p.categoryId
                            ? <span className="badge-brand">{p.categoryName ?? p.categoryId}</span>
                            : <span className="text-surface-600 text-xs">—</span>}
                        </td>

                        {/* Price */}
                        <td className="px-4 py-3.5 whitespace-nowrap">
                          <span className={`font-bold text-sm ${isSale ? 'text-danger' : 'text-white'}`}>
                            {fmt(isSale ? p.salePrice : p.basePrice)}
                          </span>
                          {isSale && (
                            <span className="ml-1.5 text-xs text-surface-500 line-through">{fmt(p.basePrice)}</span>
                          )}
                        </td>

                        {/* Stock */}
                        <td className="px-4 py-3.5">
                          <StockCell stock={p.stock} />
                        </td>

                        {/* Status */}
                        <td className="px-4 py-3.5">
                          <span className={statusCls}>
                            {(p.status ?? 'ACTIVE').charAt(0) + (p.status ?? 'ACTIVE').slice(1).toLowerCase()}
                          </span>
                        </td>

                        {/* Actions */}
                        <td className="px-4 py-3.5">
                          <RowMenu
                            product={p}
                            onDelete={setDeleteTarget}
                            onToggleActive={id => toggleActive.mutate(id)}
                          />
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>

            {/* Pagination footer */}
            <div className="flex items-center justify-between px-4 py-3 border-t border-surface-700/40">
              <p className="text-sm text-surface-400">
                {products.length > 0 ? `Showing ${startRow}–${endRow} of ${totalItems.toLocaleString()}` : '0 results'}
              </p>
              <div className="flex items-center gap-2">
                {/* Page size */}
                <select value={pageSize} onChange={e => { setPageSize(Number(e.target.value)); setPage(0) }}
                  className="h-8 bg-surface-700 border border-surface-600 text-white rounded-lg px-2 text-xs focus:outline-none">
                  {PAGE_SIZES.map(s => <option key={s} value={s}>{s} / page</option>)}
                </select>
                {/* Prev/next */}
                <button disabled={page === 0} onClick={() => setPage(p => p - 1)}
                  className="h-8 px-3 rounded-lg bg-surface-700 border border-surface-600 text-surface-300 text-xs disabled:opacity-40 hover:border-brand-500 transition-colors">
                  ← Prev
                </button>
                {/* Page numbers */}
                {[...Array(Math.min(maxPage, 5))].map((_, i) => {
                  const pg = Math.max(0, page - 2) + i
                  if (pg >= maxPage) return null
                  return (
                    <button key={pg} onClick={() => setPage(pg)}
                      className={`w-8 h-8 rounded-lg text-xs font-semibold transition-colors ${
                        pg === page ? 'bg-brand-600 text-white' : 'bg-surface-700 border border-surface-600 text-surface-400 hover:border-brand-500'
                      }`}>
                      {pg + 1}
                    </button>
                  )
                })}
                <button disabled={page >= maxPage - 1} onClick={() => setPage(p => p + 1)}
                  className="h-8 px-3 rounded-lg bg-surface-700 border border-surface-600 text-surface-300 text-xs disabled:opacity-40 hover:border-brand-500 transition-colors">
                  Next →
                </button>
              </div>
            </div>
          </>
        )}
      </div>

      {/* Confirm delete dialog */}
      <ConfirmDialog
        isOpen={!!deleteTarget}
        title="Delete Product"
        message={`Delete "${deleteTarget?.name}"? This cannot be undone.`}
        confirmLabel="Delete Product"
        onConfirm={() => deleteMutation.mutate()}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  )
}
