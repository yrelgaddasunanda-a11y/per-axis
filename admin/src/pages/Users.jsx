import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router-dom'
import { usersApi } from '../api'
import StatusBadge from '../components/ui/StatusBadge'
import LoadingSkeleton from '../components/ui/LoadingSkeleton'
import ConfirmDialog from '../components/ui/ConfirmDialog'
import { format } from 'date-fns'
import toast from 'react-hot-toast'
import { MagnifyingGlassIcon } from '@heroicons/react/24/outline'

export default function Users() {
  const [search, setSearch]     = useState('')
  const [role, setRole]         = useState('')
  const [page, setPage]         = useState(0)
  const [banTarget, setBanTarget] = useState(null)
  const [banReason, setBanReason] = useState('')
  const qc = useQueryClient()

  const params = { page, size: 20, ...(search && { search }), ...(role && { role }) }
  const { data, isLoading } = useQuery({
    queryKey: ['users', params],
    queryFn: () => usersApi.list(params),
  })

  const users   = data?.content ?? []
  const maxPage = data?.totalPages ?? 1

  const banMutation = useMutation({
    mutationFn: ({ id, reason }) => usersApi.ban(id, { reason }),
    onSuccess: () => { toast.success('User banned'); setBanTarget(null); setBanReason(''); qc.invalidateQueries(['users']) },
    onError: () => toast.error('Failed to ban user'),
  })

  return (
    <div className="space-y-5">
      <h1 className="section-title">Users <span className="text-surface-400 font-normal text-base">({data?.totalElements?.toLocaleString() ?? 0})</span></h1>

      {/* Filters */}
      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-48">
          <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400" />
          <input value={search} onChange={e => { setSearch(e.target.value); setPage(0) }}
            placeholder="Search by name or email…" className="input pl-9" />
        </div>
        <select value={role} onChange={e => { setRole(e.target.value); setPage(0) }} className="input w-40">
          <option value="">All Roles</option>
          <option value="CUSTOMER">Customer</option>
          <option value="ADMIN">Admin</option>
          <option value="SUPPORT">Support</option>
        </select>
      </div>

      {/* Table */}
      <div className="card p-0 overflow-hidden">
        {isLoading ? <LoadingSkeleton rows={8} cols={6} /> : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-surface-50 dark:bg-surface-800/50 border-b border-surface-100 dark:border-surface-700">
                  <tr>
                    <th className="table-th">User</th><th className="table-th">Role</th>
                    <th className="table-th">Status</th><th className="table-th">Joined</th>
                    <th className="table-th">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-surface-50 dark:divide-surface-700">
                  {users.map(u => (
                    <tr key={u.id} className="hover:bg-surface-50 dark:hover:bg-surface-700/30 transition-colors">
                      <td className="table-td">
                        <div className="flex items-center gap-3">
                          <div className="w-8 h-8 rounded-full bg-gradient-to-br from-primary-400 to-accent-400 flex items-center justify-center text-white text-xs font-semibold flex-shrink-0">
                            {u.firstName?.[0] ?? u.email?.[0]?.toUpperCase()}
                          </div>
                          <div>
                            <Link to={`/users/${u.id}`} className="font-medium hover:text-primary-600 dark:hover:text-primary-400">
                              {u.firstName} {u.lastName}
                            </Link>
                            <p className="text-xs text-surface-400">{u.email}</p>
                          </div>
                        </div>
                      </td>
                      <td className="table-td"><StatusBadge status={u.role ?? 'CUSTOMER'} /></td>
                      <td className="table-td">
                        {u.isBanned
                          ? <span className="badge badge-red">Banned</span>
                          : u.isActive
                          ? <span className="badge badge-green">Active</span>
                          : <span className="badge badge-gray">Inactive</span>}
                      </td>
                      <td className="table-td text-surface-400 text-xs">
                        {u.createdAt ? format(new Date(u.createdAt), 'dd MMM yyyy') : '-'}
                      </td>
                      <td className="table-td">
                        <div className="flex gap-2">
                          <Link to={`/users/${u.id}`} className="text-xs text-primary-600 dark:text-primary-400 hover:underline">View</Link>
                          {u.isBanned
                            ? <button onClick={() => { usersApi.unban(u.id).then(() => { toast.success('Unbanned'); qc.invalidateQueries(['users']) }) }} className="text-xs text-emerald-600 hover:underline">Unban</button>
                            : <button onClick={() => setBanTarget(u)} className="text-xs text-red-500 hover:underline">Ban</button>}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {users.length === 0 && <div className="py-16 text-center text-surface-400">No users found.</div>}
            <div className="flex items-center justify-between px-4 py-3 border-t border-surface-100 dark:border-surface-700">
              <p className="text-xs text-surface-400">Page {page+1} of {maxPage}</p>
              <div className="flex gap-2">
                <button disabled={page===0} onClick={() => setPage(p=>p-1)} className="btn-secondary py-1 px-3 text-xs disabled:opacity-40">Prev</button>
                <button disabled={page>=maxPage-1} onClick={() => setPage(p=>p+1)} className="btn-secondary py-1 px-3 text-xs disabled:opacity-40">Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      {/* Ban Modal */}
      {banTarget && (
        <>
          <div className="fixed inset-0 z-50 bg-black/50 backdrop-blur-sm" onClick={() => setBanTarget(null)} />
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
            <div className="bg-white dark:bg-surface-800 rounded-2xl p-6 max-w-sm w-full shadow-2xl animate-fade-in">
              <h3 className="font-semibold text-lg mb-1">Ban {banTarget.firstName}?</h3>
              <p className="text-sm text-surface-500 mb-4">This user will lose access immediately.</p>
              <label className="label">Reason</label>
              <textarea value={banReason} onChange={e => setBanReason(e.target.value)} rows={3} placeholder="Policy violation..." className="input resize-none mb-4" />
              <div className="flex gap-3 justify-end">
                <button onClick={() => setBanTarget(null)} className="btn-secondary">Cancel</button>
                <button onClick={() => banMutation.mutate({ id: banTarget.id, reason: banReason })} className="btn-danger" disabled={!banReason || banMutation.isPending}>
                  {banMutation.isPending ? 'Banning…' : 'Ban User'}
                </button>
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  )
}
