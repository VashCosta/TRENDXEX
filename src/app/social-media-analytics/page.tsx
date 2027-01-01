import type { Metadata } from 'next';
import Link from 'next/link';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'Social Media Analytics Platform & Dashboard',
  description:
    'Analyze YouTube and X performance in one fast dashboard with engagement tracking, content comparisons, saved reports, and AI insights.',
  alternates: { canonical: 'https://trendvex.in/social-media-analytics' },
};

export default function SocialMediaAnalyticsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[
        { label: 'Home', href: '/' },
        { label: 'Social Media Analytics', href: '/social-media-analytics' },
      ]}
      badge="Platform Overview"
      title="One Social Media Analytics Dashboard. Honest Signals."
      subtitle="Move beyond scattered spreadsheets and opaque vanity scores. TRENDVEX brings channel performance, post copy intelligence, and saved reports into a single private workspace."
    >
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">Performance Diagnosis</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Compare videos and posts against median baselines rather than distorted averages to spot repeatable winners and unusual drops.
          </p>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">Per-User Privacy</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Every saved analysis, report, and workspace record is isolated behind server-side authentication and authorization.
          </p>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">Structured Reports</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Review structured intelligence summaries with clear data-source and limitation disclosures.
          </p>
        </article>
      </div>
      <div className="liquid-glass glass-glow-widget p-6 text-sm text-[#5B5675] leading-relaxed">
        Explore platform-specific capabilities for{' '}
        <Link href="/youtube-analytics" className="text-[#4F5BD5] font-semibold hover:underline">YouTube analytics</Link>,{' '}
        <Link href="/x-analytics" className="text-[#4F5BD5] font-semibold hover:underline">X analytics</Link>, and{' '}
        <Link href="/instagram-analytics" className="text-[#4F5BD5] font-semibold hover:underline">Instagram integration status</Link>.
      </div>
    </SeoPageLayout>
  );
}
