import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useState, useRef } from 'react'
import { formatDistanceToNow } from 'date-fns'
import { supportApi } from '../api'
import toast from 'react-hot-toast'
import {
  MagnifyingGlassIcon, PaperClipIcon, PaperAirplaneIcon,
  CheckCircleIcon,
} from '@heroicons/react/24/outline'

// ── Priority helpers ──────────────────────────────────────────
const PRIORITY_BAR = {
  URGENT: 'bg-danger',
  HIGH:   'bg-amber-400',
  NORMAL: 'bg-brand-500',
  LOW:    'bg-surface-600',
}

const STATUS_OPTS  = ['OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED']
const PRIORITY_OPTS = ['LOW', 'NORMAL', 'HIGH', 'URGENT']

// Demo messages for when API has no message data
const DEMO_MESSAGES = [
  { id: 1, sender: 'customer', text: "Hi, I placed an order 3 days ago but haven't received any tracking info. Order #ORD-1822.", createdAt: new Date(Date.now() - 3 * 3600_000), isInternal: false },
  { id: 2, sender: 'admin',    text: "Hi! I can see your order. It's been dispatched via Blue Dart. Tracking ID: BD12345678. Please allow 24hrs for the tracking link to activate.", createdAt: new Date(Date.now() - 2 * 3600_000), isInternal: false },
  { id: 3, sender: 'admin',    text: "Note: Customer seems impatient. Escalate to fulfillment team if no tracking update by EOD.", createdAt: new Date(Date.now() - 1 * 3600_000), isInternal: true },
  { id: 4, sender: 'customer', text: "Thank you! I can see the tracking now. Appreciate the help.", createdAt: new Date(Date.now() - 1800_000), isInternal: false },
]

// ── Message bubble ────────────────────────────────────────────
function MessageBubble({ msg, adminInitials }) {
  const isAdmin    = msg.sender === 'admin' || msg.role === 'ADMIN'
  const isInternal = msg.isInternal
  const timeAgo    = formatDistanceToNow(new Date(msg.createdAt), { addSuffix: true })

  if (isInternal) {
    return (
      <div className="mx-4">
        <p className="text-[10px] uppercase tracking-wider text-amber-500 mb-1 font-bold">Internal Note</p>
        <div className="bg-amber-500/10 border border-amber-500/20 rounded-2xl px-4 py-3 text-sm text-amber-200">
          {msg.text ?? msg.message ?? msg.content}
          <p className="text-[10px] text-amber-500/60 mt-1.5">{timeAgo}</p>
        </div>
      </div>
    )
  }

  if (isAdmin) {
    return (
      <div className="flex justify-end gap-2.5 px-4">
        <div className="max-w-[70%]">
          <div className="bg-brand-600/20 border border-brand-500/20 rounded-2xl rounded-tr-sm px-4 py-3 text-sm text-surface-200">
            {msg.text ?? msg.message ?? msg.content}
          </div>
          <p className="text-[10px] text-surface-500 mt-1 text-right">{timeAgo}</p>
        </div>
        <div className="w-7 h-7 bg-gradient-brand rounded-full flex items-center justify-center text-white text-xs font-bold flex-shrink-0 mt-1">
          {adminInitials}
        </div>
      </div>
    )
  }

  // Customer message
  const initial = String(msg.senderName ?? msg.userName ?? 'C').charAt(0).toUpperCase()
  return (
    <div className="flex items-start gap-2.5 px-4">
      <div className="w-7 h-7 bg-surface-600 rounded-full flex items-center justify-center text-surface-300 text-xs font-bold flex-shrink-0 mt-1">
        {initial}
      </div>
      <div className="max-w-[70%]">
        <div className="bg-surface-700 rounded-2xl rounded-tl-sm px-4 py-3 text-sm text-surface-200">
          {msg.text ?? msg.message ?? msg.content}
        </div>
        <p className="text-[10px] text-surface-500 mt-1">{timeAgo}</p>
      </div>
    </div>
  )
}

