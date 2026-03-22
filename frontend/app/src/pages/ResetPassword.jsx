import { useSearchParams, Link, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import api from '@/api/axios'
import { CheckCircleIcon, LockClosedIcon, XCircleIcon } from '@heroicons/react/24/outline'

export default function ResetPasswordPage() {
  const [params] = useSearchParams()
  const token    = params.get('token')
  const navigate = useNavigate()

  const {
    register,
    handleSubmit,
    watch,
    formState: { errors, isSubmitting, isSubmitSuccessful },
  } = useForm()

  const pwd = watch('password')

  async function onSubmit({ password }) {
    await api.post('/api/auth/reset-password', { token, newPassword: password })
    setTimeout(() => navigate('/login'), 2500)
  }

  /* ── Invalid token ───────────────────────────────────────── */
  if (!token) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-surface-50 p-4">
        <div className="card p-10 max-w-md w-full text-center">
          <XCircleIcon className="w-12 h-12 text-danger mx-auto mb-4" />
          <h1 className="font-display text-xl font-bold text-surface-900">Invalid reset link</h1>
          <p className="text-sm text-surface-400 mt-2">This link is invalid or has already been used.</p>
          <Link to="/forgot-password" className="btn-primary mt-6 inline-flex">Request New Link</Link>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-surface-50 p-4">
      <div className="w-full max-w-md">

        {/* Logo */}
        <div className="flex items-center justify-center gap-2 mb-8">
          <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-lg">
            P
          </div>
          <span className="font-display text-xl font-bold text-surface-900">Per-axis</span>
        </div>

        <div className="card p-8 shadow-card-hover">
          {isSubmitSuccessful ? (
            /* ── Success ──────────────────────────────────── */
            <div className="text-center space-y-3">
              <div className="w-16 h-16 bg-brand-100 rounded-2xl flex items-center justify-center mx-auto mb-2">
                <CheckCircleIcon className="w-8 h-8 text-brand-600" />
              </div>
              <h2 className="font-display text-xl font-bold text-surface-900">Password updated!</h2>
              <p className="text-sm text-surface-500">Redirecting you to sign in…</p>
            </div>
          ) : (
            /* ── Form ─────────────────────────────────────── */
            <>
              <div className="text-center mb-6">
                <div className="w-12 h-12 bg-brand-100 rounded-2xl flex items-center justify-center mx-auto mb-4">
                  <LockClosedIcon className="w-6 h-6 text-brand-600" />
                </div>
                <h1 className="font-display text-2xl font-bold text-surface-900">Set new password</h1>
                <p className="text-surface-500 text-sm mt-1">Choose a strong password for your account.</p>
              </div>

              <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
                <div>
                  <label className="label">New Password</label>
                  <input
                    type="password"
                    className="input"
                    placeholder="Min 8 characters"
                    {...register('password', {
                      required:  'Password is required',
                      minLength: { value: 8, message: 'Min 8 characters' },
                    })}
                  />
                  {errors.password && (
                    <p className="text-danger text-xs mt-1">{errors.password.message}</p>
                  )}
                </div>

                <div>
                  <label className="label">Confirm Password</label>
                  <input
                    type="password"
                    className="input"
                    placeholder="Repeat your password"
                    {...register('confirm', {
                      required: 'Please confirm your password',
                      validate: v => v === pwd || 'Passwords do not match',
                    })}
                  />
                  {errors.confirm && (
                    <p className="text-danger text-xs mt-1">{errors.confirm.message}</p>
                  )}
                </div>

                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="btn-primary w-full py-3"
                >
                  {isSubmitting ? 'Updating…' : 'Set New Password'}
                </button>
              </form>

              <p className="text-center text-sm text-surface-500 mt-6">
                <Link to="/login" className="text-brand-600 font-semibold hover:underline">
                  ← Back to Sign In
                </Link>
              </p>
            </>
          )}
        </div>
      </div>
    </div>
  )
}
