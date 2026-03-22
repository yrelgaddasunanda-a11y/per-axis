import { useQuery, useMutation } from '@tanstack/react-query'
import { systemApi } from '../api'
import StatusBadge from '../components/ui/StatusBadge'
import toast from 'react-hot-toast'
import { useState } from 'react'
import { ArrowPathIcon } from '@heroicons/react/24/outline'

export default function System() {
  const [savingKey, setSavingKey] = useState('')
  const { data: health, isLoading: healthLoading, refetch } = useQuery({
    queryKey: ['system-health'],
    queryFn: systemApi.health,
    refetchInterval: 60_000,
  })
  const { data: settings = [] } = useQuery({ queryKey: ['settings'], queryFn: systemApi.settings.get })
  const { data: auditData } = useQuery({ queryKey: ['audit-trail'], queryFn: () => systemApi.audit({ size: 20 }) })

  const settingMutation = useMutation({
    mutationFn: (d) => systemApi.settings.save(d),
    onSuccess: () => { toast.success('Setting saved'); setSavingKey('') },
    onError: () => toast.error('Failed to save'),
  })

  const services = Object.entries(health ?? {}).filter(([k]) => k !== 'summary')
  const summary  = health?.summary

  return (
    <div className="space-y-6">
      <h1 className="section-title">System</h1>

      {/* Health */}
      <div className="card">
        <div className="flex items-center justify-between mb-4">
          <h2 className="section-title text-base">Microservice Health</h2>
          <div className="flex items-center gap-3">
            {summary && (
              <span className={`badge ${summary.overall === 'HEALTHY' ? 'badge-green' : summary.overall === 'DOWN' ? 'badge-red' : 'badge-yellow'}`}>
                {summary.overall} · {summary.up}/{summary.total} UP
              </span>
            )}
            <button onClick={() => refetch()} className="btn-secondary py-1.5 px-3 text-xs">
              <ArrowPathIcon className="w-3.5 h-3.5" /> Refresh
            </button>
          </div>
        </div>
        <div className="grid grid-cols-2 lg:grid-cols-3 gap-3">
          {healthLoading ? Array.from({length:6}).map((_,i) => (
            <div key={i} className="animate-pulse h-20 bg-surface-100 dark:bg-surface-700 rounded-xl" />
          )) : services.map(([name, info]) => (
            <div key={name} className="p-4 bg-surface-50 dark:bg-surface-700/50 rounded-xl flex items-center justify-between">
              <div>
                <p className="text-sm font-medium">{name}</p>
                <p className="text-xs text-surface-400 mt-0.5">{info.responseTimeMs}ms</p>
              </div>
              <StatusBadge status={info.status} />
            </div>
          ))}
        </div>
      </div>

      {/* Audit Log */}
      <div className="card">
        <h2 className="section-title mb-4 text-base">Recent Audit Log</h2>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead><tr className="border-b border-surface-100 dark:border-surface-700">
              <th className="table-th">Action</th><th className="table-th">Target</th>
              <th className="table-th">Admin</th><th className="table-th">Time</th>
            </tr></thead>
            <tbody>
              {(auditData?.content ?? []).map((log, i) => (
                <tr key={i} className="border-b border-surface-50 dark:border-surface-700/50 last:border-0">
                  <td className="table-td font-mono text-xs text-primary-600 dark:text-primary-400">{log.action}</td>
                  <td className="table-td text-xs">{log.targetType} — {log.targetSummary ?? log.targetId?.slice(0,8)}</td>
                  <td className="table-td text-xs text-surface-400">{log.adminEmail}</td>
                  <td className="table-td text-xs text-surface-400">
                    {log.createdAt ? new Date(log.createdAt).toLocaleString() : '—'}
                  </td>
                </tr>
              ))}
              {!(auditData?.content?.length) && <tr><td colSpan={4} className="table-td text-center py-8 text-surface-400">No audit logs yet</td></tr>}
            </tbody>
          </table>
        </div>
      </div>

      {/* Settings */}
      <div className="card">
        <h2 className="section-title mb-4 text-base">System Settings</h2>
        <div className="space-y-3">
          {settings.map(s => (
            <div key={s.id ?? s.settingKey} className="flex items-center gap-4 p-3 bg-surface-50 dark:bg-surface-700/50 rounded-xl">
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium">{s.settingKey}</p>
                <p className="text-xs text-surface-400">{s.description}</p>
              </div>
              <input
                defaultValue={s.settingValue}
                className="input w-40 py-1.5 text-xs"
                onBlur={e => {
                  if (e.target.value !== s.settingValue) {
                    settingMutation.mutate({ ...s, settingValue: e.target.value })
                  }
                }}
              />
            </div>
          ))}
          {settings.length === 0 && <p className="text-sm text-surface-400 text-center py-4">No settings configured.</p>}
        </div>
      </div>
    </div>
  )
}
