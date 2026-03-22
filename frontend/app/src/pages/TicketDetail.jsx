import { useParams, Link } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import api from '@/api/axios'
import { useAuthStore } from '@/store/authStore'
import toast from 'react-hot-toast'
import { format } from 'date-fns'
import {
  ArrowLeftIcon, PaperAirplaneIcon, ExclamationCircleIcon,
} from '@heroicons/react/24/outline'

const STATUS_CLS = {
  OPEN:        'badge-blue',
  IN_PROGRESS: 'badge-yellow',
  RESOLVED:    'badge-green',
  CLOSED:      'badge-gray',
}

export default function TicketDetailPage() {
  const { id }   = useParams()
  const { user } = useAuthStore()
  const qc       = useQueryClient()

  const { data: ticket, isLoading } = useQuery({
    queryKey: ['ticket', id],
    queryFn:  () => api.get(`/api/support/tickets/${id}`).then(r => r.data),
  })

  const { register, handleSubmit, reset, formState: { isSubmitting, errors } } = useForm()

  const reply = useMutation({
    mutationFn: body => api.post(`/api/support/tickets/${id}/messages`, body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['ticket', id] })
      toast.success('Reply sent!')
      reset()
    },
    onError: () => toast.error('Failed to send reply'),
  })

  /* ── Loading skeleton ──────────────────────────────────────── */
  if (isLoading) {
    return (
      <div className="max-w-2xl space-y-4">
        {[...Array(3)].map((_, i) => (
          <div key={i} className="h-16 skeleton rounded-2xl" />
        ))}
      </div>
    )
  }

  if (!ticket) {
    return (
      <div className="max-w-2xl">
        <Link to="/support" className="btn-ghost flex items-center gap-2 text-sm w-fit mb-6">
          <ArrowLeftIcon className="w-4 h-4" /> Back
        </Link>
        <div className="card p-8 text-center">
          <ExclamationCircleIcon className="w-12 h-12 text-danger mx-auto mb-3" />
          <p className="font-semibold text-surface-700">Ticket not found</p>
          <p className="text-sm text-surface-400 mt-1">This ticket may have been removed or you may not have access.</p>
        </div>
      </div>
    )
  }

  const messages   = ticket.messages ?? []
  const isClosed   = ['RESOLVED', 'CLOSED'].includes(ticket.status)
  const initials   = `${user?.firstName?.[0] ?? ''}${user?.lastName?.[0] ?? ''}`.toUpperCase() || 'U'

  return (
    <div className="max-w-2xl space-y-6">

      {/* Back */}
      <Link to="/support" className="btn-ghost flex items-center gap-2 text-sm w-fit">
        <ArrowLeftIcon className="w-4 h-4" /> Back to Tickets
      </Link>

      {/* ── Ticket header ───────────────────────────────────── */}
      <div className="card p-6 space-y-2">
        <div className="flex flex-wrap gap-3 items-start justify-between">
          <div className="min-w-0">
            <p className="text-xs text-surface-400 font-mono mb-1">
              #{ticket.ticketNumber ?? id.slice(-6)}
            </p>
            <h1 className="page-title text-lg leading-tight">{ticket.subject}</h1>
          </div>
          <span className={`flex-shrink-0 ${STATUS_CLS[ticket.status] ?? 'badge-gray'}`}>
            {ticket.status?.replace('_', ' ')}
          </span>
        </div>
        <p className="text-xs text-surface-400">
          {ticket.category} · Created{' '}
          {ticket.createdAt && format(new Date(ticket.createdAt), 'dd MMM yyyy, h:mm a')}
        </p>
      </div>

      {/* ── Conversation thread ─────────────────────────────── */}
      <div className="space-y-4">
        {messages.length === 0 && (
          <p className="text-surface-400 text-sm text-center py-6">
            No messages yet. Describe your issue in the box below.
          </p>
        )}

        {messages.map((m, i) => {
          const isAgent = m.senderType === 'AGENT' || m.senderType === 'ADMIN'
          const timeStr = m.createdAt ? format(new Date(m.createdAt), 'h:mm a, dd MMM') : ''

          return (
            <div
              key={i}
              className={`flex gap-3 ${isAgent ? 'justify-start' : 'justify-end'}`}
            >
              {/* Agent avatar */}
              {isAgent && (
                <div className="w-9 h-9 rounded-full bg-gradient-brand text-white text-sm font-bold flex items-center justify-center flex-shrink-0 mt-1">
                  A
                </div>
              )}

              <div className={`max-w-[80%] space-y-1 flex flex-col ${isAgent ? 'items-start' : 'items-end'}`}>
                <div className={`px-4 py-3 rounded-2xl text-sm leading-relaxed ${
                  isAgent
                    ? 'bg-surface-100 text-surface-800 rounded-tl-sm'
                    : 'bg-brand-600 text-white rounded-tr-sm'
                }`}>
                  {m.message ?? m.content}
                </div>
                <p className="text-[10px] text-surface-400">{timeStr}</p>
              </div>

              {/* Customer avatar */}
              {!isAgent && (
                <div className="w-9 h-9 rounded-full bg-surface-200 text-surface-600 text-sm font-bold flex items-center justify-center flex-shrink-0 mt-1">
                  {initials}
                </div>
              )}
            </div>
          )
        })}
      </div>

      {/* ── Reply box ───────────────────────────────────────── */}
      {isClosed ? (
        <div className="card p-4 text-center">
          <p className="text-surface-400 text-sm">
            This ticket is <strong>{ticket.status.toLowerCase()}</strong>. No further replies can be added.
          </p>
        </div>
      ) : (
        <form
          onSubmit={handleSubmit(d => reply.mutate(d))}
          className="card p-5 space-y-3"
        >
          <label className="label">Reply</label>
          <textarea
            rows={4}
            className="input resize-none"
            placeholder="Type your message… (Ctrl+Enter to send)"
            onKeyDown={e => {
              if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') {
                e.preventDefault()
                handleSubmit(d => reply.mutate(d))()
              }
            }}
            {...register('message', { required: 'Message is required', minLength: { value: 5, message: 'Too short' } })}
          />
          {errors.message && (
            <p className="text-danger text-xs">{errors.message.message}</p>
          )}
          <div className="flex gap-3">
            <button
              type="submit"
              disabled={isSubmitting}
              className="btn-primary text-sm flex items-center gap-2"
            >
              <PaperAirplaneIcon className="w-4 h-4" />
              {isSubmitting ? 'Sending…' : 'Send Reply'}
            </button>
          </div>
        </form>
      )}
    </div>
  )
}
