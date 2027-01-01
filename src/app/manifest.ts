import type { MetadataRoute } from 'next';

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: 'TRENDVEX — AI Social Media Analytics',
    short_name: 'TRENDVEX',
    description:
      'Analyze YouTube and X performance with real metrics, content writing tools, and practical AI growth insights.',
    start_url: '/',
    display: 'standalone',
    orientation: 'any',
    background_color: '#040817',
    theme_color: '#060d24',
    icons: [
      {
        src: '/images/trendvex-icon.png',
        sizes: '512x512',
        type: 'image/png',
        purpose: 'any',
      },
      {
        src: '/favicon.ico',
        sizes: 'any',
        type: 'image/x-icon',
      },
    ],
  };
}
