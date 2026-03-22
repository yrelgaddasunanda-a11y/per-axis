import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { useSearchParams } from 'react-router-dom'
import api from '@/api/axios'
import { useAuthStore } from '@/store/authStore'
import toast from 'react-hot-toast'
import {
  PlusIcon, TrashIcon, PencilIcon, ShieldCheckIcon,
  CheckBadgeIcon, ComputerDesktopIcon, DevicePhoneMobileIcon,
  EyeIcon, EyeSlashIcon, LockClosedIcon, MapPinIcon, UserIcon,
} from '@heroicons/react/24/outline'

const TABS = ['Personal Info', 'Security', 'Addresses', 'Sessions']

// ── Pill tab bar ──────────────────────────────────────────────
function TabBar({ active, onChange }) {
  return (
    <div className="bg-surface-100 p-1 rounded-2xl flex gap-1 overflow-x-auto">
      {TABS.map((t, i) => (
        <button
          key={t}
          onClick={() => onChange(i)}
          className={`flex-shrink-0 px-4 py-2 text-sm font-semibold rounded-xl transition-all duration-150 whitespace-nowrap ${
            i === active
              ? 'bg-white shadow-sm text-surface-900'
              : 'text-surface-500 hover:text-surface-700'
          }`}
        >
          {t}
        </button>
      ))}
    </div>
  )
}