// ── Ticket list item ──────────────────────────────────────────
function TicketItem({ ticket, isActive, onClick }) {
  const bar     = PRIORITY_BAR[ticket.priority] ?? 'bg-surface-600'
  const timeAgo = ticket.updatedAt
    ? formatDistanceToNow(new Date(ticket.updatedAt), { addSuffix: false })
    : ''

  return (
    <button
      onClick={onClick}
      className={`w-full flex items-start gap-3 p-4 cursor-pointer border-b border-surface-700/30 text-left transition-colors ${
        isActive ? 'bg-brand-600/10 border-l-2 border-l-brand-500' : 'hover:bg-surface-700/40'
      }`}
    >
      {/* Priority bar */}
      <span className={`w-1 self-stretch rounded-full flex-shrink-0 mt-0.5 ${bar}`} />

      {/* Content */}
      <div className="flex-1 min-w-0">
        <div className="flex items-start justify-between gap-2">
          <p className="text-sm font-semibold text-white line-clamp-1 leading-tight">{ticket.subject}</p>
          {ticket.unread && (
            <span className="w-2 h-2 bg-brand-500 rounded-full animate-pulse flex-shrink-0 mt-1" />
          )}
        </div>
        <p className="text-xs text-surface-400 mt-0.5 truncate">{ticket.userEmail ?? ticket.userName}</p>
        {ticket.lastMessage && (
          <p className="text-xs text-surface-500 mt-0.5 line-clamp-1">{ticket.lastMessage}</p>
        )}
      </div>

      {/* Time */}
      <span className="text-[10px] text-surface-500 flex-shrink-0 mt-0.5 whitespace-nowrap">{timeAgo}</span>
    </button>
  )
}

