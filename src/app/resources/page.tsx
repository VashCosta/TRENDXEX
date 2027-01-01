import type { Metadata } from 'next';
import Link from 'next/link';
import { SeoPageLayout } from '@/components/seo/SeoPageLayout';

export const metadata: Metadata = {
  title: 'Social Media Analytics Guides & Resources',
  description:
    'Practical guides on analyzing YouTube and X performance, understanding engagement metrics, hashtag research, AI content strategy, and competitor audits.',
  alternates: { canonical: 'https://trendvex.in/resources' },
};

const GUIDES = [
  {
    title: 'How to Analyse Social Media Performance Without Vanity Metrics',
    summary:
      'Use median views, consistent measurement windows, and honest sample-size checks so one viral outlier does not distort your weekly content plan.',
    href: '/social-media-analytics',
    linkText: 'Explore Social Analytics',
  },
  {
    title: 'Understanding Social Media Engagement Metrics',
    summary:
      'Why engagement rate denominators matter, how likes, replies, reposts, and comments differ across YouTube and X, and why missing fields must stay N/A instead of zero.',
    href: '/ai-content-insights',
    linkText: 'See AI Insight Guardrails',
  },
  {
    title: 'YouTube Channel Performance Analysis Guide',
    summary:
      'Separate public channel stats (views, likes, comments, subscribers) from private creator studio analytics (retention, CTR, traffic sources).',
    href: '/youtube-analytics',
    linkText: 'Read YouTube Overview',
  },
  {
    title: 'X Content & Hashtag Research Workflow',
    summary:
      'Audit hooks, CTAs, and co-occurring hashtags from public metadata or CSV exports without claiming a tag is globally trending unless external evidence confirms it.',
    href: '/x-analytics',
    linkText: 'Read X Overview',
  },
  {
    title: 'Instagram Content Analytics: Permissions & API Status',
    summary:
      'Understand the permissions required for Instagram analytics and why TRENDVEX keeps Instagram paused until enabled.',
    href: '/instagram-analytics',
    linkText: 'Check Instagram Status',
  },
  {
    title: 'AI-Powered Content Strategy & Controlled Experiments',
    summary:
      'Turn content observations into testable 7-day hypotheses with a single variable changed at a time and clear success metrics.',
    href: '/services',
    linkText: 'View TRENDVEX Services',
  },
];

const ARTICLE_SCHEMA = {
  '@context': 'https://schema.org',
  '@type': 'CollectionPage',
  name: 'TRENDVEX Social Media Analytics Resources',
  url: 'https://trendvex.in/resources',
  description: 'Practical educational guides on social media performance analysis, YouTube, X, and AI content strategy.',
};

export default function ResourcesPage() {
  return (
    <SeoPageLayout
      breadcrumbs={[{ label: 'Home', href: '/' }, { label: 'Resources', href: '/resources' }]}
      badge="Learning Hub"
      title="Practical Social Media Analytics Guides"
      subtitle="Clear, evidence-focused guides designed to help creators and marketing teams read metrics accurately and plan smarter content tests."
      jsonLd={ARTICLE_SCHEMA}
    >
      <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
        {GUIDES.map((g) => (
          <article key={g.title} className="liquid-glass glass-glow-widget p-6 flex flex-col justify-between gap-4">
            <div className="space-y-2">
              <h2 className="text-base font-bold text-[#14122B] leading-snug">{g.title}</h2>
              <p className="text-xs sm:text-sm text-[#5B5675] leading-relaxed">{g.summary}</p>
            </div>
            <Link href={g.href} className="text-xs font-semibold text-[#4F5BD5] hover:underline">
              {g.linkText} &rarr;
            </Link>
          </article>
        ))}
      </div>
    </SeoPageLayout>
  );
}
