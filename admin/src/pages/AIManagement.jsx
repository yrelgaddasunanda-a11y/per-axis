import { useQuery, useMutation } from '@tanstack/react-query'
import { analyticsApi } from '../api'
import toast from 'react-hot-toast'
import { SparklesIcon, ArrowPathIcon } from '@heroicons/react/24/outline'

export default function AIManagement() {
  const { data: aiPerf } = useQuery({ queryKey: ['ai-performance'], queryFn: analyticsApi.ai, refetchInterval: 60_000 })
  const { data: searchData } = useQuery({ queryKey: ['search-analytics'], queryFn: analyticsApi.search })

  const retrainMutation = useMutation({
    mutationFn: () => fetch('/api/admin/ai/recommendation/retrain', { method: 'POST' }),
    onSuccess: () => toast.success('Retraining job started'),
    onError: () => toast.error('Failed to trigger retrain'),
  })

  return (
    <div className="space-y-6">
      <div className="flex items-center gap-3">
        <h1 className="section-title flex-1">AI Management</h1>
        <button onClick={() => retrainMutation.mutate()} disabled={retrainMutation.isPending} className="btn-primary">
          <ArrowPathIcon className={`w-4 h-4 ${retrainMutation.isPending ? 'animate-spin' : ''}`} />
          Retrain Recommendations
        </button>
      </div>

      {/* AI Stats */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {[
          { label: 'Recommendation CTR',      value: aiPerf?.recommendationCTR ?? 'N/A' },
          { label: 'Chatbot Satisfaction',     value: aiPerf?.chatbotSatisfactionRate ?? 'N/A' },
          { label: 'Avg Recommendation Score', value: aiPerf?.averageRecommendationScore ?? 'N/A' },
        ].map(s => (
          <div key={s.label} className="card text-center">
            <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-primary-500 to-accent-500 flex items-center justify-center mx-auto mb-3">
              <SparklesIcon className="w-6 h-6 text-white" />
            </div>
            <p className="text-3xl font-black text-surface-900 dark:text-white">{s.value}</p>
            <p className="text-sm text-surface-400 mt-1">{s.label}</p>
          </div>
        ))}
      </div>

      {/* Search Analytics */}
      {searchData && !searchData.error && (
        <div className="card">
          <h2 className="section-title mb-4">Search Analytics</h2>
          {searchData.topQueries?.length > 0 ? (
            <table className="w-full">
              <thead><tr className="border-b border-surface-100 dark:border-surface-700">
                <th className="table-th">Query</th><th className="table-th text-right">Count</th>
              </tr></thead>
              <tbody>
                {searchData.topQueries.map((q, i) => (
                  <tr key={i} className="border-b border-surface-50 dark:border-surface-700/50 last:border-0">
                    <td className="table-td font-medium">{q.query}</td>
                    <td className="table-td text-right">{q.count?.toLocaleString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : <p className="text-surface-400 text-sm text-center py-4">No search data available yet.</p>}
        </div>
      )}

      <div className="card">
        <h2 className="section-title mb-2">About AI Features</h2>
        <p className="text-sm text-surface-500 dark:text-surface-400">
          The AI recommendation engine analyses purchase history, browsing behaviour, and product correlations to serve personalised product recommendations.
          Use the retrain button to trigger a fresh model training run after significant catalogue changes.
          Chatbot satisfaction and CTR metrics will be populated once the recommendation and chatbot services are fully live.
        </p>
      </div>
    </div>
  )
}
