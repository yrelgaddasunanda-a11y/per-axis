import { createContext, useContext, useState, useCallback, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import api from '../api/axios'
import toast from 'react-hot-toast'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser]   = useState(null)
  const [token, setToken] = useState(null)   // in-memory — never localStorage
  const [refreshToken, setRefreshToken] = useState(null)
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()

  // ── Restore session on mount (via refresh token in httpOnly cookie) ─
  useEffect(() => {
    const restore = async () => {
      try {
        // Technically wait, initAuth is supposed to use the old refresh token if we had one.
        // But in admin context, on mount we don't have it in memory yet (it's in the httpOnly cookie).
        // If the backend accepts the cookie, it returns a new token.
        // The user says "in the scheduleRefresh callback, send the token" and "in the login function, send the token".
        // Wait, for the restore function, they didn't explicitly say to send it (since it's a cookie).
        const { data } = await api.post('/api/auth/refresh-token')
        setToken(data.accessToken)
        setRefreshToken(data.refreshToken)
        setUser(data.user)
        // Schedule proactive token refresh 1 min before expiry (default: 15 min)
        scheduleRefresh(data.expiresIn)
      } catch {
        // No valid refresh cookie — stay unauthenticated
      } finally {
        setLoading(false)
      }
    }
    restore()
  }, [])

  const scheduleRefresh = useCallback((expiresInMs = 900_000, currentRefreshToken = null) => {
    const delay = expiresInMs - 60_000   // refresh 1 min early
    setTimeout(async () => {
      try {
        const { data } = await api.post('/api/auth/refresh-token', { refreshToken: currentRefreshToken })
        setToken(data.accessToken)
        setRefreshToken(data.refreshToken)
        setUser(data.user)
        scheduleRefresh(data.expiresIn, data.refreshToken)
      } catch {
        logout()
      }
    }, delay)
  }, [])

  const login = useCallback(async (email, password) => {
    const { data } = await api.post('/api/auth/login', { email, password })
    if (data.user?.role !== 'ADMIN') {
      throw new Error('Admin access only. Your account does not have admin privileges.')
    }
    setToken(data.accessToken)
    setRefreshToken(data.refreshToken)
    setUser(data.user)
    scheduleRefresh(data.expiresIn, data.refreshToken)
    return data
  }, [scheduleRefresh])

  const logout = useCallback(async () => {
    try { await api.post('/api/auth/logout', { refreshToken }) } catch {}
    setToken(null)
    setRefreshToken(null)
    setUser(null)
    navigate('/login')
    toast.success('Logged out successfully')
  }, [navigate])

  // Attach current token to every outgoing request
  useEffect(() => {
    const id = api.interceptors.request.use((config) => {
      if (token) config.headers.Authorization = `Bearer ${token}`
      return config
    })
    return () => api.interceptors.request.eject(id)
  }, [token])

  // Auto-logout on 401 (token expired between refreshes)
  useEffect(() => {
    const id = api.interceptors.response.use(
      r => r,
      err => {
        if (err.response?.status === 401 && token) {
          toast.error('Session expired. Please log in again.')
          logout()
        }
        return Promise.reject(err)
      }
    )
    return () => api.interceptors.response.eject(id)
  }, [token, logout])

  return (
    <AuthContext.Provider value={{ user, token, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
