import type { Metadata } from 'next';
import Link from 'next/link';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'Instagram Analytics Integration Status',
  description:
    'Current status of Instagram support on TRENDVEX. Instagram is currently paused while YouTube and X are active.',
  alternates: { canonical: 'https://trendvex.in/instagram-analytics' },
};

export default function InstagramAnalyticsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[
        { label: 'Home', href: '/' },
        { label: 'Instagram Analytics', href: '/instagram-analytics' },
      ]}
      badge="Integration Status"
      title="Instagram Analytics Integration Status"
      subtitle="Instagram support is temporarily paused for this release while we focus on YouTube and X."
    >
      <article className="liquid-glass glass-glow-widget p-6 sm:p-8 space-y-4">
        <h2 className="text-lg font-bold text-[#14122B]">Why Instagram Shows as Paused</h2>
        <p className="text-sm text-[#5B5675] leading-relaxed">
          TRENDVEX only enables channels that return real, reliable results. Instagram support is paused right now while YouTube and X remain live and ready to use.
        </p>
        <p className="text-sm text-[#5B5675] leading-relaxed">
          In the meantime, you can use full analytics on{' '}
          <Link href="/youtube-analytics" className="text-[#4F5BD5] font-semibold hover:underline">YouTube</Link>{' '}
          and{' '}
          <Link href="/x-analytics" className="text-[#4F5BD5] font-semibold hover:underline">X</Link>, or contact our team if you need updates on future Instagram rollout.
        </p>
      </article>
    </SeoPageLayout>
  );
}
