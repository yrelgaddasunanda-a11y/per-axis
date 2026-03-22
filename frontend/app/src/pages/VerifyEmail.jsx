import { useSearchParams, Link } from 'react-router-dom'
import { useEffect, useState } from 'react'
import api from '@/api/axios'
import {
  CheckCircleIcon, XCircleIcon, ArrowPathIcon,
} from '@heroicons/react/24/outline'

export default function VerifyEmailPage() {
  const [params] = useSearchParams()
  const token = params.get('token')
  const [status, setStatus] = useState('loading') // 'loading' | 'success' | 'error'

  useEffect(() => {
    if (!token) { setStatus('error'); return }
    api.get('/api/auth/verify-email', { params: { token } })
      .then(() => setStatus('success'))
      .catch(() => setStatus('error'))
  }, [token])

  return (
    <div className="min-h-screen flex items-center justify-center bg-surface-50 p-4">
      <div className="card p-10 max-w-md w-full text-center shadow-card-hover">

        {/* Logo */}
        <div className="flex items-center justify-center gap-2 mb-8">
          <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-lg">
            P
          </div>
          <span className="font-display text-xl font-bold text-surface-900">Per-axis</span>
        </div>

        {/* Loading */}
        {status === 'loading' && (
          <div className="flex flex-col items-center gap-4">
            <ArrowPathIcon className="w-12 h-12 text-brand-500 animate-spin" />
            <p className="text-surface-500 text-sm">Verifying your email…</p>
          </div>
        )}

        {/* Success */}
        {status === 'success' && (
          <>
            <CheckCircleIcon className="w-16 h-16 text-success mx-auto mb-4" />
            <h1 className="font-display text-2xl font-bold text-surface-900">Email Verified!</h1>
            <p className="text-surface-500 text-sm mt-2">
              Your account is now active. You can sign in to start shopping.
            </p>
            <Link to="/login" className="btn-primary mt-6 inline-flex mx-auto">
              Go to Sign In →
            </Link>
          </>
        )}

        {/* Error */}
        {status === 'error' && (
          <>
            <XCircleIcon className="w-16 h-16 text-danger mx-auto mb-4" />
            <h1 className="font-display text-2xl font-bold text-surface-900">Verification Failed</h1>
            <p className="text-surface-500 text-sm mt-2">
              This link is invalid or has expired. Please try signing up again.
            </p>
            <Link to="/login" className="btn-primary mt-6 inline-flex mx-auto">
              Back to Sign In
            </Link>
          </>
        )}
      </div>
    </div>
  )
}
