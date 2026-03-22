/** @type {import('next').NextConfig} */
const nextConfig = {
  images: {
    remotePatterns: [
      { protocol: 'https', hostname: 'res.cloudinary.com' },
      { protocol: 'https', hostname: 'cdn.peraxis.vaddinaveenkumar.dev' },
      { protocol: 'https', hostname: 'images.unsplash.com' },
    ],
    loader: 'custom',
    loaderFile: './lib/cloudinary.js',
  },
  async rewrites() {
    return [
      {
        source: '/api/:path*',
        destination: `${process.env.NEXT_PUBLIC_API_URL}/api/:path*`,
      },
      {
        source: '/ai/:path*',
        destination: `${process.env.NEXT_PUBLIC_AI_URL}/:path*`,
      },
    ]
  },
  async headers() {
    return [
      {
        source: '/(.*)',
        headers: [
          { key: 'X-Frame-Options', value: 'DENY' },
          { key: 'X-Content-Type-Options', value: 'nosniff' },
          { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
        ],
      },
    ]
  },
  experimental: { optimizePackageImports: ['@heroicons/react'] },
  output: 'standalone',
}

module.exports = nextConfig
