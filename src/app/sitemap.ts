import type { MetadataRoute } from 'next';

const SITE_URL = 'https://trendvex.in';
const LAST_MOD = new Date('2027-01-01T00:00:00.000Z');

export default function sitemap(): MetadataRoute.Sitemap {
  const publicPages: Array<{ path: string; priority: number; changeFrequency: 'weekly' | 'monthly' }> = [
    { path: '', priority: 1.0, changeFrequency: 'weekly' },
    { path: '/about', priority: 0.85, changeFrequency: 'monthly' },
    { path: '/services', priority: 0.9, changeFrequency: 'weekly' },
    { path: '/social-media-analytics', priority: 0.9, changeFrequency: 'weekly' },
    { path: '/youtube-analytics', priority: 0.88, changeFrequency: 'weekly' },
    { path: '/x-analytics', priority: 0.88, changeFrequency: 'weekly' },
    { path: '/instagram-analytics', priority: 0.72, changeFrequency: 'monthly' },
    { path: '/ai-content-insights', priority: 0.88, changeFrequency: 'weekly' },
    { path: '/resources', priority: 0.82, changeFrequency: 'weekly' },
    { path: '/contact', priority: 0.8, changeFrequency: 'monthly' },
    { path: '/privacy-policy', priority: 0.4, changeFrequency: 'monthly' },
    { path: '/terms', priority: 0.4, changeFrequency: 'monthly' },
  ];

  return publicPages.map((p) => ({
    url: `${SITE_URL}${p.path}`,
    lastModified: LAST_MOD,
    changeFrequency: p.changeFrequency,
    priority: p.priority,
  }));
}
