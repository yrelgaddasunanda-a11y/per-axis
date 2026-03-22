/**
 * src/store/wishlistStore.js — Wishlist state synced with backend.
 */
import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import api from '@/api/axios'
import toast from 'react-hot-toast'

export const useWishlistStore = create(
  persist(
    (set, get) => ({
      items: [],

      fetch: async () => {
        try {
          const { data } = await api.get('/api/wishlist')
          set({ items: data.items ?? data ?? [] })
        } catch {}
      },

      addItem: async (product) => {
        const id = product.id ?? product._id
        if (get().items.some(i => (i.id ?? i._id) === id)) return
        set(s => ({ items: [...s.items, product] }))
        toast.success(`Added to wishlist ❤️`)
        try { await api.post('/api/wishlist/items', { productId: id }) } catch {}
      },

      removeItem: async (productId) => {
        set(s => ({ items: s.items.filter(i => (i.id ?? i._id) !== productId) }))
        try { await api.delete(`/api/wishlist/items/${productId}`) } catch {}
      },

      isInWishlist: (productId) => get().items.some(i => (i.id ?? i._id) === productId),

      clear: () => set({ items: [] }),
    }),
    { name: 'peraxis-wishlist', partialize: s => ({ items: s.items }) }
  )
)
