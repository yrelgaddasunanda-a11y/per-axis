import { Routes, Route, Navigate, useLocation } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { useAuthStore, initAuth } from '@/store/authStore'
import { useNotificationStore } from '@/store/notificationStore'
import { useCartStore } from '@/store/cartStore'
import AppLayout from '@/components/AppLayout'
import Chatbot from '@/components/Chatbot'
import LoadingScreen from '@/components/ui/LoadingScreen'
import { ToastContainer } from '@/components/ui/Toast'
import PageTransition from '@/components/ui/PageTransition'

// Pages
import LoginPage          from '@/pages/Login'
import RegisterPage       from '@/pages/Register'
import VerifyEmailPage    from '@/pages/VerifyEmail'
import ForgotPasswordPage from '@/pages/ForgotPassword'
import ResetPasswordPage  from '@/pages/ResetPassword'
import DashboardPage      from '@/pages/Dashboard'
import CartPage           from '@/pages/Cart'
import CheckoutPage       from '@/pages/Checkout'
import OrdersPage         from '@/pages/Orders'
import OrderDetailPage    from '@/pages/OrderDetail'
import ProfilePage        from '@/pages/Profile'
import WishlistPage       from '@/pages/Wishlist'
import NotificationsPage  from '@/pages/Notifications'
import SupportPage        from '@/pages/Support'
import TicketDetailPage   from '@/pages/TicketDetail'

// ── ProtectedRoute ────────────────────────────────────────────
function ProtectedRoute({ children }) {
  const { user, accessToken } = useAuthStore()
  const location = useLocation()
  if (!user && !accessToken) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }
  return children
}

// ── PublicRoute — redirect to /dashboard if already logged in ─
function PublicRoute({ children }) {
  const { accessToken } = useAuthStore()
  if (accessToken) return <Navigate to="/dashboard" replace />
  return children
}

export default function App() {
  const [ready, setReady]   = useState(false)
  const { user }            = useAuthStore()
  const startPolling        = useNotificationStore(s => s.startPolling)
  const fetchCart           = useCartStore(s => s.fetchCart)

  // Init auth from cookie/token on first load
  useEffect(() => {
    initAuth().finally(() => setReady(true))
  }, [])

  // Start notification polling + pre-fetch cart when user is known
  useEffect(() => {
    if (user) {
      startPolling(30_000)
      fetchCart()
    }
  }, [user]) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <>
      {/* ── Full-screen loading overlay (fades out when ready) ── */}
      <LoadingScreen isVisible={!ready} />

      {/* ── Toast stack ─────────────────────────────────────── */}
      <ToastContainer />

      {/* ── Routes (only render once auth is ready) ─────────── */}
      {ready && (
        <Routes>
          {/* Public — unauthenticated only */}
          <Route path="/login"           element={<PublicRoute><LoginPage /></PublicRoute>} />
          <Route path="/register"        element={<PublicRoute><RegisterPage /></PublicRoute>} />
          <Route path="/verify-email"    element={<VerifyEmailPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password"  element={<ResetPasswordPage />} />

          {/* Protected — wrapped in AppLayout + PageTransition */}
          <Route
            path="/"
            element={
              <ProtectedRoute>
                <AppLayout />
              </ProtectedRoute>
            }
          >
            {/* PageTransition wraps all child routes for fade-up animation */}
            <Route element={<PageTransition />}>
              <Route index                                element={<Navigate to="/dashboard" replace />} />
              <Route path="dashboard"                     element={<DashboardPage />} />
              <Route path="cart"                          element={<CartPage />} />
              <Route path="checkout"                      element={<CheckoutPage />} />
              <Route path="orders"                        element={<OrdersPage />} />
              <Route path="orders/:id"                    element={<OrderDetailPage />} />
              <Route path="profile"                       element={<ProfilePage />} />
              <Route path="wishlist"                      element={<WishlistPage />} />
              <Route path="notifications"                 element={<NotificationsPage />} />
              <Route path="support"                       element={<SupportPage />} />
              <Route path="support/:id"                   element={<TicketDetailPage />} />
            </Route>
          </Route>

          {/* Catch-all */}
          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      )}

      {/* Floating chatbot on all authenticated pages */}
      {ready && user && <Chatbot />}
    </>
  )
}
