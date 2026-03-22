import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useParams, useNavigate } from 'react-router-dom'
import { usersApi } from '../api'
import StatusBadge from '../components/ui/StatusBadge'
import { ArrowLeftIcon } from '@heroicons/react/24/outline'
import toast from 'react-hot-toast'
import { format } from 'date-fns'

export default function UserDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const qc = useQueryClient()

  const { data: user, isLoading } = useQuery({ queryKey: ['user', id], queryFn: () => usersApi.get(id) })
  const { data: orders = [] } = useQuery({ queryKey: ['user-orders', id], queryFn: () => usersApi.getOrders(id) })

  const verifyMutation = useMutation({
    mutationFn: () => usersApi.verifyEmail(id),
    onSuccess: () => { toast.success('Email verified'); qc.invalidateQueries(['user', id]) },
  })

  const changeMutation = useMutation({
    mutationFn: (role) => usersApi.changeRole(id, { role }),
    onSuccess: () => { toast.success('Role updated'); qc.invalidateQueries(['user', id]) },
  })

  const revokeMutation = useMutation({
    mutationFn: () => usersApi.revokeSessions(id),
    onSuccess: () => toast.success('Sessions revoked'),
  })

  if (isLoading) return <div className="animate-pulse space-y-4">
    {[80,160,280].map((h,i) => <div key={i} style={{height:h}} className="bg-surface-200 dark:bg-surface-700 rounded-2xl" />)}
  </div>
  if (!user) return <div className="text-center py-20 text-surface-400">User not found</div>

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <button onClick={() => navigate(-1)} className="btn-secondary py-2"><ArrowLeftIcon className="w-4 h-4" /> Back</button>
        <div className="flex items-center gap-3">
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-primary-400 to-accent-400 flex items-center justify-center text-white font-bold text-lg">
            {user.firstName?.[0]}{user.lastName?.[0]}
          </div>
          <div>
            <h1 className="section-title">{user.firstName} {user.lastName}</h1>
            <p className="text-sm text-surface-400">{user.email}</p>
          </div>
        </div>
        <div className="ml-auto flex items-center gap-2">
          <StatusBadge status={user.role} />
          {user.isBanned && <span className="badge badge-red">Banned</span>}
          {!user.emailVerified && <span className="badge badge-yellow">Unverified</span>}
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Profile info */}
        <div className="card">
          <h2 className="section-title mb-4">Profile</h2>
          <dl className="space-y-3 text-sm">
            {[
              ['Email',    user.email],
              ['Phone',    user.phone ?? '—'],
              ['Role',     user.role],
              ['Verified', user.emailVerified ? 'Yes' : 'No'],
              ['Banned',   user.isBanned ? `Yes — ${user.banReason}` : 'No'],
              ['Joined',   user.createdAt ? format(new Date(user.createdAt), 'dd MMM yyyy') : '—'],
            ].map(([k,v]) => (
              <div key={k} className="flex justify-between">
                <dt className="text-surface-400">{k}</dt>
                <dd className="font-medium">{v}</dd>
              </div>
            ))}
          </dl>
        </div>

        {/* Actions */}
        <div className="card">
          <h2 className="section-title mb-4">Admin Actions</h2>
          <div className="space-y-3">
            {!user.emailVerified && (
              <button onClick={() => verifyMutation.mutate()} disabled={verifyMutation.isPending} className="btn-primary w-full justify-center">
                Manually Verify Email
              </button>
            )}
            <div>
              <label className="label">Change Role</label>
              <div className="flex gap-2">
                {['CUSTOMER','SUPPORT','ADMIN'].map(r => (
                  <button key={r} onClick={() => changeMutation.mutate(r)}
                    className={`flex-1 py-2 rounded-xl text-xs font-semibold border transition-colors ${user.role === r ? 'border-primary-500 bg-primary-50 dark:bg-primary-900/30 text-primary-700 dark:text-primary-400' : 'border-surface-200 dark:border-surface-600 text-surface-600 dark:text-surface-400 hover:border-primary-300'}`}
                  >{r}</button>
                ))}
              </div>
            </div>
            <button onClick={() => revokeMutation.mutate()} className="btn-secondary w-full justify-center">
              Revoke All Sessions
            </button>
          </div>
        </div>
      </div>

      {/* Order history */}
      <div className="card">
        <h2 className="section-title mb-4">Recent Orders ({orders.length})</h2>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead><tr className="border-b border-surface-100 dark:border-surface-700">
              <th className="table-th">Order #</th><th className="table-th">Status</th>
              <th className="table-th text-right">Total</th><th className="table-th">Date</th>
            </tr></thead>
            <tbody>
              {orders.map((o, i) => (
                <tr key={i} className="border-b border-surface-50 dark:border-surface-700/50 last:border-0">
                  <td className="table-td font-medium">{o.orderNumber || o.col0}</td>
                  <td className="table-td"><StatusBadge status={o.status || o.col1} /></td>
                  <td className="table-td text-right">₹{Number(o.totalAmount ?? o.col2 ?? 0).toLocaleString()}</td>
                  <td className="table-td text-xs text-surface-400">{o.createdAt ? format(new Date(o.createdAt), 'dd MMM yyyy') : '-'}</td>
                </tr>
              ))}
              {orders.length === 0 && <tr><td colSpan={4} className="table-td text-center text-surface-400 py-8">No orders yet</td></tr>}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
