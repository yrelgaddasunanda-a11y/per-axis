import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import {
  LineChart, Line, BarChart, Bar, XAxis, YAxis, CartesianGrid,
  Tooltip, Legend, ResponsiveContainer
} from 'recharts'
import { analyticsApi, dashboardApi } from '../api'

export default function Analytics() {
  const [period, setPeriod] = useState('30d')

  const { data: sales } = useQuery({ queryKey: ['analytics-sales', period], queryFn: () => analyticsApi.sales(period) })
  const { data: emailStats } = useQuery({ queryKey: ['email-stats'], queryFn: analyticsApi.email })
  const { data: topProducts = [] } = useQuery({ queryKey: ['top-products-10'], queryFn: () => dashboardApi.getTopProducts(10) })
  const { data: userGrowth = [] } = useQuery({ queryKey: ['user-growth', period], queryFn: () => dashboardApi.getUserGrowth(period) })

  const revenueData = sales?.revenueChart ?? []

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <h1 className="section-title">Analytics</h1>
        <div className="flex gap-1 bg-surface-100 dark:bg-surface-800 p-1 rounded-xl">
          {['7d','30d','90d','1y'].map(p => (
            <button key={p} onClick={() => setPeriod(p)}
              className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors
                ${period === p ? 'bg-white dark:bg-surface-700 text-primary-700 dark:text-primary-400 shadow-sm' : 'text-surface-500 hover:text-surface-700 dark:hover:text-surface-300'}`}>
              {p}
            </button>
          ))}
        </div>
      </div>

      {/* Revenue + User growth charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card">
          <h2 className="section-title mb-4">Revenue Trend</h2>
          <ResponsiveContainer width="100%" height={220}>
            <LineChart data={revenueData}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis dataKey="date" tick={{ fontSize:10, fill:'#94a3b8' }} tickFormatter={d => d?.slice(5) ?? ''} />
              <YAxis tick={{ fontSize:10, fill:'#94a3b8' }} tickFormatter={v => `₹${(v/1000).toFixed(0)}k`} />
              <Tooltip contentStyle={{ background:'#1e293b',border:'none',borderRadius:10,fontSize:11 }} formatter={v => [`₹${v?.toLocaleString()}`, 'Revenue']} />
              <Line type="monotone" dataKey="revenue" stroke="#6366f1" strokeWidth={2} dot={false} />
            </LineChart>
          </ResponsiveContainer>
        </div>

        <div className="card">
          <h2 className="section-title mb-4">User Growth</h2>
          <ResponsiveContainer width="100%" height={220}>
            <BarChart data={userGrowth}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis dataKey="date" tick={{ fontSize:10, fill:'#94a3b8' }} tickFormatter={d => d?.slice(5) ?? ''} />
              <YAxis tick={{ fontSize:10, fill:'#94a3b8' }} />
              <Tooltip contentStyle={{ background:'#1e293b',border:'none',borderRadius:10,fontSize:11 }} />
              <Bar dataKey="newUsers" fill="#8b5cf6" radius={[4,4,0,0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Email Stats */}
      {emailStats && (
        <div className="card">
          <h2 className="section-title mb-4">Email Stats (Last 30 days)</h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            {[
              { label: 'Total Sent',    value: emailStats.totalSent },
              { label: 'Delivered',     value: emailStats.delivered },
              { label: 'Failed',        value: emailStats.failed },
              { label: 'Delivery Rate', value: emailStats.deliveryRate },
            ].map(s => (
              <div key={s.label} className="p-4 bg-surface-50 dark:bg-surface-700/50 rounded-xl text-center">
                <p className="text-2xl font-black text-primary-600 dark:text-primary-400">{s.value ?? '—'}</p>
                <p className="text-xs text-surface-400 mt-1">{s.label}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Product Performance */}
      <div className="card">
        <h2 className="section-title mb-4">Top Products by Revenue</h2>
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead><tr className="border-b border-surface-100 dark:border-surface-700">
              <th className="table-th">#</th><th className="table-th">Product</th>
              <th className="table-th text-right">Units Sold</th><th className="table-th text-right">Revenue</th>
            </tr></thead>
            <tbody>
              {topProducts.map((p, i) => (
                <tr key={p.productId ?? i} className="border-b border-surface-50 dark:border-surface-700/50 last:border-0">
                  <td className="table-td text-surface-400 w-8">{i+1}</td>
                  <td className="table-td font-medium">{p.productName}</td>
                  <td className="table-td text-right">{p.totalSold?.toLocaleString()}</td>
                  <td className="table-td text-right font-semibold text-primary-600 dark:text-primary-400">
                    ₹{p.totalRevenue?.toLocaleString()}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  )
}