// ── Main component ────────────────────────────────────────────
export default function SupportTickets() {
  const [search, setSearch]         = useState('')
  const [selectedTicket, setSelected] = useState(null)
  const [reply, setReply]           = useState('')
  const [isInternal, setIsInternal] = useState(false)
  const [page, setPage]             = useState(0)
  const messagesEndRef              = useRef(null)
  const qc = useQueryClient()

  const params = { page, size: 30, ...(search && { search }), sort: 'updatedAt,desc' }
  const { data, isLoading } = useQuery({
    queryKey: ['tickets', params],
    queryFn:  () => supportApi.list(params),
    staleTime: 30_000,
    refetchInterval: 30_000,
  })

  const tickets = data?.content ?? []
  const total   = data?.totalElements ?? 0

  // Fetch messages for selected ticket
  const { data: messages = DEMO_MESSAGES } = useQuery({
    queryKey: ['ticket-messages', selectedTicket?.id],
    queryFn:  () => supportApi.getMessages?.(selectedTicket.id) ?? Promise.resolve(DEMO_MESSAGES),
    enabled:  !!selectedTicket,
    staleTime: 15_000,
    refetchInterval: 30_000,
  })

  const sendReply = useMutation({
    mutationFn: () => supportApi.reply?.(selectedTicket.id, { message: reply, isInternal }) ??
      Promise.resolve({ ok: true }),
    onSuccess: () => {
      toast.success(isInternal ? 'Note added' : 'Reply sent')
      setReply('')
      setIsInternal(false)
      qc.invalidateQueries({ queryKey: ['ticket-messages', selectedTicket?.id] })
    },
    onError: () => toast.error('Failed to send reply'),
  })

  const resolveTicket = useMutation({
    mutationFn: () => supportApi.resolve?.(selectedTicket?.id) ?? Promise.resolve(),
    onSuccess: () => {
      toast.success('Ticket resolved!')
      qc.invalidateQueries({ queryKey: ['tickets'] })
    },
  })

  // Admin initials from context (fallback)
  const adminInitials = 'A'

  return (
    <div className="flex h-[calc(100vh-8rem)] -m-4 lg:-m-6 overflow-hidden">

      {/* ── LEFT PANEL ───────────────────────────────────── */}
      <div className="w-80 flex-shrink-0 bg-surface-800 border-r border-surface-700/60 flex flex-col">

        {/* Header */}
        <div className="px-4 py-4 border-b border-surface-700/60 flex-shrink-0">
          <div className="flex items-center justify-between mb-3">
            <h1 className="font-display font-semibold text-white text-base">
              Support
            </h1>
            <span className="badge-gray">{total}</span>
          </div>
          <div className="relative">
            <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-500 pointer-events-none" />
            <input
              value={search}
              onChange={e => { setSearch(e.target.value); setPage(0) }}
              placeholder="Search tickets…"
              className="w-full pl-9 pr-3 h-8 bg-surface-700 border border-surface-600 text-white placeholder-surface-500 rounded-lg text-xs focus:outline-none focus:ring-2 focus:ring-brand-500 transition-all"
            />
          </div>
        </div>

        {/* Ticket list */}
        <div className="flex-1 overflow-y-auto">
          {isLoading ? (
            [...Array(8)].map((_, i) => (
              <div key={i} className="h-16 bg-surface-700/30 animate-pulse border-b border-surface-700/30" />
            ))
          ) : tickets.length === 0 ? (
            <p className="text-surface-500 text-sm text-center py-12">No tickets found</p>
          ) : (
            tickets.map(t => (
              <TicketItem
                key={t.id}
                ticket={t}
                isActive={selectedTicket?.id === t.id}
                onClick={() => setSelected(t)}
              />
            ))
          )}
        </div>
      </div>

      {/* ── RIGHT PANEL ──────────────────────────────────── */}
      {selectedTicket ? (
        <div className="flex-1 flex flex-col bg-surface-900 min-w-0">

          {/* Ticket header */}
          <div className="h-16 bg-surface-800 border-b border-surface-700/60 flex items-center px-6 gap-4 flex-shrink-0">
            <p className="font-semibold text-white text-sm flex-1 min-w-0 truncate">
              {selectedTicket.subject}
            </p>

            {/* Status dropdown */}
            <select
              defaultValue={selectedTicket.status}
              className="h-8 bg-surface-700 border border-surface-600 text-white rounded-lg px-2 text-xs focus:outline-none"
            >
              {STATUS_OPTS.map(s => (
                <option key={s} value={s}>{s.replace('_', ' ')}</option>
              ))}
            </select>

            {/* Priority dropdown */}
            <select
              defaultValue={selectedTicket.priority}
              className="h-8 bg-surface-700 border border-surface-600 text-white rounded-lg px-2 text-xs focus:outline-none"
            >
              {PRIORITY_OPTS.map(p => <option key={p} value={p}>{p}</option>)}
            </select>

            {/* Resolve button */}
            <button
              onClick={() => resolveTicket.mutate()}
              disabled={selectedTicket.status === 'RESOLVED'}
              className="flex items-center gap-1.5 bg-success text-white rounded-xl px-3 py-1.5 text-sm font-semibold hover:bg-emerald-600 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              <CheckCircleIcon className="w-4 h-4" />
              Resolve
            </button>
          </div>

          {/* Messages */}
          <div className="flex-1 overflow-y-auto py-6 space-y-4">
            {messages.map(msg => (
              <MessageBubble key={msg.id} msg={msg} adminInitials={adminInitials} />
            ))}
            <div ref={messagesEndRef} />
          </div>

          {/* Reply composer */}
          <div className="bg-surface-800 border-t border-surface-700/60 p-4 flex-shrink-0">
            {/* Internal note toggle */}
            <div className="flex items-center gap-2 mb-2">
              <button
                onClick={() => setIsInternal(i => !i)}
                className={`relative w-8 h-4 rounded-full transition-colors flex-shrink-0 ${isInternal ? 'bg-amber-500' : 'bg-surface-600'}`}
              >
                <span className={`absolute top-0.5 w-3 h-3 rounded-full bg-white transition-transform ${isInternal ? 'translate-x-4' : 'translate-x-0.5'}`} />
              </button>
              <span className="text-xs text-surface-400">
                {isInternal ? <span className="text-amber-400 font-semibold">Internal Note</span> : 'Reply to customer'}
              </span>
            </div>

            <div className="flex items-start gap-3">
              {/* Admin avatar */}
              <div className="w-8 h-8 bg-gradient-brand rounded-full flex items-center justify-center text-white text-xs font-bold flex-shrink-0 mt-1">
                {adminInitials}
              </div>

              {/* Textarea */}
              <textarea
                value={reply}
                onChange={e => setReply(e.target.value)}
                onKeyDown={e => {
                  if (e.key === 'Enter' && (e.metaKey || e.ctrlKey) && reply.trim()) {
                    e.preventDefault(); sendReply.mutate()
                  }
                }}
                placeholder={isInternal ? 'Add an internal note…' : 'Type your reply… (⌘+Enter to send)'}
                className={`flex-1 bg-surface-700 border rounded-xl text-sm text-white placeholder-surface-500 resize-none min-h-[80px] px-4 py-3 focus:outline-none focus:ring-2 transition-all ${
                  isInternal
                    ? 'border-amber-500/40 focus:ring-amber-500/50'
                    : 'border-surface-600 focus:ring-brand-500'
                }`}
              />

              {/* Right controls */}
              <div className="flex flex-col gap-2 flex-shrink-0">
                <button className="btn-icon text-surface-400 hover:text-white" title="Attach file">
                  <PaperClipIcon className="w-5 h-5" />
                </button>
                <button
                  onClick={() => reply.trim() && sendReply.mutate()}
                  disabled={!reply.trim() || sendReply.isPending}
                  className="btn-primary p-2 disabled:opacity-40"
                  title="Send (⌘+Enter)"
                >
                  <PaperAirplaneIcon className="w-4 h-4" />
                </button>
              </div>
            </div>
          </div>
        </div>
      ) : (
        /* No ticket selected */
        <div className="flex-1 flex items-center justify-center bg-surface-900">
          <div className="text-center">
            <div className="w-16 h-16 bg-surface-800 rounded-2xl flex items-center justify-center mx-auto mb-4">
              <MagnifyingGlassIcon className="w-8 h-8 text-surface-600" />
            </div>
            <p className="font-display font-semibold text-surface-400">Select a ticket</p>
            <p className="text-sm text-surface-600 mt-1">Choose a ticket from the left panel</p>
          </div>
        </div>
      )}
    </div>
  )
}
