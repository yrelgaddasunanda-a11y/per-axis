/** @type {import('next-sitemap').IConfig} */
module.exports = {
  siteUrl:           process.env.NEXT_PUBLIC_SITE_URL || 'https://peraxis.vaddinaveenkumar.dev',
  generateRobotsTxt: true,
  robotsTxtOptions: {
    policies: [
      { userAgent: '*', allow: '/' },
      { userAgent: '*', disallow: ['/api/', '/_next/', '/admin/'] },
    ],
  },
  exclude:         ['/search', '/api/*'],
  changefreq:      'daily',
  priority:        0.7,
  sitemapSize:     5000,
  additionalPaths: async (config) => [
    { loc: '/', changefreq: 'daily', priority: 1.0 },
    { loc: '/products', changefreq: 'daily', priority: 0.9 },
  ],
}
