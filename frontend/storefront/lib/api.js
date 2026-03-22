/**
 * lib/api.js — Centralized API helpers for the storefront.
 * Server components call these directly; client components use SWR with these URLs.
 */
import axios from 'axios'

const API   = process.env.NEXT_PUBLIC_API_URL
const AI    = process.env.NEXT_PUBLIC_AI_URL

const api = axios.create({ baseURL: API, timeout: 10_000 })

// ── Products ──────────────────────────────────────────────────────────────────
export async function getProducts(params = {}) {
  const { data } = await api.get('/api/products', { params })
  return data
}

export async function getProductBySlug(slug) {
  const { data } = await api.get(`/api/products/slug/${slug}`)
  return data
}

export async function getFeaturedProducts(limit = 10) {
  const { data } = await api.get('/api/products', { params: { isFeatured: true, limit } })
  return data
}

export async function getNewArrivals(limit = 8) {
  const { data } = await api.get('/api/products', { params: { sort: 'newest', limit } })
  return data
}

export async function getBestSellers(limit = 8) {
  const { data } = await api.get('/api/products', { params: { sort: 'bestseller', limit } })
  return data
}

export async function getTopProducts(limit = 100) {
  const { data } = await api.get('/api/products', { params: { sort: 'bestseller', limit } })
  return data?.content ?? []
}

export async function getProductsByCategory(categorySlug, params = {}) {
  const { data } = await api.get(`/api/products`, { params: { categorySlug, ...params } })
  return data
}

export async function getProductsByBrand(brandSlug, params = {}) {
  const { data } = await api.get('/api/products', { params: { brandSlug, ...params } })
  return data
}

export async function getRelatedProducts(productId, limit = 6) {
  try {
    const { data } = await axios.get(`${AI}/recommend/similar/${productId}?limit=${limit}`)
    return data?.similar ?? []
  } catch { return [] }
}

// ── Categories ─────────────────────────────────────────────────────────────────
export async function getCategories() {
  const { data } = await api.get('/api/categories')
  return data?.content ?? data ?? []
}

export async function getCategoryBySlug(slug) {
  const { data } = await api.get(`/api/categories/slug/${slug}`)
  return data
}

// ── Brands ───────────────────────────────────────────────────────────────────
export async function getBrandBySlug(slug) {
  const { data } = await api.get(`/api/brands/slug/${slug}`)
  return data
}

// ── Reviews ──────────────────────────────────────────────────────────────────
export async function getProductReviews(productId, params = {}) {
  const { data } = await api.get(`/api/products/${productId}/reviews`, { params })
  return data
}

// ── Search ───────────────────────────────────────────────────────────────────
export async function smartSearch(q, filters = {}, page = 0, limit = 20) {
  try {
    const { data } = await axios.get(`${AI}/search/smart`, {
      params: { q, page, limit, ...filters },
      timeout: 8_000,
    })
    return data
  } catch {
    // Fallback to keyword search via API gateway
    const { data } = await api.get('/api/products', { params: { search: q, page, limit } })
    return { hits: data?.content ?? [], estimatedTotalHits: data?.totalElements ?? 0 }
  }
}

export async function getTrendingSearches(limit = 8) {
  try {
    const { data } = await axios.get(`${AI}/admin/search/analytics`, { timeout: 5_000 })
    return data?.trendingSearches?.slice(0, limit) ?? []
  } catch { return [] }
}

export async function getSearchSuggestions(q) {
  try {
    const { data } = await axios.get(`${AI}/search/suggestions?q=${encodeURIComponent(q)}`, { timeout: 3_000 })
    return data?.suggestions ?? []
  } catch { return [] }
}

// ── Recommendations ───────────────────────────────────────────────────────────
export async function getRecommendations(userId, context = 'homepage', limit = 8) {
  try {
    const { data } = await axios.get(
      `${AI}/recommend/user/${userId}?limit=${limit}&context=${context}`,
      { timeout: 5_000 }
    )
    return data?.recommendations ?? []
  } catch { return [] }
}

export async function getTrending(limit = 8) {
  try {
    const { data } = await axios.get(`${AI}/recommend/trending?limit=${limit}`, { timeout: 5_000 })
    return data?.trending ?? []
  } catch { return [] }
}

export async function getFrequentlyBoughtTogether(productId, limit = 6) {
  try {
    const { data } = await axios.get(`${AI}/recommend/frequently-bought-together/${productId}?limit=${limit}`)
    return data?.frequentlyBoughtTogether ?? []
  } catch { return [] }
}
