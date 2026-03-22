import { Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider } from './contexts/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import Layout from './components/layout/Layout'
import Login from './pages/Login'
import Dashboard from './pages/Dashboard'
import Products from './pages/Products'
import Orders from './pages/Orders'
import OrderDetail from './pages/OrderDetail'
import Users from './pages/Users'
import UserDetail from './pages/UserDetail'
import Analytics from './pages/Analytics'
import SupportTickets from './pages/SupportTickets'
import TicketDetail from './pages/TicketDetail'
import AIManagement from './pages/AIManagement'
import System from './pages/System'
import Notifications from './pages/Notifications'
import Broadcasts from './pages/Broadcasts'
import Coupons from './pages/Coupons'
import Inventory from './pages/Inventory'

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route element={<ProtectedRoute />}>
          <Route element={<Layout />}>
            <Route index element={<Dashboard />} />
            <Route path="products" element={<Products />} />
            <Route path="orders" element={<Orders />} />
            <Route path="orders/:id" element={<OrderDetail />} />
            <Route path="users" element={<Users />} />
            <Route path="users/:id" element={<UserDetail />} />
            <Route path="analytics" element={<Analytics />} />
            <Route path="support" element={<SupportTickets />} />
            <Route path="support/:id" element={<TicketDetail />} />
            <Route path="ai" element={<AIManagement />} />
            <Route path="system" element={<System />} />
            <Route path="notifications" element={<Notifications />} />
            <Route path="broadcasts" element={<Broadcasts />} />
            <Route path="coupons" element={<Coupons />} />
            <Route path="inventory" element={<Inventory />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </AuthProvider>
  )
}
