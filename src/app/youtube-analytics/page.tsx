import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'YouTube Analytics — Channel & Video Insights',
  description:
    'Analyze public YouTube channels, videos, and Shorts. Track views, likes, comments, engagement rates, saved reports, and AI recommendations.',
  alternates: { canonical: 'https://trendvex.in/youtube-analytics' },
};

export default function YouTubeAnalyticsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[
        { label: 'Home', href: '/' },
        { label: 'YouTube Analytics', href: '/youtube-analytics' },
      ]}
      badge="YouTube Intelligence"
      title="YouTube Analytics Built Around Real Channel Evidence"
      subtitle="Paste any public YouTube channel, video, or Shorts link to retrieve verified statistics, compute transparent engagement rates, and uncover actionable content experiments."
    >
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <article className="liquid-glass glass-glow-widget p-6 space-y-2.5">
          <h2 className="text-lg font-bold text-[#14122B]">Available Metrics</h2>
          <ul className="list-disc pl-5 text-sm text-[#5B5675] space-y-1.5">
            <li>Channel identity, subscriber count (when public), and video count</li>
            <li>Video and Short views, likes, comments, and publication dates</li>
            <li>Transparent engagement formula calculated strictly from retrieved values</li>
            <li>Saved intelligence reports in your workspace</li>
          </ul>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2.5">
          <h2 className="text-lg font-bold text-[#14122B]">Public Scope &amp; Limitations</h2>
          <p className="text-sm text-[#5B5675] leading-relaxed">
            Public YouTube analytics do not expose private creator metrics such as watch-time retention curves, thumbnail CTR, or viewer demographics. TRENDVEX never fabricates those values and labels them clearly as unavailable.
          </p>
        </article>
      </div>
    </SeoPageLayout>
  );
}
