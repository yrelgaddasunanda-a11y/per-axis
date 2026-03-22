/**
 * src/api/axios.js — Axios instance with automatic JWT injection and 401 refresh.
 */
import axios from 'axios'
import toast from 'react-hot-toast'

const API_URL = import.meta.env.VITE_API_URL || ''

export const api = axios.create({
  baseURL:         API_URL,
  withCredentials: true,      // sends httpOnly refresh cookie automatically
  timeout:         15_000,
  headers:         { 'Content-Type': 'application/json' },
})

// ─ Attach access token ────────────────────────────────────────────────────────
api.interceptors.request.use(config => {
  // authStore module is imported lazily to avoid circular deps
  const token = window.__authToken
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// ─ 401 → silent token refresh ─────────────────────────────────────────────────
let refreshing = false
let queue = []

api.interceptors.response.use(
  r => r,
  async error => {
    const originalRequest = error.config
    const status          = error.response?.status

    if (status === 401 && !originalRequest._retry) {
      if (refreshing) {
        return new Promise((resolve, reject) => {
          queue.push({ resolve, reject })
        }).then(token => {
          originalRequest.headers.Authorization = `Bearer ${token}`
          return api(originalRequest)
        })
      }

      originalRequest._retry = true
      refreshing = true

      try {
        const refreshToken = window.__refreshToken
        if (!refreshToken) throw new Error('No refresh token')
        const { data } = await axios.post(`${API_URL}/api/auth/refresh-token`,
          { refreshToken }, { withCredentials: true })
        const newToken = data.accessToken
        window.__authToken = newToken
        window.__refreshToken = data.refreshToken    // update stored refresh token
        queue.forEach(p => p.resolve(newToken))
        queue = []
        originalRequest.headers.Authorization = `Bearer ${newToken}`
        return api(originalRequest)
      } catch {
        queue.forEach(p => p.reject(new Error('Session expired')))
        queue = []
        window.__authToken = null
        // Redirect to login
        window.location.href = '/login'
        return Promise.reject(error)
      } finally {
        refreshing = false
      }
    }

    // Surface error messages
    const msg = error.response?.data?.message ?? error.message ?? 'Something went wrong'
    if (status !== 401) toast.error(msg)
    return Promise.reject(error)
  }
)

export default api
