import { useForm } from 'react-hook-form'
import { Link, useNavigate, useLocation } from 'react-router-dom'
import { useState } from 'react'
import api from '@/api/axios'
import { useAuthStore } from '@/store/authStore'
import toast from 'react-hot-toast'
import {
  EyeIcon, EyeSlashIcon, EnvelopeIcon, LockClosedIcon,
  TruckIcon, ArrowPathIcon, ShieldCheckIcon,
} from '@heroicons/react/24/outline'

// ── Google SVG logo ───────────────────────────────────────────
function GoogleLogo() {
  return (
    <svg className="w-5 h-5" viewBox="0 0 24 24">
      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
      <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l3.66-2.84z"/>
      <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
    </svg>
  )
}

// ── Decorative floating product cards ────────────────────────
const floatingCards = [
  { delay: '0s',   top: '20%', left: '8%',   label: 'Running Shoes', price: '₹2,499', color: 'from-brand-400 to-brand-600' },
  { delay: '1.5s', top: '45%', right: '6%',  label: 'Kurta Set',     price: '₹1,299', color: 'from-gold-400 to-gold-600' },
  { delay: '0.8s', top: '68%', left: '12%',  label: 'Watch',         price: '₹4,999', color: 'from-purple-400 to-purple-600' },
]

function FloatingCard({ delay, top, left, right, label, price, color }) {
  const pos = { top, ...(left ? { left } : { right }) }
  return (
    <div
      className="absolute w-40 bg-white/10 backdrop-blur-sm border border-white/20 rounded-xl p-3 pointer-events-none"
      style={{ ...pos, animation: `float 4s ease-in-out infinite`, animationDelay: delay }}
    >
      {/* Placeholder image */}
      <div className={`w-full h-20 rounded-lg bg-gradient-to-br ${color} mb-2.5 opacity-80`} />
      <p className="text-white text-xs font-semibold truncate">{label}</p>
      <p className="text-brand-300 text-xs font-bold mt-0.5">{price}</p>
    </div>
  )
}

// ── Left panel features ───────────────────────────────────────
const features = [
  { icon: TruckIcon,       title: 'Free Shipping above ₹499',  desc: 'Pan-India delivery in 3–5 days' },
  { icon: ArrowPathIcon,   title: '7-Day Easy Returns',        desc: 'Hassle-free refunds, no questions' },
  { icon: ShieldCheckIcon, title: '100% Secure Payments',      desc: 'Razorpay encrypted checkout' },
]

