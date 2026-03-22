import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { resolve } from 'path'

const API = process.env.VITE_API_URL || 'https://api.peraxis.vaddinaveenkumar.dev'

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { '@': resolve(__dirname, 'src') } },
  server: {
    port: 3002,
    proxy: {
      '/api': { target: API, changeOrigin: true, secure: false },
      '/ai':  { target: process.env.VITE_AI_URL || 'https://ai.peraxis.vaddinaveenkumar.dev', changeOrigin: true, rewrite: p => p.replace(/^\/ai/, '') },
    },
  },
  build: { sourcemap: false, chunkSizeWarningLimit: 1000 },
})
