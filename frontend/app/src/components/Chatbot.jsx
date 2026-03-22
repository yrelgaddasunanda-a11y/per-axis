/**
 * src/components/Chatbot.jsx — Floating Axi chatbot (bottom-right, all authenticated pages).
 */
import { useState, useRef, useEffect } from 'react'
import { ChatBubbleLeftRightIcon, XMarkIcon, PaperAirplaneIcon, ArrowPathIcon } from '@heroicons/react/24/outline'
import { useAuthStore } from '@/store/authStore'
import api from '@/api/axios'
import clsx from 'clsx'
import { format } from 'date-fns'

const BOT_INTRO = 'Hi! I\'m Axi 👋 Your Per-axis shopping assistant. How can I help you today?'

const QUICK_REPLIES = [
  'Track my order', 'Return policy', 'Payment options', 'Speak to human',
]

export default function Chatbot() {
  const [open, setOpen]           = useState(false)
  const [messages, setMessages]   = useState([{ role: 'assistant', content: BOT_INTRO, ts: new Date() }])
  const [input, setInput]         = useState('')
  const [sessionId, setSessionId] = useState(() => crypto.randomUUID())
  const [loading, setLoading]     = useState(false)
  const scrollRef                 = useRef(null)
  const { user }                  = useAuthStore()

  useEffect(() => {
    if (open && scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight
  }, [messages, open])

  async function send(text) {
    const content = (text ?? input).trim()
    if (!content) return
    setInput('')
    setMessages(m => [...m, { role: 'user', content, ts: new Date() }])
    setLoading(true)

    try {
      const { data } = await api.post(`${import.meta.env.VITE_AI_URL}/chat/message`, {
        sessionId, message: content,
        userId: user?.id ?? user?._id,
      })
      const reply = data.reply ?? data.message ?? 'Sorry, I couldn\'t process that. Try again?'
      setMessages(m => [...m, { role: 'assistant', content: reply, ts: new Date(), suggestions: data.suggestedActions }])
    } catch {
      setMessages(m => [...m, { role: 'assistant', content: 'Connection error. Please try again.', ts: new Date() }])
    } finally {
      setLoading(false)
    }
  }

  function handleEscalate() {
    send('I want to speak with a human agent')
  }

  return (
    <>
      {/* Floating bubble */}
      <button
        onClick={() => setOpen(o => !o)}
        className="fixed bottom-6 right-6 z-50 w-14 h-14 bg-gradient-to-br from-primary-600 to-accent-500 text-white rounded-full shadow-2xl flex items-center justify-center hover:scale-110 transition-transform duration-200"
        aria-label="Open chat"
      >
        {open ? <XMarkIcon className="w-6 h-6" /> : <ChatBubbleLeftRightIcon className="w-6 h-6" />}
      </button>

      {/* Chat window */}
      {open && (
        <div className="fixed bottom-24 right-6 z-50 w-80 sm:w-96 bg-white rounded-2xl shadow-2xl border border-gray-100 flex flex-col overflow-hidden"
          style={{ maxHeight: '70vh' }}>
          {/* Header */}
          <div className="bg-gradient-to-r from-primary-600 to-accent-500 p-4 text-white flex items-center gap-3">
            <div className="w-9 h-9 rounded-full bg-white/20 flex items-center justify-center text-lg font-bold">A</div>
            <div>
              <p className="font-bold text-sm">Axi</p>
              <p className="text-xs text-white/70">Per-axis Shopping Assistant</p>
            </div>
            <button onClick={handleEscalate} className="ml-auto text-xs bg-white/20 px-3 py-1 rounded-full hover:bg-white/30 transition-colors">
              Human Agent
            </button>
          </div>

          {/* Messages */}
          <div ref={scrollRef} className="flex-1 overflow-y-auto p-4 space-y-3 min-h-0" style={{ maxHeight: '45vh' }}>
            {messages.map((m, i) => (
              <div key={i} className={clsx('flex', m.role === 'user' ? 'justify-end' : 'justify-start')}>
                <div className={clsx(
                  'max-w-[80%] px-3.5 py-2.5 rounded-2xl text-sm leading-relaxed',
                  m.role === 'user' ? 'bg-primary-600 text-white rounded-tr-sm' : 'bg-gray-100 text-gray-800 rounded-tl-sm'
                )}>
                  {m.content}
                  {m.suggestions?.length > 0 && (
                    <div className="mt-2 flex flex-wrap gap-1">
                      {m.suggestions.map((s, si) => (
                        <button key={si} onClick={() => send(s.label ?? s)} className="text-xs px-2 py-1 bg-white text-primary-700 rounded-full border border-primary-200 hover:bg-primary-50">
                          {s.label ?? s}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            ))}
            {loading && (
              <div className="flex justify-start">
                <div className="bg-gray-100 px-4 py-3 rounded-2xl rounded-tl-sm">
                  <div className="flex gap-1 items-center">
                    {[0,1,2].map(i => <div key={i} className="w-2 h-2 bg-gray-400 rounded-full animate-bounce" style={{ animationDelay: `${i*0.15}s` }} />)}
                  </div>
                </div>
              </div>
            )}
          </div>

          {/* Quick replies */}
          <div className="px-3 pb-2 flex gap-2 flex-wrap">
            {QUICK_REPLIES.map(r => (
              <button key={r} onClick={() => send(r)} className="text-xs px-3 py-1.5 rounded-full bg-gray-100 text-gray-700 hover:bg-primary-50 hover:text-primary-700 transition-colors">
                {r}
              </button>
            ))}
          </div>

          {/* Input */}
          <form onSubmit={(e) => { e.preventDefault(); send() }} className="p-3 border-t border-gray-100 flex gap-2">
            <input
              value={input}
              onChange={e => setInput(e.target.value)}
              placeholder="Ask Axi anything…"
              className="flex-1 px-4 py-2 rounded-xl bg-gray-100 text-sm focus:outline-none focus:ring-2 focus:ring-primary-500 transition-all"
              disabled={loading}
            />
            <button
              type="submit"
              disabled={!input.trim() || loading}
              className="p-2.5 rounded-xl bg-primary-600 text-white disabled:opacity-40 hover:bg-primary-700 transition-colors"
            >
              <PaperAirplaneIcon className="w-4 h-4" />
            </button>
          </form>
        </div>
      )}
    </>
  )
}
