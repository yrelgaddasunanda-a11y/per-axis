import api from './axios'

export const dashboardApi = {
  getOverview:            ()    => api.get('/api/admin/dashboard/overview').then(r => r.data),
  getRevenueChart:        (p)   => api.get(`/api/admin/dashboard/revenue-chart?period=${p}`).then(r => r.data),
  getOrdersChart:         (p)   => api.get(`/api/admin/dashboard/orders-chart?period=${p}`).then(r => r.data),
  getTopProducts:         (n)   => api.get(`/api/admin/dashboard/top-products?limit=${n}`).then(r => r.data),
  getUserGrowth:          (p)   => api.get(`/api/admin/dashboard/user-growth?period=${p}`).then(r => r.data),
  getStatusDistribution:  ()    => api.get('/api/admin/dashboard/order-status-distribution').then(r => r.data),
  getPaymentBreakdown:    ()    => api.get('/api/admin/dashboard/payment-method-breakdown').then(r => r.data),
  getHourlyTraffic:       ()    => api.get('/api/admin/dashboard/hourly-traffic').then(r => r.data),
}

export const productsApi = {
  list:    (params) => api.get('/api/admin/products', { params }).then(r => r.data),
  update:  (id, d) => api.put(`/api/admin/products/${id}`, d).then(r => r.data),
  delete:  (id)    => api.delete(`/api/admin/products/${id}`).then(r => r.data),
  toggleFeatured: (id) => api.put(`/api/admin/products/${id}/toggle-featured`).then(r => r.data),
  toggleActive:   (id) => api.put(`/api/admin/products/${id}/toggle-active`).then(r => r.data),
  getLowStock:    ()   => api.get('/api/admin/products/low-stock').then(r => r.data),
  bulkImport:  (file) => {
    const fd = new FormData(); fd.append('file', file)
    return api.post('/api/admin/products/bulk-import', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then(r => r.data)
  },
}

export const ordersApi = {
  list:       (params) => api.get('/api/admin/orders', { params }).then(r => r.data),
  get:        (id)     => api.get(`/api/admin/orders/${id}`).then(r => r.data),
  updateStatus:(id, d) => api.put(`/api/admin/orders/${id}/status`, d).then(r => r.data),
  refund:     (id, d)  => api.post(`/api/admin/orders/${id}/refund`, d).then(r => r.data),
  exportCsv:  (params) => api.get('/api/admin/orders/export', { params, responseType: 'blob' }).then(r => r.data),
  getInvoice: (id)     => api.get(`/api/admin/orders/invoice/${id}`).then(r => r.data),
}

export const usersApi = {
  list:        (params) => api.get('/api/admin/users', { params }).then(r => r.data),
  get:         (id)     => api.get(`/api/admin/users/${id}`).then(r => r.data),
  ban:         (id, d)  => api.put(`/api/admin/users/${id}/ban`, d).then(r => r.data),
  unban:       (id)     => api.put(`/api/admin/users/${id}/unban`).then(r => r.data),
  verifyEmail: (id)     => api.put(`/api/admin/users/${id}/verify-email`).then(r => r.data),
  changeRole:  (id, d)  => api.put(`/api/admin/users/${id}/role`, d).then(r => r.data),
  getOrders:   (id)     => api.get(`/api/admin/users/${id}/orders`).then(r => r.data),
  revokeSessions:(id)   => api.delete(`/api/admin/users/${id}/sessions`).then(r => r.data),
}

export const supportApi = {
  list:    (params) => api.get('/api/admin/support/tickets', { params }).then(r => r.data),
  get:     (id)     => api.get(`/api/admin/support/tickets/${id}`).then(r => r.data),
  reply:   (id, d)  => api.post(`/api/admin/support/tickets/${id}/reply`, d).then(r => r.data),
  status:  (id, d)  => api.put(`/api/admin/support/tickets/${id}/status`, d).then(r => r.data),
  assign:  (id, d)  => api.put(`/api/admin/support/tickets/${id}/assign`, d).then(r => r.data),
  priority:(id, d)  => api.put(`/api/admin/support/tickets/${id}/priority`, d).then(r => r.data),
  stats:   ()       => api.get('/api/admin/support/stats').then(r => r.data),
}

export const analyticsApi = {
  sales:    (p) => api.get(`/api/admin/analytics/sales?period=${p}`).then(r => r.data),
  products: (p) => api.get(`/api/admin/analytics/products?topLimit=${p}`).then(r => r.data),
  users:    (p) => api.get(`/api/admin/analytics/users?period=${p}`).then(r => r.data),
  email:    ()  => api.get('/api/admin/analytics/email-stats').then(r => r.data),
  search:   ()  => api.get('/api/admin/analytics/search').then(r => r.data),
  ai:       ()  => api.get('/api/admin/analytics/ai-performance').then(r => r.data),
}

export const systemApi = {
  health:   () => api.get('/api/admin/system/health').then(r => r.data),
  audit:    (params) => api.get('/api/admin/system/audit-trail', { params }).then(r => r.data),
  settings: {
    get:    () => api.get('/api/admin/system/settings').then(r => r.data),
    save:   (d) => api.post('/api/admin/system/settings', d).then(r => r.data),
  },
}

export const broadcastApi = {
  sendEmail: (d) => api.post('/api/admin/broadcast/email', d).then(r => r.data),
}
