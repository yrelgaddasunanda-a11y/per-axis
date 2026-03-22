import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import api from '@/api/axios'
import toast from 'react-hot-toast'
import {
  EyeIcon, EyeSlashIcon, EnvelopeIcon, LockClosedIcon,
  UserIcon, TruckIcon, ArrowPathIcon, ShieldCheckIcon,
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
  { delay: '0s',   top: '15%', left: '6%',   label: 'Ethnic Wear',  price: '₹1,899', color: 'from-brand-400 to-brand-600' },
  { delay: '1.5s', top: '42%', right: '5%',  label: 'Sneakers',     price: '₹3,299', color: 'from-gold-400 to-gold-600' },
  { delay: '0.8s', top: '66%', left: '10%',  label: 'Accessories',  price: '₹699',   color: 'from-purple-400 to-purple-600' },
]

function FloatingCard({ delay, top, left, right, label, price, color }) {
  const pos = { top, ...(left ? { left } : { right }) }
  return (
    <div
      className="absolute w-40 bg-white/10 backdrop-blur-sm border border-white/20 rounded-xl p-3 pointer-events-none"
      style={{ ...pos, animation: `float 4s ease-in-out infinite`, animationDelay: delay }}
    >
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

// ── Password strength indicator ──────────────────────────────
function PasswordStrength({ password = '' }) {
  const criteria = [
    password.length >= 8,
    /[A-Z]/.test(password),
    /[0-9]/.test(password),
    /[^A-Za-z0-9]/.test(password),
  ]
  const met = criteria.filter(Boolean).length

  const label =
    met === 0 ? '' :
    met === 1 ? 'Weak' :
    met === 2 ? 'Fair' :
    met === 3 ? 'Good' : 'Strong'

  const labelColor =
    met <= 1 ? 'text-danger' :
    met === 2 ? 'text-warning' :
    met === 3 ? 'text-gold-500' : 'text-success'

  return (
    <div className="mt-2">
      <div className="flex gap-1.5 mb-1">
        {criteria.map((ok, i) => (
          <div
            key={i}
            className={`flex-1 h-1.5 rounded-full transition-colors duration-300 ${ok ? 'bg-brand-600' : 'bg-surface-200'}`}
          />
        ))}
      </div>
      {label && <p className={`text-xs font-semibold ${labelColor}`}>{label}</p>}
    </div>
  )
}

export default function RegisterPage() {
  const { register, handleSubmit, watch, formState: { errors, isSubmitting } } = useForm()
  const [showPwd, setShowPwd]     = useState(false)
  const [formError, setFormError] = useState(false)
  const [registered, setRegistered] = useState(false)
  const [registeredEmail, setRegisteredEmail] = useState('')
  const passwordValue             = watch('password', '')

  async function onSubmit({ firstName, lastName, email, password }) {
    setFormError(false)
    try {
      await api.post('/api/auth/register', { firstName, lastName, email, password })
      setRegisteredEmail(email)
      setRegistered(true)
      toast.success('Account created! Please check your email to verify.')
    } catch (err) {
      setFormError(true)
      setTimeout(() => setFormError(false), 600)
    }
  }

  if (registered) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-surface-50 p-4">
        <div className="card p-10 max-w-md w-full text-center shadow-card-hover">
          <div className="flex items-center justify-center gap-2 mb-8">
            <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-lg">
              P
            </div>
            <span className="font-display text-xl font-bold text-surface-900">Per-axis</span>
          </div>

          <EnvelopeIcon className="w-16 h-16 text-brand-600 mx-auto mb-4" />
          <h1 className="font-display text-2xl font-bold text-surface-900">Check your email</h1>

          <div className="mt-4 p-4 bg-brand-50 rounded-xl border border-brand-100/50">
            <p className="text-surface-700 text-sm">
              We sent a verification link to <span className="font-semibold">{registeredEmail}</span>.<br/>
              Click the link to activate your account and start shopping.
            </p>
          </div>

          <p className="text-surface-500 text-xs mt-6">
            Didn't receive it?{' '}
            <button className="text-brand-600 font-semibold hover:underline" onClick={() => setRegistered(false)}>
              Try again
            </button>
          </p>
        </div>
      </div>
    )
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
              Already on Per-axis? Welcome back! ←
            </p>
          </div>
        </div>

        {/* ── Right auth panel ──────────────────────────── */}
        <div className="w-full lg:w-1/2 flex items-center justify-center bg-white px-6 py-12 overflow-y-auto">
          <div className="w-full max-w-sm">
            {/* Mobile logo */}
            <div className="flex items-center gap-2.5 mb-8 lg:hidden">
              <div className="w-9 h-9 rounded-xl bg-gradient-brand flex items-center justify-center text-white font-black text-base">
                P
              </div>
              <span className="font-display font-bold text-xl text-surface-900 tracking-tight">
                Per<span className="text-brand-600">-axis</span>
              </span>
            </div>

            <h2 className="font-display text-3xl font-bold text-surface-900">Create account</h2>
            <p className="text-sm text-surface-500 mt-1 mb-8">Free forever. No credit card required.</p>

            <form
              onSubmit={handleSubmit(onSubmit)}
              className="space-y-4"
              style={formError ? { animation: 'shakeX 0.4s ease' } : {}}
            >
              {/* Name row */}
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label">First Name</label>
                  <div className="relative">
                    <UserIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none" />
                    <input
                      placeholder="Ravi"
                      className="input-lg pl-10"
                      {...register('firstName', { required: 'Required' })}
                    />
                  </div>
                  {errors.firstName && <p className="text-danger text-xs mt-1">{errors.firstName.message}</p>}
                </div>
                <div>
                  <label className="label">Last Name</label>
                  <input
                    placeholder="Kumar"
                    className="input-lg"
                    {...register('lastName', { required: 'Required' })}
                  />
                  {errors.lastName && <p className="text-danger text-xs mt-1">{errors.lastName.message}</p>}
                </div>
              </div>

              {/* Email */}
              <div>
                <label className="label">Email address</label>
                <div className="relative">
                  <EnvelopeIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none" />
                  <input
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
                    type={showPwd ? 'text' : 'password'}
                    placeholder="Min 8 characters"
                    className="input-lg pl-10 pr-10"
                    {...register('password', {
                      required: 'Password is required',
                      minLength: { value: 8, message: 'Min 8 characters' },
                    })}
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
                {/* Password strength dots */}
                <PasswordStrength password={passwordValue} />
                {errors.password && <p className="text-danger text-xs mt-1">{errors.password.message}</p>}
              </div>

              {/* Confirm Password */}
              <div>
                <label className="label">Confirm Password</label>
                <div className="relative">
                  <LockClosedIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-surface-400 pointer-events-none" />
                  <input
                    type="password"
                    placeholder="Repeat password"
                    className="input-lg pl-10"
                    {...register('confirm', {
                      required: 'Please confirm your password',
                      validate: v => v === passwordValue || 'Passwords do not match',
                    })}
                  />
                </div>
                {errors.confirm && <p className="text-danger text-xs mt-1">{errors.confirm.message}</p>}
              </div>

              {/* Terms checkbox */}
              <label className="flex items-start gap-2.5 cursor-pointer">
                <input
                  type="checkbox"
                  className="mt-0.5 w-4 h-4 accent-brand-600 rounded cursor-pointer"
                  {...register('terms', { required: 'You must agree to continue' })}
                />
                <span className="text-xs text-surface-500 leading-relaxed">
                  I agree to the{' '}
                  <a href="/terms" className="text-brand-600 hover:underline font-medium">Terms of Service</a>
                  {' '}and{' '}
                  <a href="/privacy" className="text-brand-600 hover:underline font-medium">Privacy Policy</a>
                </span>
              </label>
              {errors.terms && <p className="text-danger text-xs -mt-2">{errors.terms.message}</p>}

              {/* Submit */}
              <button type="submit" disabled={isSubmitting} className="btn-primary-lg w-full">
                {isSubmitting ? (
                  <>
                    <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                    Creating account…
                  </>
                ) : 'Create Account'}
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
              Sign up with Google
            </a>

            {/* Sign in link */}
            <p className="text-center text-sm text-surface-500 mt-6">
              Already have an account?{' '}
              <Link to="/login" className="font-semibold text-brand-600 hover:underline">
                Sign in →
              </Link>
            </p>
          </div>
        </div>
      </div>
    </>
  )
}
