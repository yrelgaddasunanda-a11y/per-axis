/**
 * src/store/cartStore.js — Cart state with Zustand.
 * Syncs to backend (/api/cart) after mutations.
 */
import { create } from 'zustand'
import { persist } from 'zustand/middleware'
import api from '@/api/axios'
import toast from 'react-hot-toast'

const fmt = n => new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(n)

export const useCartStore = create(
  persist(
    (set, get) => ({
      items: [],

      get count() { return get().items.reduce((s, i) => s + i.quantity, 0) },
      get subtotal() { return get().items.reduce((s, i) => s + (i.salePrice ?? i.basePrice) * i.quantity, 0) },

      // Load cart from backend
      fetchCart: async () => {
        try {
          const { data } = await api.get('/api/cart')
          set({ items: data.items ?? [] })
        } catch { /* guest cart — stay local */ }
      },

      addItem: async (product, quantity = 1, variant = null) => {
        const { items } = get()
        const key  = `${product.id ?? product._id}-${variant ?? ''}`
        const existing = items.find(i => i.key === key)

        if (existing) {
          set({ items: items.map(i => i.key === key ? { ...i, quantity: i.quantity + quantity } : i) })
        } else {
          set({ items: [...items, {
            key, productId: product.id ?? product._id,
            name: product.name, slug: product.slug, images: product.images,
            basePrice: product.basePrice, salePrice: product.salePrice,
            variant, quantity,
          }]})
        }
        toast.success(`${product.name} added to cart 🛒`)
        // Sync to backend
        try { await api.post('/api/cart/items', { productId: product.id ?? product._id, quantity, variant }) } catch {}
      },

      removeItem: async (key) => {
        const item = get().items.find(i => i.key === key)
        set({ items: get().items.filter(i => i.key !== key) })
        try { await api.delete(`/api/cart/items/${item?.productId}`) } catch {}
      },

      updateQty: async (key, quantity) => {
        if (quantity < 1) return get().removeItem(key)
        set({ items: get().items.map(i => i.key === key ? { ...i, quantity } : i) })
        const item = get().items.find(i => i.key === key)
        try { await api.put(`/api/cart/items/${item?.productId}`, { quantity }) } catch {}
      },

      clear: () => {
        set({ items: [] })
        try { api.delete('/api/cart') } catch {}
      },
    }),
    { name: 'peraxis-cart', partialize: s => ({ items: s.items }) }
  )
)
