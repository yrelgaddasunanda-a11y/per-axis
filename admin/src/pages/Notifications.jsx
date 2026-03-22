import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { broadcastApi, analyticsApi } from '../api'
import toast from 'react-hot-toast'
import { PaperAirplaneIcon, EnvelopeIcon } from '@heroicons/react/24/outline'

const TEMPLATES = {
  welcome: { subject: 'Welcome to Peraxis! 🎉', html: '<h1>Welcome!</h1><p>Thank you for joining Peraxis...</p>' },
  promo:   { subject: 'Exclusive Sale — Up to 50% Off!', html: '<h1>Big Sale!</h1><p>Shop now at peraxis.vaddinaveenkumar.dev...</p>' },
  custom:  { subject: '', html: '' },
}

export default function Notifications() {
  const [form, setForm] = useState({ subject: '', htmlBody: '', targetAudience: 'VERIFIED' })
  const [template, setTemplate] = useState('custom')
  const { data: emailStats } = useQuery({ queryKey: ['email-stats-n'], queryFn: analyticsApi.email })

  const broadcastMutation = useMutation({
    mutationFn: () => broadcastApi.sendEmail(form),
    onSuccess: (d) => toast.success(`Broadcast queued for ${d.recipientCount} recipients!`),
    onError: () => toast.error('Broadcast failed'),
  })

  const applyTemplate = (t) => {
    setTemplate(t)
    if (t !== 'custom') setForm(f => ({ ...f, ...TEMPLATES[t] }))
  }

  return (
    <div className="space-y-6">
      <h1 className="section-title">Notifications & Broadcasts</h1>

      {/* Email Stats */}
      {emailStats && (
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
          {[
            { label: 'Total Sent',    value: emailStats.totalSent },
            { label: 'Delivered',     value: emailStats.delivered },
            { label: 'Failed',        value: emailStats.failed },
            { label: 'Delivery Rate', value: emailStats.deliveryRate },
          ].map(s => (
            <div key={s.label} className="card text-center">
              <p className="text-2xl font-black text-primary-600 dark:text-primary-400">{s.value ?? '—'}</p>
              <p className="text-xs text-surface-400 mt-1">{s.label}</p>
            </div>
          ))}
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Composer */}
        <div className="card space-y-4">
          <h2 className="section-title text-base flex items-center gap-2">
            <EnvelopeIcon className="w-5 h-5" /> Broadcast Email
          </h2>

          {/* Template picker */}
          <div>
            <label className="label">Template</label>
            <div className="flex gap-2">
              {Object.keys(TEMPLATES).map(t => (
                <button key={t} onClick={() => applyTemplate(t)}
                  className={`flex-1 py-2 rounded-xl text-xs font-medium border capitalize transition-colors
                    ${template === t ? 'border-primary-500 bg-primary-50 dark:bg-primary-900/30 text-primary-700 dark:text-primary-400' : 'border-surface-200 dark:border-surface-600 text-surface-500'}`}>
                  {t}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="label">Audience</label>
            <select value={form.targetAudience} onChange={e => setForm(f => ({...f, targetAudience: e.target.value}))} className="input">
              <option value="ALL">All Users</option>
              <option value="VERIFIED">Verified Users</option>
              <option value="ACTIVE_7DAYS">Active in Last 7 Days</option>
            </select>
          </div>

          <div>
            <label className="label">Subject</label>
            <input value={form.subject} onChange={e => setForm(f => ({...f, subject: e.target.value}))} placeholder="Email subject…" className="input" />
          </div>

          <div>
            <label className="label">HTML Body</label>
            <textarea
              value={form.htmlBody}
              onChange={e => setForm(f => ({...f, htmlBody: e.target.value}))}
              rows={10}
              placeholder="<h1>Hello!</h1><p>Your message here...</p>"
              className="input font-mono text-xs resize-y"
            />
          </div>

          <button
            onClick={() => broadcastMutation.mutate()}
            disabled={!form.subject || !form.htmlBody || broadcastMutation.isPending}
            className="btn-primary w-full justify-center"
          >
            <PaperAirplaneIcon className="w-4 h-4" />
            {broadcastMutation.isPending ? 'Queuing…' : 'Send Broadcast'}
          </button>
        </div>

        {/* Preview */}
        <div className="card">
          <h2 className="section-title text-base mb-4">Preview</h2>
          <div className="border border-surface-200 dark:border-surface-600 rounded-xl overflow-auto">
            {form.subject && (
              <div className="px-4 py-2 border-b border-surface-100 dark:border-surface-700 bg-surface-50 dark:bg-surface-700/50">
                <p className="text-xs text-surface-400">Subject</p>
                <p className="text-sm font-medium">{form.subject}</p>
              </div>
            )}
            <div className="p-4 min-h-48">
              {form.htmlBody
                ? <div className="text-sm" dangerouslySetInnerHTML={{ __html: form.htmlBody }} />
                : <p className="text-surface-400 text-sm">Email preview will appear here…</p>}
            </div>
          </div>
          {form.targetAudience && (
            <p className="text-xs text-surface-400 mt-3">
              Will be sent to: <span className="font-medium text-primary-600 dark:text-primary-400">{form.targetAudience}</span> users
            </p>
          )}
        </div>
      </div>
    </div>
  )
}
