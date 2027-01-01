import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'X Analytics — Post Intelligence & Strategy',
  description:
    'Analyze X posts and profiles with public metadata, observed hashtag intelligence, AI-classified sentiment, saved reports, and 7-day strategy plans.',
  alternates: { canonical: 'https://trendvex.in/x-analytics' },
};

export default function XAnalyticsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[
        { label: 'Home', href: '/' },
        { label: 'X Analytics', href: '/x-analytics' },
      ]}
      badge="X Intelligence Engine"
      title="X Content Intelligence Built on Clear Signals"
      subtitle="Inspect post structure, hooks, hashtags, mentions, and AI-classified sentiment from public content — with transparent data-availability indicators."
    >
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <article className="liquid-glass glass-glow-widget p-6 space-y-2.5">
          <h2 className="text-lg font-bold text-[#14122B]">What You Get</h2>
          <ul className="list-disc pl-5 text-sm text-[#5B5675] space-y-1.5">
            <li>Public post metadata resolution and creator identification</li>
            <li>Observed vs AI-suggested hashtag separation &amp; co-occurring pairs</li>
            <li>AI-classified sentiment clearly distinguished from public counts</li>
            <li>7-day content strategy ideas &amp; structured saved reports</li>
          </ul>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2.5">
          <h2 className="text-lg font-bold text-[#14122B]">Data Availability Transparency</h2>
          <p className="text-sm text-[#5B5675] leading-relaxed">
            When follower, like, reply, repost, or impression counts are not publicly available, they are labeled honestly as <strong>Unavailable</strong> — never fake zeroes.
          </p>
        </article>
      </div>
    </SeoPageLayout>
  );
}
