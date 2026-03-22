import './globals.css'
import Navbar from '@/components/Navbar'
import Footer from '@/components/Footer'

export const metadata = {
  title: { default: 'Per-axis — Shop Premium Indian Products', template: '%s | Per-axis' },
  description: 'Per-axis — your one-stop shop for premium Indian products. Free shipping above ₹499. Easy returns. Shop electronics, fashion, home & more.',
  keywords: ['per-axis', 'peraxis', 'online shopping', 'india', 'ecommerce'],
  metadataBase: new URL(process.env.NEXT_PUBLIC_SITE_URL || 'https://peraxis.vaddinaveenkumar.dev'),
  openGraph: {
    type:     'website',
    locale:   'en_IN',
    siteName: 'Per-axis',
    images:   [{ url: '/og-default.jpg', width: 1200, height: 630, alt: 'Per-axis' }],
  },
  twitter: { card: 'summary_large_image', creator: '@peraxis' },
  robots:  { index: true, follow: true },
}

export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="" />
        {/* Design system fonts */}
        <link
          href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&family=DM+Sans:wght@400;500;600;700&family=JetBrains+Mono:wght@400;600&display=swap"
          rel="stylesheet"
        />
        <link rel="icon" href="/favicon.ico" />
        <meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
      </head>
      <body
        className="min-h-screen flex flex-col bg-white"
        style={{ fontFamily: "'DM Sans', sans-serif" }}
      >
        <Navbar />
        <main className="flex-1">{children}</main>
        <Footer />
      </body>
    </html>
  )
}
