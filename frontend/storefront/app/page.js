import { Suspense } from 'react'
import Link from 'next/link'
import Image from 'next/image'
import {
  ArrowRightIcon, SparklesIcon, ShieldCheckIcon,
  TruckIcon, ArrowPathIcon, ChatBubbleLeftRightIcon,
} from '@heroicons/react/24/outline'
import ProductCard from '@/components/ProductCard'
import CategoryCard from '@/components/CategoryCard'
import { ProductGridSkeleton, SectionSkeleton } from '@/components/SkeletonLoaders'
import {
  getCategories, getFeaturedProducts, getNewArrivals,
  getBestSellers, getTrending,
} from '@/lib/api'

export const revalidate = 60

// ── Demo floating product cards data ────────────────────────
const FLOATING_CARDS = [
  { name: 'Premium Earbuds', price: '₹1,499', img: 'https://images.unsplash.com/photo-1590658268037-6bf12165a8df?w=200&q=75', delay: '0s',    rotate:  'rotate-2',  pos: 'top-8 right-0' },
  { name: 'Smart Watch',     price: '₹3,999', img: 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=200&q=75', delay: '1s',    rotate: '-rotate-1', pos: 'top-48 right-52' },
  { name: 'Sneakers',        price: '₹2,299', img: 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=200&q=75', delay: '0.5s',  rotate:  'rotate-1',  pos: 'bottom-8 right-20' },
]

// ── Hero ──────────────────────────────────────────────────────
function HeroSection() {
  return (
    <section
      className="min-h-[90vh] flex items-center bg-white relative overflow-hidden"
      style={{
        backgroundImage:
          'radial-gradient(at 80% 20%, hsla(240,100%,74%,0.12) 0px, transparent 50%), radial-gradient(at 0% 50%, hsla(225,100%,70%,0.08) 0px, transparent 50%)',
      }}
    >
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 w-full py-20 grid grid-cols-1 lg:grid-cols-2 gap-12 items-center">

        {/* ── Left content ──────────────────────────── */}
        <div className="max-w-xl">
          {/* Badge pill */}
          <span className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-brand-100 text-brand-700 text-sm font-semibold mb-6 animate-bounce-sm">
            <SparklesIcon className="w-4 h-4" />
            New Arrivals 2026
          </span>

          {/* Headline */}
          <h1
            className="text-6xl sm:text-7xl font-bold tracking-tight leading-none text-surface-900 mb-6"
            style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
          >
            Shop Premium.<br />
            Live{' '}
            <span
              className="text-gradient-brand"
              style={{ WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent', backgroundImage: 'linear-gradient(135deg,#4f46e5 0%,#7c3aed 100%)' }}
            >
              Brilliant.
            </span>
          </h1>

          {/* Subtitle */}
          <p className="text-xl text-surface-500 max-w-lg mb-8 leading-relaxed">
            Discover thousands of curated products — electronics, fashion, home & more. Free shipping above ₹499.
          </p>

          {/* CTA row */}
          <div className="flex flex-wrap gap-4 mb-8">
            <Link
              href="/products"
              className="inline-flex items-center gap-2 bg-gradient-to-br from-amber-400 to-orange-500 text-white font-bold text-base px-8 py-4 rounded-2xl hover:opacity-90 hover:scale-[1.02] transition-all duration-200 shadow-glow-gold"
            >
              Shop Now <ArrowRightIcon className="w-5 h-5" />
            </Link>
            <Link
              href="/products"
              className="inline-flex items-center gap-2 border-2 border-surface-200 text-surface-700 font-semibold text-base px-8 py-4 rounded-2xl hover:border-brand-400 hover:text-brand-600 transition-all duration-200"
            >
              View Catalog
            </Link>
          </div>

          {/* Trust pills */}
          <div className="flex flex-wrap gap-5">
            {[
              { icon: ShieldCheckIcon, text: '100% Secure Payments' },
              { icon: TruckIcon,       text: 'Free Shipping ₹499+' },
              { icon: ArrowPathIcon,   text: '7-Day Easy Returns' },
            ].map(({ icon: Icon, text }) => (
              <div key={text} className="flex items-center gap-2 text-sm text-surface-500">
                <Icon className="w-4 h-4 text-brand-600 flex-shrink-0" />
                {text}
              </div>
            ))}
          </div>

          {/* Hero stats */}
          <div className="border-t border-surface-100 mt-14 pt-8 grid grid-cols-3 gap-8 max-w-xl">
            {[
              { num: '2M+',  label: 'Happy Customers' },
              { num: '50K+', label: 'Products Listed' },
              { num: '4.8★', label: 'Average Rating' },
            ].map(({ num, label }) => (
              <div key={label}>
                <p
                  className="text-3xl font-bold text-surface-900"
                  style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
                >
                  {num}
                </p>
                <p className="text-sm text-surface-500 mt-0.5">{label}</p>
              </div>
            ))}
          </div>
        </div>

        {/* ── Right: floating product cards ─────────── */}
        <div className="hidden lg:block relative h-[500px]">
          {FLOATING_CARDS.map(card => (
            <div
              key={card.name}
              className={`absolute ${card.pos} ${card.rotate} bg-white shadow-card-premium rounded-2xl p-4 w-48 border border-surface-100`}
              style={{ animation: `float 4s ease-in-out infinite`, animationDelay: card.delay }}
            >
              <div className="h-28 bg-surface-50 rounded-xl mb-3 overflow-hidden">
                <Image
                  src={card.img}
                  alt={card.name}
                  width={192}
                  height={112}
                  className="w-full h-full object-cover"
                />
              </div>
              <p className="text-sm font-semibold text-surface-900 leading-tight truncate">{card.name}</p>
              <p
                className="text-sm font-bold text-brand-700 mt-0.5"
                style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
              >
                {card.price}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  )
}

// ── Trust section (card grid, not emoji strip) ────────────────
function TrustSection() {
  return (
    <section className="py-16 bg-surface-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
          {[
            { title: 'Free Shipping',  desc: 'On orders above ₹499',       icon: TruckIcon },
            { title: 'Easy Returns',   desc: '7-day hassle-free returns',   icon: ArrowPathIcon },
            { title: 'Secure Payment', desc: '100% safe with Razorpay',     icon: ShieldCheckIcon },
            { title: '24/7 Support',   desc: 'Always here for you',         icon: ChatBubbleLeftRightIcon },
          ].map(({ title, desc, icon: Icon }) => (
            <div key={title} className="card p-6 text-center card-hover">
              <div className="w-12 h-12 bg-brand-100 rounded-2xl flex items-center justify-center mx-auto mb-4">
                <Icon className="w-6 h-6 text-brand-600" />
              </div>
              <p
                className="font-bold text-surface-900 text-sm"
                style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
              >
                {title}
              </p>
              <p className="text-xs text-surface-400 mt-1">{desc}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  )
}

// ── Categories ────────────────────────────────────────────────
async function CategoriesSection() {
  const categories = await getCategories().catch(() => [])
  const featured   = categories.slice(0, 6)
  if (!featured.length) return null

  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
      <div className="flex items-end justify-between mb-8">
        <div>
          <h2
            className="text-2xl font-bold text-surface-900"
            style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
          >
            Shop by Category
          </h2>
          <p className="text-surface-500 mt-1">Find what you love</p>
        </div>
        <Link href="/categories" className="flex items-center gap-1 text-brand-600 font-semibold text-sm hover:gap-2 transition-all">
          All categories <ArrowRightIcon className="w-4 h-4" />
        </Link>
      </div>
      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4">
        {featured.map(cat => <CategoryCard key={cat.id ?? cat._id} category={cat} />)}
      </div>
    </section>
  )
}

// ── Featured products ─────────────────────────────────────────
async function FeaturedProductsSection() {
  const { content = [] } = await getFeaturedProducts(8).catch(() => ({ content: [] }))
  if (!content.length) return null

  return (
    <section className="py-14 bg-surface-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-end justify-between mb-8">
          <div>
            <h2
              className="text-2xl font-bold text-surface-900"
              style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
            >
              Featured Products
            </h2>
            <p className="text-surface-500 mt-1">Hand-picked just for you</p>
          </div>
          <Link href="/products?featured=true" className="flex items-center gap-1 text-brand-600 font-semibold text-sm hover:gap-2 transition-all">
            See all <ArrowRightIcon className="w-4 h-4" />
          </Link>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-6">
          {content.slice(0, 8).map(p => <ProductCard key={p.id ?? p._id} product={p} />)}
        </div>
      </div>
    </section>
  )
}

// ── New arrivals ──────────────────────────────────────────────
async function NewArrivalsSection() {
  const { content = [] } = await getNewArrivals(4).catch(() => ({ content: [] }))
  if (!content.length) return null

  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14">
      <div className="flex items-end justify-between mb-8">
        <div>
          <h2
            className="text-2xl font-bold text-surface-900"
            style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
          >
            New Arrivals
          </h2>
          <p className="text-surface-500 mt-1">Just landed this week</p>
        </div>
        <Link href="/products?sort=newest" className="flex items-center gap-1 text-brand-600 font-semibold text-sm hover:gap-2 transition-all">
          View all <ArrowRightIcon className="w-4 h-4" />
        </Link>
      </div>
      <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-6">
        {content.map(p => <ProductCard key={p.id ?? p._id} product={p} />)}
      </div>
    </section>
  )
}

// ── Best sellers ──────────────────────────────────────────────
async function BestSellersSection() {
  const { content = [] } = await getBestSellers(4).catch(() => ({ content: [] }))
  if (!content.length) return null

  return (
    <section className="py-14 bg-surface-50">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-end justify-between mb-8">
          <div>
            <h2
              className="text-2xl font-bold text-surface-900"
              style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
            >
              Best Sellers
            </h2>
            <p className="text-surface-500 mt-1">What everyone's buying</p>
          </div>
          <Link href="/products?sort=bestseller" className="flex items-center gap-1 text-brand-600 font-semibold text-sm hover:gap-2 transition-all">
            View all <ArrowRightIcon className="w-4 h-4" />
          </Link>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-6">
          {content.map(p => <ProductCard key={p.id ?? p._id} product={p} />)}
        </div>
      </div>
    </section>
  )
}

// ── Promo banners ─────────────────────────────────────────────
function PromoBanners() {
  return (
    <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-14 grid grid-cols-1 md:grid-cols-2 gap-6">
      {[
        { text: 'Up to 50% off Electronics', sub: 'Limited time deal', href: '/products?category=electronics&sale=true', color: 'from-blue-600 to-cyan-500' },
        { text: 'Free Shipping This Week',   sub: 'No minimum order',  href: '/products', color: 'from-emerald-600 to-teal-500' },
      ].map(b => (
        <Link key={b.text} href={b.href}
          className={`relative overflow-hidden rounded-2xl bg-gradient-to-r ${b.color} text-white p-8 group hover:shadow-xl transition-shadow duration-300`}>
          <p className="text-xs font-semibold uppercase tracking-wider opacity-80">{b.sub}</p>
          <h3
            className="text-2xl font-black mt-1"
            style={{ fontFamily: "'Plus Jakarta Sans', sans-serif" }}
          >
            {b.text}
          </h3>
          <div className="flex items-center gap-1 text-sm font-semibold mt-3 group-hover:gap-2 transition-all">
            Shop Now <ArrowRightIcon className="w-4 h-4" />
          </div>
        </Link>
      ))}
    </section>
  )
}

// ── Page ──────────────────────────────────────────────────────
export default async function HomePage() {
  return (
    <div className="space-y-0">
      <HeroSection />
      <TrustSection />
      <Suspense fallback={<SectionSkeleton />}>
        <CategoriesSection />
      </Suspense>
      <Suspense fallback={<ProductGridSkeleton count={8} />}>
        <FeaturedProductsSection />
      </Suspense>
      <Suspense fallback={<ProductGridSkeleton count={4} />}>
        <NewArrivalsSection />
      </Suspense>
      <PromoBanners />
      <Suspense fallback={<ProductGridSkeleton count={4} />}>
        <BestSellersSection />
      </Suspense>
    </div>
  )
}
