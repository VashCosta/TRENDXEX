import type { MetadataRoute } from 'next';

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        userAgent: '*',
        allow: [
          '/',
          '/about',
          '/services',
          '/social-media-analytics',
          '/youtube-analytics',
          '/x-analytics',
          '/instagram-analytics',
          '/ai-content-insights',
          '/resources',
          '/contact',
          '/privacy-policy',
          '/terms',
          '/images/',
          '/_next/static/',
        ],
        disallow: [
          '/api/',
          '/admin/',
          '/dashboard',
          '/analytics',
          '/youtube',
          '/x',
          '/instagram',
          '/ai-insights',
          '/content-performance',
          '/content-planner',
          '/content-studio',
          '/reports',
          '/history',
          '/connections',
          '/settings',
          '/account',
          '/analysis/',
        ],
      },
    ],
    sitemap: 'https://trendvex.in/sitemap.xml',
    host: 'https://trendvex.in',
  };
}
