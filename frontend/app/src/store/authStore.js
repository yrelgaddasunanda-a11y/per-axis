import { create } from 'zustand'
import api from '@/api/axios'

export const useAuthStore = create((set, get) => ({
  user:         null,
  accessToken:  null,
  refreshToken: null,   // ? ADD: store in memory

  setAuth: (user, accessToken, refreshToken) => {
    window.__authToken    = accessToken
    window.__refreshToken = refreshToken    // ? ADD
    set({ user, accessToken, refreshToken })
  },

  logout: async () => {
    const refreshToken = get().refreshToken
    try {
      if (refreshToken) {
        await api.post('/api/auth/logout', { refreshToken })  // ? send token
      }
    } catch { /* ignore network errors */ }
    window.__authToken    = null
    window.__refreshToken = null
    set({ user: null, accessToken: null, refreshToken: null })
    window.location.href = '/login'
  },

  updateUser: (partial) => set(s => ({ user: { ...s.user, ...partial } })),
  isAuthenticated: () => !!get().accessToken,
}))

export async function initAuth() {
  const refreshToken = window.__refreshToken
  if (!refreshToken) return false
  try {
    const { data } = await api.post('/api/auth/refresh-token', { refreshToken })
    window.__authToken    = data.accessToken
    window.__refreshToken = data.refreshToken
    useAuthStore.getState().setAuth(data.user, data.accessToken, data.refreshToken)
    return true
  } catch {
    window.__refreshToken = null
    return false
  }
}