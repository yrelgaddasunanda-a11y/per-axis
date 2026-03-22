import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '',
  withCredentials: true,   // send httpOnly refresh-token cookie
  headers: { 'Content-Type': 'application/json' },
  timeout: 15_000,
})

export default api
