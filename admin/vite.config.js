import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@': '/src' }
  },
  server: {
    port: 3001,
    proxy: {
      '/api': {
        target: 'https://api.peraxis.vaddinaveenkumar.dev',
        changeOrigin: true,
        secure: true,
        rewrite: (path) => path
      }
    }
  },
  build: {
    chunkSizeWarningLimit: 1000,
    rollupOptions: {
      output: {
        manualChunks: {
          'vendor-react':     ['react', 'react-dom', 'react-router-dom'],
          'vendor-query':     ['@tanstack/react-query'],
          'vendor-charts':    ['recharts'],
          'vendor-heroicons': ['@heroicons/react'],
          'vendor-ui':        ['react-hook-form', 'react-hot-toast', 'date-fns', 'clsx'],
        }
      }
    }
  }
})
