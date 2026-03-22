/**
 * src/store/notificationStore.js — Notifications with polling.
 */
import { create } from 'zustand'
import api from '@/api/axios'

export const useNotificationStore = create((set, get) => ({
  notifications: [],
  unreadCount:   0,
  _interval:     null,

  fetch: async () => {
    try {
      const { data } = await api.get('/api/notifications?page=0&size=20')
      const list = data.content ?? data ?? []
      set({ notifications: list, unreadCount: list.filter(n => !n.read).length })
    } catch {}
  },

  markRead: async (id) => {
    set(s => ({
      notifications: s.notifications.map(n => n.id === id ? { ...n, read: true } : n),
      unreadCount:   Math.max(0, s.unreadCount - 1),
    }))
    try { await api.put(`/api/notifications/${id}/read`) } catch {}
  },

  markAllRead: async () => {
    set(s => ({ notifications: s.notifications.map(n => ({ ...n, read: true })), unreadCount: 0 }))
    try { await api.put('/api/notifications/read-all') } catch {}
  },

  startPolling: (intervalMs = 30_000) => {
    if (get()._interval) return
    get().fetch()
    const id = setInterval(() => get().fetch(), intervalMs)
    set({ _interval: id })
  },

  stopPolling: () => {
    clearInterval(get()._interval)
    set({ _interval: null })
  },
}))
