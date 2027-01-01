import Link from 'next/link';
import { ArrowRight, ChevronRight } from 'lucide-react';

export interface BreadcrumbItem {
  label: string;
  href: string;
}

interface SeoPageLayoutProps {
  breadcrumbs: BreadcrumbItem[];
  badge: string;
  title: string;
  subtitle: string;
  children: React.ReactNode;
  jsonLd?: Record<string, unknown>;
}

const PUBLIC_NAV = [
  { label: 'Home', href: '/' },
  { label: 'About', href: '/about' },
  { label: 'Services', href: '/services' },
  { label: 'YouTube', href: '/youtube-analytics' },
  { label: 'X', href: '/x-analytics' },
  { label: 'Resources', href: '/resources' },
  { label: 'Contact', href: '/contact' },
];

export function SeoPageLayout({
  breadcrumbs,
  badge,
  title,
  subtitle,
  children,
  jsonLd,
}: SeoPageLayoutProps) {
  const breadcrumbSchema = {
    '@context': 'https://schema.org',
    '@type': 'BreadcrumbList',
    itemListElement: breadcrumbs.map((b, idx) => ({
      '@type': 'ListItem',
      position: idx + 1,
      name: b.label,
      item: `https://trendvex.in${b.href === '/' ? '' : b.href}`,
    })),
  };

  return (
    <div className="min-h-screen dash-shell relative overflow-x-hidden">
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(breadcrumbSchema) }}
      />
      {jsonLd && (
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
        />
      )}

      {/* Ambient Instagram HDR Orbs */}
      <div className="pointer-events-none fixed inset-0 overflow-hidden z-0" aria-hidden="true">
        <div className="absolute -top-24 left-1/5 w-[440px] h-[440px] rounded-full bg-[#4F5BD5]/15 blur-[130px]" />
        <div className="absolute top-1/4 -right-20 w-[420px] h-[420px] rounded-full bg-[#D62976]/13 blur-[130px]" />
        <div className="absolute -bottom-24 left-1/3 w-[400px] h-[400px] rounded-full bg-[#FA7E1E]/11 blur-[120px]" />
      </div>

      {/* Floating Frosted White Glass Header */}
      <header className="sticky top-0 z-40 px-4 sm:px-6 pt-3">
        <div className="max-w-6xl mx-auto rounded-full bg-white/76 backdrop-blur-2xl border border-white/95 shadow-[0_12px_36px_-14px_rgba(79,91,213,0.22)] h-16 px-5 flex items-center justify-between gap-4">
          <Link href="/" className="flex items-center gap-2.5 shrink-0">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src="/images/trendvex-icon.png"
              alt="TRENDVEX"
              className="w-8 h-auto object-contain"
            />
            <span className="text-sm font-extrabold tracking-[0.14em] text-[#14122B]">
              TREND<span className="ig-gradient-text">VEX</span>
            </span>
          </Link>

          <nav className="hidden md:flex items-center gap-1 text-xs font-medium text-[#5B5675]" aria-label="Public navigation">
            {PUBLIC_NAV.map((n) => (
              <Link
                key={n.href}
                href={n.href}
                className="px-3 py-1.5 rounded-full hover:text-[#14122B] hover:bg-[#4F5BD5]/8 transition"
              >
                {n.label}
              </Link>
            ))}
          </nav>

          <Link
            href="/#analyse-workspace"
            className="liquid-glass-btn-primary px-4 py-2 rounded-full text-xs font-semibold shrink-0 inline-flex items-center gap-1.5"
          >
            <span>Analyse your Content</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>
      </header>

      <main className="relative z-10 max-w-5xl mx-auto px-5 sm:px-8 pt-10 pb-20 space-y-10">
        {/* Breadcrumbs */}
        <nav aria-label="Breadcrumb" className="flex flex-wrap items-center gap-1.5 text-xs text-[#6E6787]">
          {breadcrumbs.map((b, i) => (
            <span key={b.href} className="inline-flex items-center gap-1.5">
              {i > 0 && <ChevronRight className="w-3.5 h-3.5 text-[#9B94B3]" />}
              {i === breadcrumbs.length - 1 ? (
                <span className="text-[#14122B] font-medium">{b.label}</span>
              ) : (
                <Link href={b.href} className="hover:text-[#4F5BD5] transition">
                  {b.label}
                </Link>
              )}
            </span>
          ))}
        </nav>

        {/* Hero Heading */}
        <section className="space-y-4">
          <span className="inline-flex items-center gap-2 px-3.5 py-1 rounded-full bg-white/80 border border-[#962FBF]/20 text-[11px] font-semibold uppercase tracking-wider text-[#962FBF]">
            {badge}
          </span>
          <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-[#14122B] leading-[1.08]">
            {title}
          </h1>
          <p className="text-base sm:text-lg text-[#5B5675] max-w-3xl leading-relaxed">
            {subtitle}
          </p>
        </section>

        {children}

        {/* Conversion CTA */}
        <section className="liquid-glass glass-glow-widget p-7 sm:p-9 flex flex-col sm:flex-row sm:items-center justify-between gap-5">
          <div className="space-y-1.5 max-w-xl">
            <h2 className="text-xl font-bold text-[#14122B]">
              Ready to explore your own social data?
            </h2>
            <p className="text-sm text-[#5B5675]">
              Create a free TRENDVEX account to analyze YouTube channels, videos, and X content with transparent metrics and honest data-access labels.
            </p>
          </div>
          <div className="flex flex-wrap gap-3 shrink-0">
            <Link
              href="/contact"
              className="px-5 py-2.5 rounded-full bg-white border border-[#DFD5F5] text-xs font-semibold text-[#14122B] hover:border-[#962FBF]/40 transition"
            >
              Contact Team
            </Link>
            <Link
              href="/"
              className="liquid-glass-btn-primary px-5 py-2.5 rounded-full text-xs font-semibold inline-flex items-center gap-1.5"
            >
              Open TRENDVEX <ArrowRight className="w-3.5 h-3.5" />
            </Link>
          </div>
        </section>
      </main>

      <footer className="relative z-10 border-t border-[#E5DDF5] bg-white/70 backdrop-blur-xl px-5 sm:px-8 py-10">
        <div className="max-w-5xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-[#6E6787]">
          <div className="font-bold tracking-wider text-[#14122B]">
            TREND<span className="ig-gradient-text">VEX</span> &middot; trendvex.in
          </div>
          <div className="flex flex-wrap items-center justify-center gap-4">
            <Link href="/about" className="hover:text-[#4F5BD5]">About</Link>
            <Link href="/services" className="hover:text-[#4F5BD5]">Services</Link>
            <Link href="/social-media-analytics" className="hover:text-[#4F5BD5]">Social Analytics</Link>
            <Link href="/resources" className="hover:text-[#4F5BD5]">Resources</Link>
            <Link href="/contact" className="hover:text-[#4F5BD5]">Contact</Link>
            <Link href="/privacy-policy" className="hover:text-[#4F5BD5]">Privacy Policy</Link>
            <Link href="/terms" className="hover:text-[#4F5BD5]">Terms</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
