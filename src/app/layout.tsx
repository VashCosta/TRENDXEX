import type { Metadata } from 'next';
import { Geist, Geist_Mono } from 'next/font/google';
import './globals.css';

const geistSans = Geist({
  variable: '--font-geist-sans',
  subsets: ['latin'],
});

const geistMono = Geist_Mono({
  variable: '--font-geist-mono',
  subsets: ['latin'],
});

export const metadata: Metadata = {
  title: 'TRENDVEX — AI Social Media Intelligence Platform',
  description:
    'Decode the Trend. Dominate the Feed. Professional social media intelligence for YouTube, Instagram, and X with empirical metrics, NLP sentiment analysis, and grounded AI recommendations.',
  keywords: [
    'TRENDVEX',
    'Social Media Intelligence',
    'YouTube Analytics',
    'Instagram Analytics',
    'X Analytics',
    'Sentiment Analysis',
    'Engagement Rate Calculator',
    'FastAPI',
    'Next.js Dashboard',
  ],
  authors: [{ name: 'TRENDVEX Engineering' }],
  openGraph: {
    title: 'TRENDVEX — Decode the Trend. Dominate the Feed.',
    description:
      'Paste any YouTube, Instagram, or X link to uncover empirical performance metrics, audience reactions, and evidence-grounded recommendations.',
    type: 'website',
    siteName: 'TRENDVEX',
  },
  icons: {
    icon: '/favicon.ico',
  },
};

import { AmbientVfxBackground } from '@/components/trendvex/AmbientVfxBackground';

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en" className={`${geistSans.variable} ${geistMono.variable} h-full antialiased dark`}>
      <body className="min-h-full flex flex-col bg-[#08080d] text-[#fafafa] relative selection:bg-red-500 selection:text-white">
        <AmbientVfxBackground />
        {children}
      </body>
    </html>
  );
}