export default function ProfilePage() {
  const [searchParams] = useSearchParams()
  const defaultTab = TABS.findIndex(t => t.toLowerCase().includes(searchParams.get('tab') ?? ''))
  const [tab, setTab] = useState(defaultTab >= 0 ? defaultTab : 0)

  const { user, updateUser } = useAuthStore()
  const qc = useQueryClient()
  const displayName = `${user?.firstName ?? ''} ${user?.lastName ?? ''}`.trim() || 'User'
  const initials    = displayName.charAt(0).toUpperCase()

  // ── Tab 0: Personal Info ──────────────────────────────────────
  const { register: ri, handleSubmit: hi, formState: { isSubmitting: isSaving } } = useForm({
    defaultValues: { firstName: user?.firstName, lastName: user?.lastName, phone: user?.phone },
  })
  async function saveProfile(data) {
    const { data: updated } = await api.put('/api/users/me', data)
    updateUser?.(updated)
    toast.success('Profile updated!')
  }

  // ── Tab 1: Security ───────────────────────────────────────────
  const [showPwds, setShowPwds] = useState({ current: false, new: false, confirm: false })
  const { register: rp, handleSubmit: hp, reset: resetPwd, watch, formState: { isSubmitting: isChangingPwd, errors: pwdErrors } } = useForm()
  const newPwd = watch('newPassword')
  async function changePassword(data) {
    await api.put('/api/auth/change-password', { oldPassword: data.currentPassword, newPassword: data.newPassword })
    toast.success('Password changed!')
    resetPwd()
  }

  // ── Tab 2: Addresses ──────────────────────────────────────────
  const { data: addresses = [] } = useQuery({
    queryKey: ['addresses'],
    enabled: tab === 2,
    queryFn: () => api.get('/api/users/me/addresses').then(r => r.data?.content ?? r.data ?? []),
  })
  const deleteAddr = useMutation({
    mutationFn: id => api.delete(`/api/users/me/addresses/${id}`),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['addresses'] }); toast.success('Address removed') },
  })

  // ── Tab 3: Sessions ───────────────────────────────────────────
  const { data: sessions = [] } = useQuery({
    queryKey: ['sessions'],
    enabled: tab === 3,
    queryFn: () => api.get('/api/auth/sessions').then(r => r.data ?? []),
  })
  const revokeSession = useMutation({
    mutationFn: id => api.delete(`/api/auth/sessions/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['sessions'] }),
  })
  const revokeAll = useMutation({
    mutationFn: () => api.delete('/api/auth/sessions'),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['sessions'] }); toast.success('All other sessions revoked') },
  })

  return (
    <div className="max-w-3xl space-y-6 animate-fade-up">

      {/* ── Profile hero ──────────────────────────────────── */}
      <div className="card p-6">
        <div className="flex items-center gap-5">
          {/* Avatar */}
          <div className="relative group cursor-pointer flex-shrink-0">
            <div className="w-20 h-20 rounded-full bg-gradient-brand flex items-center justify-center text-white font-bold text-2xl shadow-glow-sm">
              {initials}
            </div>
            <div className="absolute inset-0 rounded-full bg-black/30 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
              <span className="text-white text-[10px] font-bold">CHANGE</span>
            </div>
          </div>

          {/* Info */}
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 flex-wrap">
              <h1 className="font-display text-xl font-bold text-surface-900">{displayName}</h1>
              {user?.emailVerified && (
                <CheckBadgeIcon className="w-5 h-5 text-brand-500" title="Email verified" />
              )}
            </div>
            <p className="text-surface-400 text-sm mt-0.5">{user?.email}</p>
            <div className="flex gap-2 mt-2 flex-wrap">
              <span className="badge-brand">Member</span>
              {user?.createdAt && (
                <span className="badge-gray">
                  Since {new Date(user.createdAt).getFullYear()}
                </span>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* ── Pill tabs ─────────────────────────────────────── */}
      <TabBar active={tab} onChange={setTab} />

      {/* ── Tab 0: Personal Info ─────────────────────────── */}
      {tab === 0 && (
        <form onSubmit={hi(saveProfile)} className="card p-6 space-y-4">
          <h2 className="section-title flex items-center gap-2">
            <UserIcon className="w-5 h-5 text-brand-600" />
            Personal Information
          </h2>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="label">First Name</label>
              <input className="input" {...ri('firstName', { required: true })} />
            </div>
            <div>
              <label className="label">Last Name</label>
              <input className="input" {...ri('lastName', { required: true })} />
            </div>
          </div>
          <div>
            <label className="label">Phone Number</label>
            <input className="input" type="tel" placeholder="+91 98765 43210" {...ri('phone')} />
          </div>
          <div>
            <label className="label">Email</label>
            <input className="input opacity-60 cursor-not-allowed" value={user?.email ?? ''} disabled readOnly />
            <p className="text-xs text-surface-400 mt-1">Email cannot be changed here.</p>
          </div>
          <button type="submit" disabled={isSaving} className="btn-primary">
            {isSaving ? (
              <><span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" /> Saving…</>
            ) : 'Save Changes'}
          </button>
        </form>
      )}

      {/* ── Tab 1: Security ──────────────────────────────── */}
      {tab === 1 && (
        <div className="space-y-4">
          <form onSubmit={hp(changePassword)} className="card p-6 space-y-4">
            <h2 className="section-title flex items-center gap-2">
              <LockClosedIcon className="w-5 h-5 text-brand-600" />
              Change Password
            </h2>
            {[
              { field: 'currentPassword', label: 'Current Password',      key: 'current' },
              { field: 'newPassword',     label: 'New Password',          key: 'new',     rules: { minLength: { value: 8, message: 'Min 8 characters' } } },
              { field: 'confirmPassword', label: 'Confirm New Password',  key: 'confirm', rules: { validate: v => v === newPwd || "Passwords don't match" } },
            ].map(({ field, label, key, rules }) => (
              <div key={field}>
                <label className="label">{label}</label>
                <div className="relative">
                  <input
                    type={showPwds[key] ? 'text' : 'password'}
                    className="input pr-10"
                    {...rp(field, { required: 'Required', ...rules })}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPwds(s => ({ ...s, [key]: !s[key] }))}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-surface-400 hover:text-surface-600"
                  >
                    {showPwds[key] ? <EyeSlashIcon className="w-4 h-4" /> : <EyeIcon className="w-4 h-4" />}
                  </button>
                </div>
                {pwdErrors[field] && <p className="text-danger text-xs mt-1">{pwdErrors[field].message}</p>}
              </div>
            ))}
            <button type="submit" disabled={isChangingPwd} className="btn-primary">
              {isChangingPwd ? 'Updating…' : 'Change Password'}
            </button>
          </form>

          {/* Active sessions preview */}
          <div className="card p-6 space-y-3">
            <h2 className="section-title flex items-center gap-2">
              <ShieldCheckIcon className="w-5 h-5 text-brand-600" />
              Active Sessions
            </h2>
            {sessions.length === 0 ? (
              <p className="text-sm text-surface-400">No active sessions data available.</p>
            ) : sessions.slice(0, 3).map(s => (
              <div key={s.id} className="flex items-center gap-3">
                {s.deviceType === 'mobile'
                  ? <DevicePhoneMobileIcon className="w-5 h-5 text-surface-400 flex-shrink-0" />
                  : <ComputerDesktopIcon className="w-5 h-5 text-surface-400 flex-shrink-0" />}
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium text-surface-700 truncate">{s.browser ?? 'Unknown browser'}</p>
                  <p className="text-xs text-surface-400 truncate">{s.ip} • {s.location}</p>
                </div>
                {s.current
                  ? <span className="badge-green text-[10px]">This device</span>
                  : <button onClick={() => revokeSession.mutate(s.id)} className="btn-ghost text-xs text-danger hover:bg-danger-light">Sign out</button>
                }
              </div>
            ))}
            {sessions.length > 1 && (
              <button
                onClick={() => revokeAll.mutate()}
                className="btn-outline w-full text-sm text-danger border-danger hover:bg-danger-light mt-2"
              >
                Revoke all other sessions
              </button>
            )}
          </div>
        </div>
      )}

      {/* ── Tab 2: Addresses ─────────────────────────────── */}
      {tab === 2 && (
        <div className="space-y-3">
          <h2 className="section-title flex items-center gap-2">
            <MapPinIcon className="w-5 h-5 text-brand-600" />
            Saved Addresses
          </h2>
          {addresses.map(addr => (
            <div key={addr.id} className="card p-5 flex items-start justify-between gap-4">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2 flex-wrap">
                  <p className="font-semibold text-sm text-surface-900">{addr.name}</p>
                  {addr.isDefault && <span className="badge-green">Default</span>}
                </div>
                <p className="text-sm text-surface-500 mt-1">
                  {addr.addressLine1}{addr.addressLine2 ? `, ${addr.addressLine2}` : ''}
                </p>
                <p className="text-sm text-surface-500">{addr.city}, {addr.state} — {addr.pincode}</p>
                <p className="text-xs text-surface-400 mt-0.5">{addr.phone}</p>
              </div>
              <div className="flex gap-1">
                <button className="btn-icon text-brand-500 hover:bg-brand-50">
                  <PencilIcon className="w-4 h-4" />
                </button>
                <button
                  onClick={() => deleteAddr.mutate(addr.id)}
                  className="btn-icon text-danger hover:bg-danger-light"
                >
                  <TrashIcon className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))}

          {/* Dashed add-new card */}
          <button className="w-full border-2 border-dashed border-surface-200 hover:border-brand-400 hover:bg-brand-50/20 rounded-2xl p-4 flex items-center justify-center gap-2 text-sm text-surface-400 hover:text-brand-600 transition-all duration-150">
            <PlusIcon className="w-5 h-5" />
            Add New Address
          </button>
        </div>
      )}

      {/* ── Tab 3: Sessions ──────────────────────────────── */}
      {tab === 3 && (
        <div className="card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="section-title flex items-center gap-2">
              <ShieldCheckIcon className="w-5 h-5 text-brand-600" />
              Active Sessions
            </h2>
            {sessions.length > 1 && (
              <button
                onClick={() => revokeAll.mutate()}
                className="text-xs text-danger font-semibold hover:underline"
              >
                Revoke all others
              </button>
            )}
          </div>
          {sessions.length === 0 && (
            <p className="text-sm text-surface-400 text-center py-6">No session data available.</p>
          )}
          <div className="space-y-3">
            {sessions.map(s => (
              <div key={s.id} className="flex items-center gap-3 p-3 rounded-xl hover:bg-surface-50 transition-colors">
                {s.deviceType === 'mobile'
                  ? <DevicePhoneMobileIcon className="w-6 h-6 text-surface-400 flex-shrink-0" />
                  : <ComputerDesktopIcon className="w-6 h-6 text-surface-400 flex-shrink-0" />}
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-semibold text-surface-800 truncate">{s.browser ?? 'Unknown'}</p>
                  <p className="text-xs text-surface-400 truncate">{s.ip} {s.location ? `• ${s.location}` : ''}</p>
                </div>
                {s.current
                  ? <span className="badge-green">This device</span>
                  : (
                    <button
                      onClick={() => revokeSession.mutate(s.id)}
                      disabled={revokeSession.isPending}
                      className="text-xs text-danger font-semibold hover:underline"
                    >
                      Sign out
                    </button>
                  )
                }
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  )
}
