import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'Terms of Service',
  description:
    'Terms governing the use of TRENDVEX social media analytics, YouTube and X content intelligence tools, and user accounts.',
  alternates: { canonical: 'https://trendvex.in/terms' },
};

export default function TermsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'Terms of Service', href: '/terms' }]}
      badge="Legal"
      title="Terms of Service"
      subtitle="Guidelines and responsibilities for using TRENDVEX."
    >
      <div className="liquid-glass p-6 sm:p-8 space-y-4 text-sm text-[#5B5675] leading-relaxed">
        <p>
          TRENDVEX provides social media analytics, public metadata analysis, and AI-assisted content recommendations for YouTube and X. You are responsible for keeping your account credentials confidential and complying with each social platform&apos;s terms of service.
        </p>
        <p>
          TRENDVEX does not guarantee follower growth, impressions, reach, or engagement outcomes. Metrics unavailable through current API permissions or user-supplied imports are labelled transparently as unavailable.
        </p>
      </div>
    </SeoPageLayout>
  );
}
