import type { Metadata, Viewport } from 'next';
import './globals.css';
import { WorkspaceProvider } from '@/components/layout/WorkspaceContext';
import { AuthProvider } from '@/components/auth/AuthContext';
import { AuthModal } from '@/components/auth/AuthModal';

export const viewport: Viewport = {
  width: 'device-width',
  initialScale: 1,
  maximumScale: 5,
  viewportFit: 'cover',
  themeColor: '#060d24',
};

const SITE_URL = 'https://trendvex.in';
const googleVerify = process.env.NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION || undefined;
const bingVerify = process.env.NEXT_PUBLIC_BING_SITE_VERIFICATION || undefined;

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  applicationName: 'TRENDVEX',
  category: 'technology',
  title: {
    default: 'TRENDVEX — AI Social Media Analytics Platform',
    template: '%s | TRENDVEX',
  },
  description:
    'Analyze YouTube and X channels, videos, and posts with real metrics, content writing tools, and practical AI growth insights in one fast workspace.',
  keywords: [
    'TRENDVEX',
    'AI social media analytics',
    'social media analytics platform',
    'social media analytics dashboard',
    'YouTube analytics platform',
    'X analytics dashboard',
    'AI content insights',
    'social media intelligence',
    'YouTube and X telemetry',
  ],
  alternates: {
    canonical: SITE_URL,
  },
  formatDetection: {
    email: false,
    address: false,
    telephone: false,
  },
  authors: [{ name: 'TRENDVEX', url: SITE_URL }],
  openGraph: {
    type: 'website',
    locale: 'en_US',
    url: SITE_URL,
    siteName: 'TRENDVEX',
    title: 'TRENDVEX — AI Social Media Analytics & Intelligence Platform',
    description:
      'Turn social media data into smarter growth decisions across YouTube and X with transparent, evidence-backed intelligence.',
    images: [
      {
        url: '/images/trendvex-logo-horizontal.png',
        width: 1200,
        height: 630,
        alt: 'TRENDVEX AI Social Media Analytics Platform',
      },
    ],
  },
  twitter: {
    card: 'summary_large_image',
    title: 'TRENDVEX — AI Social Media Analytics Platform',
    description:
      'Understand YouTube and X performance with real data, content audits, and evidence-backed AI recommendations.',
    images: ['/images/trendvex-logo-horizontal.png'],
  },
  robots: {
    index: true,
    follow: true,
    googleBot: {
      index: true,
      follow: true,
      'max-snippet': -1,
      'max-image-preview': 'large',
    },
  },
  verification: {
    google: googleVerify,
    other: bingVerify ? { 'msvalidate.01': bingVerify } : undefined,
  },
  icons: {
    icon: [
      { url: '/favicon.ico' },
      { url: '/images/trendvex-icon.png', type: 'image/png' },
    ],
    apple: [{ url: '/images/trendvex-icon.png', type: 'image/png' }],
  },
};

const ROOT_JSON_LD = {
  '@context': 'https://schema.org',
  '@graph': [
    {
      '@type': 'Organization',
      name: 'TRENDVEX',
      url: SITE_URL,
      logo: `${SITE_URL}/images/trendvex-icon.png`,
      sameAs: [],
    },
    {
      '@type': 'WebSite',
      name: 'TRENDVEX',
      url: SITE_URL,
      description: 'AI-powered social media analytics and intelligence platform for YouTube and X.',
    },
    {
      '@type': 'SoftwareApplication',
      name: 'TRENDVEX',
      applicationCategory: 'BusinessApplication',
      operatingSystem: 'Web',
      url: SITE_URL,
      description:
        'Social media analytics dashboard supporting YouTube and X, persistent user analysis history, saved intelligence reports, and evidence-backed AI content insights.',
    },
    {
      '@type': 'FAQPage',
      mainEntity: [
        {
          '@type': 'Question',
          name: 'Which social media platforms does TRENDVEX support?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'TRENDVEX connects YouTube and X through the TRENDVEX Signal Core to analyze channels, videos, profiles, and individual posts.',
          },
        },
        {
          '@type': 'Question',
          name: 'Are user analysis entries saved to an account?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'Yes. Every YouTube and X URL submitted by a signed-in user is securely persisted under their account in the database so reports and trends remain accessible across sessions.',
          },
        },
        {
          '@type': 'Question',
          name: 'Does TRENDVEX fabricate unavailable engagement metrics?',
          acceptedAnswer: {
            '@type': 'Answer',
            text: 'No. TRENDVEX clearly labels unavailable or private metrics instead of inventing zeros or estimates, and separates verified data from AI recommendations.',
          },
        },
      ],
    },
  ],
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className="h-full antialiased">
      <body className="min-h-full flex flex-col bg-[#060d24] text-white selection:bg-cyan-400/30 selection:text-white">
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(ROOT_JSON_LD) }}
        />
        <AuthProvider>
          <WorkspaceProvider>{children}</WorkspaceProvider>
          <AuthModal />
        </AuthProvider>
      </body>
    </html>
  );
}
