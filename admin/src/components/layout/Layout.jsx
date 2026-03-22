import { useState, useEffect } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import Sidebar from './Sidebar'
import Header from './Header'

// Default to dark mode for admin
if (typeof document !== 'undefined') {
  document.documentElement.classList.add('dark')
}

export default function Layout() {
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false)
  const [mobileOpen, setMobileOpen]             = useState(false)
  const location                                = useLocation()

  // Close mobile sidebar on route change
  useEffect(() => { setMobileOpen(false) }, [location.pathname])

  // Lock body scroll when mobile drawer is open
  useEffect(() => {
    document.body.style.overflow = mobileOpen ? 'hidden' : ''
    return () => { document.body.style.overflow = '' }
  }, [mobileOpen])

  // Demo unread count — replace with real data from notification store/query
  const unreadCount = 3

  return (
    <div className="flex h-screen overflow-hidden bg-surface-900">

      {/* ── Sidebar ─────────────────────────────────────── */}
      <Sidebar
        collapsed={sidebarCollapsed}
        setCollapsed={setSidebarCollapsed}
        mobileOpen={mobileOpen}
        setMobileOpen={setMobileOpen}
        unreadCount={unreadCount}
      />

      {/* ── Main column ─────────────────────────────────── */}
      <div className="flex flex-col flex-1 min-w-0 overflow-hidden">

        {/* Sticky header */}
        <Header
          onMobileMenuToggle={() => setMobileOpen(true)}
          unreadCount={unreadCount}
        />

        {/* Scrollable content area */}
        <main className="flex-1 overflow-y-auto p-4 lg:p-6 bg-surface-900">
          <div className="animate-fade-up">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}
