import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import api from '@/api/axios'
import { CheckCircleIcon, EnvelopeIcon } from '@heroicons/react/24/outline'

export default function ForgotPasswordPage() {
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting, isSubmitSuccessful },
  } = useForm()

  async function onSubmit({ email }) {
    await api.post('/api/auth/forgot-password', { email })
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
            /* ── Success state ──────────────────────────────── */
            <div className="text-center space-y-3">
              <div className="w-16 h-16 bg-brand-100 rounded-2xl flex items-center justify-center mx-auto mb-4">
                <CheckCircleIcon className="w-8 h-8 text-brand-600" />
              </div>
              <h2 className="font-display text-xl font-bold text-surface-900">Check your inbox</h2>
              <p className="text-sm text-surface-500 max-w-xs mx-auto">
                We've sent a password reset link to your email. It expires in 1 hour.
              </p>
              <Link to="/login" className="btn-ghost mt-2 inline-flex text-sm">
                ← Back to Sign In
              </Link>
            </div>
          ) : (
            /* ── Form ───────────────────────────────────────── */
            <>
              <div className="text-center mb-6">
                <div className="w-12 h-12 bg-brand-100 rounded-2xl flex items-center justify-center mx-auto mb-4">
                  <EnvelopeIcon className="w-6 h-6 text-brand-600" />
                </div>
                <h1 className="font-display text-2xl font-bold text-surface-900">Reset password</h1>
                <p className="text-surface-500 text-sm mt-1">
                  Enter your email and we'll send you a reset link.
                </p>
              </div>

              <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
                <div>
                  <label className="label">Email address</label>
                  <input
                    type="email"
                    className="input"
                    placeholder="you@example.com"
                    {...register('email', { required: 'Email is required' })}
                  />
                  {errors.email && (
                    <p className="text-danger text-xs mt-1">{errors.email.message}</p>
                  )}
                </div>
                <button
                  type="submit"
                  disabled={isSubmitting}
                  className="btn-primary w-full py-3"
                >
                  {isSubmitting ? 'Sending…' : 'Send Reset Link'}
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
