import Link from 'next/link'

const footerLinks = {
  'Shop': [
    { label: 'New Arrivals',  href: '/products?sort=newest' },
    { label: 'Best Sellers',  href: '/products?sort=bestseller' },
    { label: 'Sale',          href: '/products?sale=true' },
    { label: 'All Products',  href: '/products' },
    { label: 'Categories',    href: '/categories' },
  ],
  'Help': [
    { label: 'Track Order',   href: `${process.env.NEXT_PUBLIC_APP_URL}/orders` },
    { label: 'Returns',       href: '/returns' },
    { label: 'Shipping Info', href: '/shipping' },
    { label: 'FAQs',          href: '/faq' },
    { label: 'Contact Us',    href: '/contact' },
  ],
  'Company': [
    { label: 'About Us',      href: '/about' },
    { label: 'Blog',          href: '/blog' },
    { label: 'Careers',       href: '/careers' },
    { label: 'Privacy Policy',href: '/privacy' },
    { label: 'Terms of Use',  href: '/terms' },
  ],
}

export default function Footer() {
  return (
    <footer className="bg-gray-950 text-gray-300 mt-20">
      {/* Trust strip */}
      <div className="border-b border-gray-800">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6 grid grid-cols-2 md:grid-cols-4 gap-4">
          {[
            { icon: '🚚', title: 'Free Shipping', desc: 'On orders above ₹499' },
            { icon: '↩️', title: 'Easy Returns',  desc: '7-day hassle-free returns' },
            { icon: '🔒', title: 'Secure Payments', desc: 'UPI, Cards, COD' },
            { icon: '💬', title: '24/7 Support',  desc: 'Chat with Axi anytime' },
          ].map(b => (
            <div key={b.title} className="flex items-center gap-3">
              <span className="text-2xl">{b.icon}</span>
              <div>
                <p className="text-white font-semibold text-sm">{b.title}</p>
                <p className="text-gray-400 text-xs">{b.desc}</p>
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-5 gap-8">
          {/* Brand */}
          <div className="md:col-span-2">
            <Link href="/" className="flex items-center gap-2 mb-4">
              <div className="w-8 h-8 rounded-xl bg-gradient-to-br from-primary-600 to-accent-500 flex items-center justify-center text-white font-black text-sm">P</div>
              <span className="font-black text-xl text-white">Per<span className="text-primary-400">axis</span></span>
            </Link>
            <p className="text-sm text-gray-400 mb-5 max-w-xs">Your premium Indian e-commerce destination. Quality products, fast delivery, great prices.</p>
            {/* Newsletter */}
            <div className="flex gap-2">
              <input type="email" placeholder="Your email" className="flex-1 px-4 py-2 rounded-xl bg-gray-800 border border-gray-700 text-sm text-white placeholder:text-gray-500 focus:outline-none focus:ring-2 focus:ring-primary-500" />
              <button className="px-4 py-2 bg-primary-600 text-white text-sm font-semibold rounded-xl hover:bg-primary-700 transition-colors">Subscribe</button>
            </div>
          </div>

          {/* Links */}
          {Object.entries(footerLinks).map(([section, links]) => (
            <div key={section}>
              <h4 className="text-white font-semibold mb-4 text-sm uppercase tracking-wider">{section}</h4>
              <ul className="space-y-2">
                {links.map(l => (
                  <li key={l.label}>
                    <Link href={l.href} className="text-sm text-gray-400 hover:text-white transition-colors">
                      {l.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>

        <div className="mt-12 pt-8 border-t border-gray-800 flex flex-col md:flex-row items-center justify-between gap-4">
          <p className="text-xs text-gray-500">© {new Date().getFullYear()} Per-axis. All rights reserved.</p>
          {/* Payment icons */}
          <div className="flex items-center gap-3 text-gray-400 text-xs">
            {['UPI', 'Visa', 'Mastercard', 'RuPay', 'COD'].map(m => (
              <span key={m} className="px-2 py-1 rounded border border-gray-700 font-medium">{m}</span>
            ))}
          </div>
        </div>
      </div>
    </footer>
  )
}
