import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useParams, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { supportApi } from '../api'
import StatusBadge from '../components/ui/StatusBadge'
import { ArrowLeftIcon, PaperAirplaneIcon } from '@heroicons/react/24/outline'
import toast from 'react-hot-toast'
import { format } from 'date-fns'
import clsx from 'clsx'

export default function TicketDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [reply, setReply] = useState('')
  const [isInternal, setIsInternal] = useState(false)
  const [newStatus, setNewStatus] = useState('')
  const [newPriority, setNewPriority] = useState('')

  const { data: ticket, isLoading } = useQuery({ queryKey: ['ticket', id], queryFn: () => supportApi.get(id) })

  const replyMutation = useMutation({
    mutationFn: () => supportApi.reply(id, { message: reply, isInternal }),
    onSuccess: () => { toast.success('Reply sent'); setReply(''); qc.invalidateQueries(['ticket', id]) },
    onError: () => toast.error('Failed to send reply'),
  })

  const statusMutation = useMutation({
    mutationFn: (status) => supportApi.status(id, { status }),
    onSuccess: () => { toast.success('Status updated'); qc.invalidateQueries(['ticket', id]) },
  })

  const priorityMutation = useMutation({
    mutationFn: (priority) => supportApi.priority(id, { priority }),
    onSuccess: () => { toast.success('Priority updated'); qc.invalidateQueries(['ticket', id]) },
  })

  if (isLoading) return <div className="animate-pulse space-y-4">
    {[80,400,200].map((h,i) => <div key={i} style={{height:h}} className="bg-surface-200 dark:bg-surface-700 rounded-2xl" />)}
  </div>
  if (!ticket) return <div className="text-center py-20 text-surface-400">Ticket not found</div>

  const messages = ticket.messages ?? []

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex items-start gap-3">
        <button onClick={() => navigate(-1)} className="btn-secondary py-2 mt-0.5"><ArrowLeftIcon className="w-4 h-4" /> Back</button>
        <div className="flex-1">
          <h1 className="section-title">{ticket.subject}</h1>
          <div className="flex items-center gap-2 mt-1">
            <p className="text-sm text-surface-400">#{id.slice(0,8)} · {ticket.userEmail}</p>
            <StatusBadge status={ticket.status} />
            <StatusBadge status={ticket.priority} />
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Conversation */}
        <div className="lg:col-span-2 space-y-4">
          {/* Original message */}
          <div className="card">
            <div className="flex items-center justify-between mb-3">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 rounded-full bg-surface-200 dark:bg-surface-700 flex items-center justify-center text-xs font-semibold">
                  {ticket.userName?.[0] ?? 'U'}
                </div>
                <div>
                  <p className="text-sm font-medium">{ticket.userName ?? 'Customer'}</p>
                  <p className="text-xs text-surface-400">{ticket.createdAt ? format(new Date(ticket.createdAt), 'dd MMM yyyy, HH:mm') : ''}</p>
                </div>
              </div>
            </div>
            <p className="text-sm text-surface-700 dark:text-surface-300 whitespace-pre-wrap">{ticket.description}</p>
          </div>

          {/* Messages */}
          {messages.map((msg, i) => (
            <div key={i} className={clsx('card', msg.isInternal && 'border-amber-200 dark:border-amber-800/40 bg-amber-50/50 dark:bg-amber-900/10')}>
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-2">
                  <div className={clsx('w-8 h-8 rounded-full flex items-center justify-center text-xs font-semibold text-white',
                    msg.senderRole === 'ADMIN' ? 'bg-primary-500' : 'bg-surface-400')}>
                    {msg.senderName?.[0] ?? '?'}
                  </div>
                  <div>
                    <p className="text-sm font-medium">{msg.senderName}</p>
                    <p className="text-xs text-surface-400">{msg.sentAt ? format(new Date(msg.sentAt), 'dd MMM yyyy, HH:mm') : ''}</p>
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  {msg.isInternal && <span className="badge badge-yellow">Internal Note</span>}
                  <StatusBadge status={msg.senderRole === 'ADMIN' ? 'ADMIN' : 'CUSTOMER'} />
                </div>
              </div>
              <p className="text-sm text-surface-700 dark:text-surface-300 whitespace-pre-wrap">{msg.message}</p>
            </div>
          ))}

          {/* Reply box */}
          <div className="card">
            <div className="flex items-center gap-3 mb-3">
              <h3 className="font-medium text-sm flex-1">Reply</h3>
              <label className="flex items-center gap-2 cursor-pointer">
                <input type="checkbox" checked={isInternal} onChange={e => setIsInternal(e.target.checked)} className="rounded" />
                <span className="text-xs text-surface-500">Internal note</span>
              </label>
            </div>
            <textarea
              value={reply}
              onChange={e => setReply(e.target.value)}
              rows={4}
              placeholder={isInternal ? 'Internal note — visible to admins only…' : 'Type your reply to the customer…'}
              className={clsx('input resize-none mb-3', isInternal && 'border-amber-300 dark:border-amber-700 bg-amber-50/50 dark:bg-amber-900/10')}
            />
            <button onClick={() => replyMutation.mutate()} disabled={!reply || replyMutation.isPending} className="btn-primary">
              <PaperAirplaneIcon className="w-4 h-4" />
              {replyMutation.isPending ? 'Sending…' : isInternal ? 'Add Note' : 'Send Reply'}
            </button>
          </div>
        </div>

        {/* Controls */}
        <div className="space-y-4">
          <div className="card">
            <h3 className="font-semibold text-sm mb-3">Update Status</h3>
            <div className="grid grid-cols-2 gap-2">
              {['OPEN','IN_PROGRESS','RESOLVED','CLOSED'].map(s => (
                <button key={s} onClick={() => statusMutation.mutate(s)}
                  className={clsx('py-2 rounded-xl text-xs font-medium border transition-colors',
                    ticket.status === s
                      ? 'border-primary-500 bg-primary-50 dark:bg-primary-900/30 text-primary-700 dark:text-primary-400'
                      : 'border-surface-200 dark:border-surface-600 text-surface-500 hover:border-primary-300')}>
                  {s.replace('_',' ')}
                </button>
              ))}
            </div>
          </div>
          <div className="card">
            <h3 className="font-semibold text-sm mb-3">Priority</h3>
            <div className="space-y-1.5">
              {['LOW','MEDIUM','HIGH','URGENT'].map(p => (
                <button key={p} onClick={() => priorityMutation.mutate(p)}
                  className={clsx('w-full py-2 rounded-xl text-xs font-medium border transition-colors',
                    ticket.priority === p
                      ? 'border-primary-500 bg-primary-50 dark:bg-primary-900/30 text-primary-700 dark:text-primary-400'
                      : 'border-surface-200 dark:border-surface-600 text-surface-500 hover:border-primary-300')}>
                  <StatusBadge status={p} />
                </button>
              ))}
            </div>
          </div>
          <div className="card text-sm space-y-2">
            <h3 className="font-semibold">Ticket Info</h3>
            <p className="text-surface-400">Customer: <span className="text-surface-700 dark:text-surface-300">{ticket.userName}</span></p>
            <p className="text-surface-400">Category: <span className="text-surface-700 dark:text-surface-300">{ticket.category}</span></p>
            {ticket.orderReference && <p className="text-surface-400">Order: <span className="font-mono text-xs">{ticket.orderReference}</span></p>}
          </div>
        </div>
      </div>
    </div>
  )
}
