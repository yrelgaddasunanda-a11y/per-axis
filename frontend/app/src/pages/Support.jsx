import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import api from '@/api/axios'
import toast from 'react-hot-toast'
import { PlusIcon, LifebuoyIcon, XMarkIcon } from '@heroicons/react/24/outline'
import { format } from 'date-fns'
import EmptyState from '@/components/ui/EmptyState'
import Modal from '@/components/ui/Modal'

const STATUS_CLS = {
  OPEN:        'badge-blue',
  IN_PROGRESS: 'badge-yellow',
  RESOLVED:    'badge-green',
  CLOSED:      'badge-gray',
}

const CATEGORIES = [
  'Product Issue', 'Order Problem', 'Payment Issue',
  'Return / Refund', 'Technical Issue', 'Other',
]

export default function SupportPage() {
  const [showModal, setShowModal] = useState(false)
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['tickets'],
    queryFn:  () => api.get('/api/support/tickets').then(r => r.data?.content ?? r.data ?? []),
  })
  const tickets = data ?? []

  const { register, handleSubmit, reset, formState: { isSubmitting, errors } } = useForm()

  const create = useMutation({
    mutationFn: body => api.post('/api/support/tickets', body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['tickets'] })
      toast.success('Ticket created!')
      reset()
      setShowModal(false)
    },
    onError: () => toast.error('Could not create ticket'),
  })

  return (
    <div className="max-w-3xl space-y-6">

      {/* Header */}
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <h1 className="page-title">Support Tickets</h1>
        <button onClick={() => setShowModal(true)} className="btn-primary text-sm">
          <PlusIcon className="w-4 h-4" />
          New Ticket
        </button>
      </div>

      {/* ── Ticket list ─────────────────────────────────────── */}
      {isLoading ? (
        <div className="space-y-3">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-16 skeleton rounded-2xl" />
          ))}
        </div>
      ) : tickets.length > 0 ? (
        <div className="card divide-y divide-surface-50 p-0 overflow-hidden">
          {tickets.map(t => (
            <Link
              to={`/support/${t.id}`}
              key={t.id}
              className="flex items-center justify-between gap-4 p-5 hover:bg-surface-50 transition-colors group"
            >
              <div className="min-w-0">
                <p className="font-semibold text-sm text-surface-900 group-hover:text-brand-700 transition-colors truncate">
                  #{t.ticketNumber ?? t.id?.slice(-6)} — {t.subject}
                </p>
                <p className="text-xs text-surface-400 mt-0.5">
                  {t.category} · {t.createdAt && format(new Date(t.createdAt), 'dd MMM yyyy')}
                </p>
              </div>
              <span className={`flex-shrink-0 ${STATUS_CLS[t.status] ?? 'badge-gray'}`}>
                {t.status?.replace('_', ' ')}
              </span>
            </Link>
          ))}
        </div>
      ) : (
        <EmptyState
          icon={LifebuoyIcon}
          title="No support tickets"
          description="Need help with an order or product? Create a ticket and our team will get back to you."
          action={{ label: 'Create Ticket', onClick: () => setShowModal(true) }}
        />
      )}

      {/* ── New ticket modal ─────────────────────────────────── */}
      <Modal
        isOpen={showModal}
        onClose={() => setShowModal(false)}
        title="New Support Ticket"
        size="md"
      >
        <form onSubmit={handleSubmit(d => create.mutate(d))} className="space-y-4">
          {/* Category */}
          <div>
            <label className="label">Category</label>
            <select className="input" {...register('category', { required: 'Required' })}>
              <option value="">Select category…</option>
              {CATEGORIES.map(c => <option key={c} value={c}>{c}</option>)}
            </select>
            {errors.category && <p className="text-danger text-xs mt-1">{errors.category.message}</p>}
          </div>

          {/* Subject */}
          <div>
            <label className="label">Subject</label>
            <input
              className="input"
              placeholder="Brief description of your issue"
              {...register('subject', { required: 'Required', minLength: { value: 5, message: 'Min 5 characters' } })}
            />
            {errors.subject && <p className="text-danger text-xs mt-1">{errors.subject.message}</p>}
          </div>

          {/* Message */}
          <div>
            <label className="label">Message</label>
            <textarea
              rows={4}
              className="input resize-none"
              placeholder="Describe your issue in detail…"
              {...register('message', { required: 'Required', minLength: { value: 20, message: 'Min 20 characters' } })}
            />
            {errors.message && <p className="text-danger text-xs mt-1">{errors.message.message}</p>}
          </div>

          {/* Actions */}
          <div className="flex gap-3 pt-1">
            <button
              type="submit"
              disabled={isSubmitting}
              className="btn-primary flex-1"
            >
              {isSubmitting ? 'Creating…' : 'Submit Ticket'}
            </button>
            <button
              type="button"
              onClick={() => setShowModal(false)}
              className="btn-ghost"
            >
              Cancel
            </button>
          </div>
        </form>
      </Modal>
    </div>
  )
}
