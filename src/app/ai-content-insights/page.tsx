import type { Metadata } from 'next';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'AI Content Insights & Social Strategy',
  description:
    'Discover how TRENDVEX combines deterministic analytics calculations with intelligent content reasoning to produce verifiable growth recommendations.',
  alternates: { canonical: 'https://trendvex.in/ai-content-insights' },
};

export default function AiContentInsightsPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[
        { label: 'Home', href: '/' },
        { label: 'AI Content Insights', href: '/ai-content-insights' },
      ]}
      badge="AI Intelligence"
      title="AI Content Insights Grounded in Verified Data"
      subtitle="TRENDVEX pairs structured statistical calculations with intelligent content analysis so every recommendation stays tied to real observations."
    >
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">Hook &amp; Structure Audits</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Evaluate opening clarity, calls-to-action, questions, mentions, and hashtags directly from actual post wording.
          </p>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">AI-Classified Sentiment</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Group content themes into 8 clear communication categories — always labelled as AI-classified rather than official platform telemetry.
          </p>
        </article>
        <article className="liquid-glass glass-glow-widget p-6 space-y-2">
          <h2 className="text-base font-bold text-[#14122B]">Validation Guardrails</h2>
          <p className="text-xs text-[#5B5675] leading-relaxed">
            Unsupported trend claims, fake metrics, and unverified causal assertions are filtered out before insights reach your workspace.
          </p>
        </article>
      </div>
    </SeoPageLayout>
  );
}
