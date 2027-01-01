import type { Metadata } from 'next';
import Link from 'next/link';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'About TRENDVEX — Social Intelligence',
  description:
    'Learn how TRENDVEX helps creators, teams, and marketers analyze YouTube and X content with transparent data provenance and zero fabricated metrics.',
  alternates: { canonical: 'https://trendvex.in/about' },
};

export default function AboutPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'About', href: '/about' }]}
      badge="About TRENDVEX"
      title="Built for Clarity, Not Vanity Metrics."
      subtitle="TRENDVEX is an AI-assisted social media intelligence platform designed to separate verified platform data from hypotheses — so creators and marketing teams make decisions grounded in evidence."
    >
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <article className="liquid-glass glass-glow-widget p-6 space-y-3">
          <h2 className="text-lg font-bold text-[#14122B]">Our Honesty Principle</h2>
          <p className="text-sm text-[#5B5675] leading-relaxed">
            Many analytics tools fill gaps with guesses or misleading zeroes. TRENDVEX clearly separates real visible statistics from creative suggestions — and marks unavailable numbers honestly instead of inventing estimates.
          </p>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-3">
          <h2 className="text-lg font-bold text-[#14122B]">What We Offer Today</h2>
          <p className="text-sm text-[#5B5675] leading-relaxed">
            TRENDVEX focuses on{' '}
            <Link href="/youtube-analytics" className="text-[#4F5BD5] font-medium hover:underline">YouTube channel and video analytics</Link>,{' '}
            <Link href="/x-analytics" className="text-[#4F5BD5] font-medium hover:underline">X post and profile intelligence</Link>,{' '}
            <Link href="/ai-content-insights" className="text-[#4F5BD5] font-medium hover:underline">plain-English AI insights</Link>, Content Writing, a private 7-day Content Calendar, and saved Reports under your account.
          </p>
        </article>
      </div>
    </SeoPageLayout>
  );
}
