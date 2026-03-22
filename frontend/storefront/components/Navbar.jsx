'use client'
import { useState, useRef, useEffect, useCallback } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import {
  MagnifyingGlassIcon, ShoppingCartIcon, HeartIcon,
  UserIcon, Bars3Icon, XMarkIcon, ChevronDownIcon,
} from '@heroicons/react/24/outline'
import { motion, AnimatePresence } from 'framer-motion'

const APP = process.env.NEXT_PUBLIC_APP_URL

const navLinks = [
  { label: 'Products', href: '/products' },
  { label: 'Categories', href: '/categories' },
  { label: 'New Arrivals', href: '/products?sort=newest' },
  { label: 'Best Sellers', href: '/products?sort=bestseller' },
  { label: 'Deals', href: '/products?sale=true' },
]

export default function Navbar() {
  const [query, setQuery]       = useState('')
  const [open, setOpen]         = useState(false)
  const [scrolled, setScrolled] = useState(false)
  const router                  = useRouter()
  const debounce                = useRef(null)

  useEffect(() => {
    const fn = () => setScrolled(window.scrollY > 10)
    window.addEventListener('scroll', fn)
    return () => window.removeEventListener('scroll', fn)
  }, [])

  const handleSearch = (e) => {
    e.preventDefault()
    if (query.trim()) router.push(`/search?q=${encodeURIComponent(query.trim())}`)
  }

  return (
    <header className={`sticky top-0 z-50 w-full bg-white transition-shadow duration-200 ${scrolled ? 'shadow-md' : 'border-b border-gray-100'}`}>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <nav className="flex items-center gap-4 h-16">

          {/* Logo */}
          <Link href="/" className="flex-shrink-0 flex items-center gap-2 group">
            <div className="w-8 h-8 rounded-xl bg-gradient-to-br from-primary-600 to-accent-500 flex items-center justify-center text-white font-black text-sm group-hover:scale-110 transition-transform">P</div>
            <span className="font-black text-xl text-gray-900 hidden sm:block">Per<span className="text-primary-600">axis</span></span>
          </Link>

          {/* Desktop nav links */}
          <div className="hidden lg:flex items-center gap-6 flex-1 justify-center">
            {navLinks.map(l => (
              <Link key={l.href} href={l.href} className="text-sm font-medium text-gray-600 hover:text-primary-600 transition-colors">
                {l.label}
              </Link>
            ))}
          </div>

          {/* Search */}
          <form onSubmit={handleSearch} className="flex-1 max-w-md hidden md:flex">
            <div className="relative w-full">
              <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
              <input
                value={query}
                onChange={e => setQuery(e.target.value)}
                placeholder="Search products, brands…"
                className="input pl-9 text-sm"
              />
            </div>
          </form>

          {/* Action icons */}
          <div className="flex items-center gap-2 ml-auto">
            <Link href={`${APP}/wishlist`} className="p-2 rounded-xl hover:bg-gray-100 transition-colors hidden sm:flex">
              <HeartIcon className="w-5 h-5 text-gray-600" />
            </Link>
            <Link href={`${APP}/cart`} className="p-2 rounded-xl hover:bg-gray-100 transition-colors relative">
              <ShoppingCartIcon className="w-5 h-5 text-gray-600" />
            </Link>
            <Link href={`${APP}/login`} className="hidden sm:flex btn-primary py-2 text-sm">
              <UserIcon className="w-4 h-4" /> Sign In
            </Link>
            <button onClick={() => setOpen(o => !o)} className="lg:hidden p-2 rounded-xl hover:bg-gray-100 transition-colors">
              {open ? <XMarkIcon className="w-5 h-5" /> : <Bars3Icon className="w-5 h-5" />}
            </button>
          </div>
        </nav>
      </div>

      {/* Mobile menu */}
      <AnimatePresence>
        {open && (
          <motion.div
            initial={{ height: 0, opacity: 0 }} animate={{ height: 'auto', opacity: 1 }} exit={{ height: 0, opacity: 0 }}
            className="lg:hidden overflow-hidden border-t border-gray-100 bg-white"
          >
            <div className="px-4 py-3 space-y-1">
              <form onSubmit={handleSearch} className="flex mb-3">
                <div className="relative w-full">
                  <MagnifyingGlassIcon className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
                  <input value={query} onChange={e => setQuery(e.target.value)} placeholder="Search…" className="input pl-9 text-sm" />
                </div>
              </form>
              {navLinks.map(l => (
                <Link key={l.href} href={l.href} onClick={() => setOpen(false)}
                  className="flex items-center px-3 py-2.5 rounded-xl text-sm font-medium text-gray-700 hover:bg-primary-50 hover:text-primary-700 transition-colors">
                  {l.label}
                </Link>
              ))}
              <div className="pt-2 border-t border-gray-100 flex gap-2">
                <Link href={`${APP}/login`} className="flex-1 btn-primary justify-center text-sm py-2">Sign In</Link>
              </div>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </header>
  )
}
