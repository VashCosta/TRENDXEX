import type { Metadata } from 'next';
import Link from 'next/link';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';
import { TRENDVEX_SERVICES } from '@/components/landing/servicesData';

export const metadata: Metadata = {
  title: 'YouTube, X & AI Analytics Services',
  description:
    'Explore TRENDVEX services: social media performance analysis, YouTube channel insights, X content intelligence, competitor audits, and AI content strategy.',
  alternates: { canonical: 'https://trendvex.in/services' },
};

export default function ServicesPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'Services', href: '/services' }]}
      badge="Services"
      title="Social Media Intelligence Services"
      subtitle="Structured analytics, content diagnostics, and evidence-backed strategy tailored for creators, personal brands, and digital teams."
    >
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
        {TRENDVEX_SERVICES.map((srv) => (
          <article key={srv.id} className="liquid-glass glass-glow-widget p-6 flex flex-col justify-between gap-4">
            <div className="space-y-2.5">
              <span className="text-[11px] font-mono font-semibold text-[#962FBF]">
                SERVICE {srv.number} &middot; {srv.supportedPlatforms}
              </span>
              <h2 className="text-base font-bold text-[#14122B]">{srv.title}</h2>
              <p className="text-xs text-[#5B5675] leading-relaxed">{srv.explanation}</p>
            </div>
            <Link href="/contact" className="text-xs font-semibold text-[#4F5BD5] hover:underline">
              Enquire about this service &rarr;
            </Link>
          </article>
        ))}
      </div>
    </SeoPageLayout>
  );
}