export default function LoginPage() {
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm()
  const [showPwd, setShowPwd]   = useState(false)
  const [formError, setFormError] = useState(false)
  const { setAuth }             = useAuthStore()
  const navigate                = useNavigate()
  const location                = useLocation()
  const from                    = location.state?.from?.pathname ?? '/dashboard'

  async function onSubmit({ email, password }) {
    setFormError(false)
    try {
      const { data } = await api.post('/api/auth/login', { email, password })
      setAuth(data.user, data.accessToken, data.refreshToken)
      toast.success(`Welcome back, ${data.user?.firstName ?? 'there'}! 👋`)
      navigate(from, { replace: true })
    } catch {
      setFormError(true)
      setTimeout(() => setFormError(false), 600)
    }
  }

  return (
    <>
      <style>{`
        @keyframes shakeX {
          0%,100% { transform: translateX(0) }
          25%      { transform: translateX(-6px) }
          75%      { transform: translateX(6px) }
        }
      `}</style>

      <div className="min-h-screen flex">
        {/* ── Left decorative panel ─────────────────────── */}
        <div className="hidden lg:flex w-1/2 relative overflow-hidden bg-gradient-dark bg-mesh-brand bg-noise flex-col">
          {/* Logo */}
          <div className="absolute top-8 left-8 flex items-center gap-2.5 z-10">
            <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-base shadow-glow-sm">
              P
            </div>
            <span className="font-display font-bold text-xl text-white tracking-tight">
              Per<span className="text-brand-300">-axis</span>
            </span>
          </div>

          {/* Floating product cards */}
          {floatingCards.map((card) => <FloatingCard key={card.label} {...card} />)}

          {/* Center content */}
          <div className="flex-1 flex flex-col justify-center px-16 relative z-10">
            <h1 className="font-display text-6xl font-bold text-white leading-tight">
              Shop<br />
              Premium.<br />
              Live<br />
              <span className="text-gradient-brand">Brilliant.</span>
            </h1>

            <div className="mt-10 space-y-4">
              {features.map(({ icon: Icon, title, desc }) => (
                <div key={title} className="flex items-start gap-3">
                  <div className="w-9 h-9 rounded-xl bg-brand-600/20 flex items-center justify-center flex-shrink-0">
                    <Icon className="w-5 h-5 text-brand-300" />
                  </div>
                  <div>
                    <p className="text-white text-sm font-semibold">{title}</p>
                    <p className="text-surface-300 text-xs mt-0.5">{desc}</p>
                  </div>
                </div>
              ))}
            </div>

            <p className="text-surface-400 text-sm mt-12">
              New to Per-axis? It's free to join →
            </p>
          </div>
        </div>

        {/* ── Right auth panel ──────────────────────────── */}
        <div className="w-full lg:w-1/2 flex items-center justify-center bg-white px-6 py-12">
          <div className="w-full max-w-sm">
            {/* Mobile logo (hidden on desktop — desktop shows in left panel) */}
            <div className="flex items-center gap-2.5 mb-8 lg:hidden">
              <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-base">
                P
              </div>
              <span className="font-display font-bold text-xl text-surface-900 tracking-tight">
                Per<span className="text-brand-600">-axis</span>
              </span>
            </div>

            <h2 className="font-display text-3xl font-bold text-surface-900">Welcome back</h2>
            <p className="text-sm text-surface-500 mt-1 mb-8">Sign in to your Per-axis account</p>

            {/* Form with shake-on-error */}
            <form
              onSubmit={handleSubmit(onSubmit)}
              className="space-y-4"
              style={formError ? { animation: 'shakeX 0.4s ease' } : {}}
            >
              {/* Email */}
              <div>
                <label className="label">Email address</label>
                <div className="relative">
                  <EnvelopeIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none" />
                  <input
                    id="email"
                    type="email"
                    placeholder="you@example.com"
                    className="input-lg pl-10"
                    {...register('email', {
                      required: 'Email is required',
                      pattern: { value: /\S+@\S+\.\S+/, message: 'Invalid email address' },
                    })}
                  />
                </div>
                {errors.email && <p className="text-danger text-xs mt-1">{errors.email.message}</p>}
              </div>

              {/* Password */}
              <div>
                <label className="label">Password</label>
                <div className="relative">
                  <LockClosedIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none" />
                  <input
                    id="password"
                    type={showPwd ? 'text' : 'password'}
                    placeholder="••••••••"
                    className="input-lg pl-10 pr-10"
                    {...register('password', { required: 'Password is required', minLength: { value: 6, message: 'Min 6 characters' } })}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPwd(s => !s)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-surface-400 hover:text-surface-600"
                    aria-label={showPwd ? 'Hide password' : 'Show password'}
                  >
                    {showPwd ? <EyeSlashIcon className="w-4 h-4" /> : <EyeIcon className="w-4 h-4" />}
                  </button>
                </div>
                {errors.password && <p className="text-danger text-xs mt-1">{errors.password.message}</p>}
              </div>

              {/* Forgot password */}
              <div className="flex justify-end">
                <Link to="/forgot-password" className="text-xs text-brand-600 hover:underline font-medium">
                  Forgot password?
                </Link>
              </div>

              {/* Submit */}
              <button type="submit" disabled={isSubmitting} className="btn-primary-lg w-full mt-2">
                {isSubmitting ? (
                  <>
                    <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                    Signing in…
                  </>
                ) : 'Sign In'}
              </button>
            </form>

            {/* OR divider */}
            <div className="flex items-center gap-3 my-5">
              <div className="flex-1 h-px bg-surface-100" />
              <span className="text-xs text-surface-400 font-medium">OR</span>
              <div className="flex-1 h-px bg-surface-100" />
            </div>

            {/* Google OAuth */}
            <a
              href={`${import.meta.env.VITE_API_URL}/api/auth/oauth2/authorize/google`}
              className="w-full flex items-center justify-center gap-3 py-3 border-2 border-surface-200 rounded-xl text-sm font-semibold text-surface-700 hover:shadow-card hover:border-surface-300 transition-all duration-150"
            >
              <GoogleLogo />
              Continue with Google
            </a>

            {/* Sign up link */}
            <p className="text-center text-sm text-surface-500 mt-6">
              New here?{' '}
              <Link to="/register" className="font-semibold text-brand-600 hover:underline">
                Create account →
              </Link>
            </p>
          </div>
        </div>
      </div>
    </>
  )
}
