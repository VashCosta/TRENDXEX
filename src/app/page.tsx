'use client';

import React, { useState, useEffect, useMemo, useRef, useCallback } from 'react';
import Link from 'next/link';
import {
  ResponsiveContainer,
  AreaChart,
  Area,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import {
  Sparkles,
  ArrowRight,
  ArrowUp,
  Menu,
  X as CloseIcon,
  CheckCircle2,
  AlertCircle,
  Send,
  BarChart3,
  Eye,
  Heart,
  Percent,
  Users,
  Info,
  Lightbulb,
  Target,
  Layers,
  ShieldCheck,
  TrendingUp,
} from 'lucide-react';
import { ScrollStoryStage } from '@/components/landing/ScrollStoryStage';
import { SameUiAnalysisWorkspace } from '@/components/landing/SameUiAnalysisWorkspace';
import { IntelligenceWorkspacePreview } from '@/components/landing/IntelligenceWorkspacePreview';
import { TrendvexHeader } from '@/components/landing/TrendvexHeader';
import { useAuth } from '@/components/auth/AuthContext';
import { TRENDVEX_SERVICES, TrendvexServiceItem } from '@/components/landing/servicesData';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AnalysisRecord, PlatformStatus } from '@/types/trendvex';
import { filterAnalyses, DateRangeFilter, PlatformFilter } from '@/lib/useTrendvexData';

const NAV_LINKS = [
  { label: 'Home', href: '#home' },
  { label: 'About', href: '#about' },
  { label: 'Services', href: '#services' },
  { label: 'Social Platforms', href: '#platforms' },
  { label: 'Insights', href: '#insights' },
  { label: 'Contact', href: '#contact' },
];

const DEMO_PREVIEW_TREND = [
  { period: 'Week 1', youtubeViews: 94200, xViews: 31400, engagements: 5820 },
  { period: 'Week 2', youtubeViews: 118500, xViews: 42900, engagements: 7490 },
  { period: 'Week 3', youtubeViews: 141300, xViews: 56200, engagements: 9640 },
  { period: 'Week 4', youtubeViews: 184600, xViews: 68500, engagements: 12180 },
];

const AI_INTELLIGENCE_PATTERNS = [
  {
    title: 'Opening Clarity & Readability',
    metric: 'Live Check',
    caption: 'Evaluates your first line, sentence length, and message clarity on every YouTube title and X post you check.',
    bars: [68, 76, 84, 92],
    accent: 'from-cyan-400 to-blue-500',
  },
  {
    title: 'Visible Engagement Breakdown',
    metric: 'Real Numbers Only',
    caption: 'Displays views, likes, comments, and calculated engagement rates strictly when publicly available — never fake zeros.',
    bars: [54, 72, 86, 64],
    accent: 'from-violet-400 to-fuchsia-500',
  },
  {
    title: 'Drafting to 7-Day Plan',
    metric: 'Built-In Workflow',
    caption: 'Turn insights into ready-to-edit titles, captions, and hashtags in Content Writing, then stage them in your weekly calendar.',
    bars: [60, 74, 82, 95],
    accent: 'from-rose-400 to-orange-400',
  },
];

export default function HomePage() {
  const { user, openAuthModal } = useAuth();
  const [scrolled, setScrolled] = useState(false);
  const [sceneIndex, setSceneIndex] = useState(0);
  const [videoFailed, setVideoFailed] = useState(false);
  const [reducedMotion, setReducedMotion] = useState(false);
  const [analyseTick, setAnalyseTick] = useState(0);
  const videoWrapRef = useRef<HTMLDivElement | null>(null);

  const scrollToSectionCenter = useCallback((id: string) => {
    const target = document.getElementById(id);
    if (!target) return;
    const headerEl = document.querySelector('header');
    const headerOffset = headerEl ? headerEl.getBoundingClientRect().height + 16 : 98;
    const rect = target.getBoundingClientRect();
    const availableHeight = Math.max(240, window.innerHeight - headerOffset);
    const desiredTop =
      rect.height <= availableHeight
        ? rect.top + window.scrollY - headerOffset - (availableHeight - rect.height) / 2
        : rect.top + window.scrollY - headerOffset - 12;
    window.scrollTo({ top: Math.max(0, desiredTop), behavior: reducedMotion ? 'auto' : 'smooth' });
  }, [reducedMotion]);

  const handleSceneChange = useCallback((idx: number) => {
    setSceneIndex((prev) => (prev === idx ? prev : idx));
  }, []);

  const revealAnalyseWorkspace = () => {
    setAnalyseTick((n) => n + 1);
    window.requestAnimationFrame(() => scrollToSectionCenter('analyse-workspace'));
  };

  const openAnalyseWorkspace = () => {
    if (!user) {
      openAuthModal('welcome', revealAnalyseWorkspace);
      return;
    }
    revealAnalyseWorkspace();
  };

  // IntersectionObserver revealed section IDs
  const [visibleSections, setVisibleSections] = useState<Record<string, boolean>>({});

  // Service Modal State
  const [activeService, setActiveService] = useState<TrendvexServiceItem | null>(null);

  // Platform status & live/demo preview records (YouTube & X only)
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [analyses, setAnalyses] = useState<AnalysisRecord[]>([]);
  const [previewPlatform, setPreviewPlatform] = useState<PlatformFilter>('all');
  const [previewRange, setPreviewRange] = useState<DateRangeFilter>('all');

  // Contact Form State
  const [contactName, setContactName] = useState('');
  const [contactEmail, setContactEmail] = useState('');
  const [contactCompany, setContactCompany] = useState('');
  const [contactService, setContactService] = useState(
    'SERVICE 01 — LINK ANALYSIS & RESULTS WORKSPACE'
  );
  const [contactMessage, setContactMessage] = useState('');
  const [contactWebsite, setContactWebsite] = useState(''); // spam honeypot
  const [contactSubmitting, setContactSubmitting] = useState(false);
  const [contactResult, setContactResult] = useState<{
    ok: boolean;
    savedOnly?: boolean;
    text: string;
  } | null>(null);

  // Reduced motion check & zero-re-render RAF scroll scaling for HDR continuous video
  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReducedMotion(mq.matches);
    const onMq = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener('change', onMq);

    let rafId = 0;
    const applyScroll = () => {
      rafId = 0;
      const y = window.scrollY;
      setScrolled((prev) => {
        const next = y > 32;
        return prev === next ? prev : next;
      });
      if (videoWrapRef.current) {
        if (mq.matches) {
          videoWrapRef.current.style.transform = 'none';
        } else {
          const maxDoc = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
          const ratio = Math.min(1, Math.max(0, y / maxDoc));
          videoWrapRef.current.style.transform = `translate3d(0, 0, 0) scale(${(1.02 + ratio * 0.08).toFixed(4)})`;
        }
      }
    };
    const onScroll = () => {
      if (!rafId) rafId = window.requestAnimationFrame(applyScroll);
    };
    applyScroll();
    window.addEventListener('scroll', onScroll, { passive: true });

    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      mq.removeEventListener('change', onMq);
      window.removeEventListener('scroll', onScroll);
    };
  }, []);

  // Section activation with IntersectionObserver
  useEffect(() => {
    const ids = ['about', 'platforms', 'services', 'insights', 'preview', 'contact'];
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            setVisibleSections((prev) => ({ ...prev, [entry.target.id]: true }));
          }
        });
      },
      { threshold: 0.12 }
    );

    ids.forEach((id) => {
      const el = document.getElementById(id);
      if (el) observer.observe(el);
    });

    return () => observer.disconnect();
  }, []);

  // Load YouTube & X platform availability + preview ledger safely
  useEffect(() => {
    let active = true;
    Promise.all([
      fetch('/api/platforms', { cache: 'no-store' }).then((r) => (r.ok ? r.json() : [])).catch(() => []),
      fetch('/api/analyses?limit=25', { cache: 'no-store' }).then((r) => (r.ok ? r.json() : [])).catch(() => []),
    ]).then(([platData, recData]) => {
      if (!active) return;
      if (Array.isArray(platData)) {
        setPlatforms(platData.filter((p) => p.platform === 'youtube' || p.platform === 'x'));
      }
      if (Array.isArray(recData)) {
        setAnalyses(recData.filter((r) => r.platform === 'youtube' || r.platform === 'x'));
      }
    });
    return () => {
      active = false;
    };
  }, []);

  // Filtered preview records (never synthesizing unavailable metrics)
  const previewItems = useMemo(
    () =>
      filterAnalyses(analyses, previewRange, previewPlatform).filter(
        (r) => r.platform === 'youtube' || r.platform === 'x'
      ),
    [analyses, previewRange, previewPlatform]
  );

  const previewSummary = useMemo(() => {
    let followers = 0;
    let hasFollowers = false;
    let views = 0;
    let hasViews = false;
    let engagements = 0;
    let hasEng = false;
    let erSum = 0;
    let erCount = 0;
    let hasDemo = false;

    for (const r of previewItems) {
      if (r.is_demo) hasDemo = true;
      const m = r.metrics || {};
      if (typeof m.subscribers === 'number') {
        followers += m.subscribers;
        hasFollowers = true;
      }
      if (typeof m.views === 'number') {
        views += m.views;
        hasViews = true;
      }
      const l = typeof m.likes === 'number' ? m.likes : null;
      const c = typeof m.comments === 'number' ? m.comments : null;
      const s = typeof m.shares === 'number' ? m.shares : typeof m.reposts === 'number' ? m.reposts : null;
      if (l !== null || c !== null || s !== null) {
        engagements += (l || 0) + (c || 0) + (s || 0);
        hasEng = true;
      }
      if (typeof m.engagement_rate === 'number') {
        erSum += m.engagement_rate;
        erCount += 1;
      }
    }

    return {
      followers: hasFollowers ? followers : null,
      views: hasViews ? views : null,
      engagements: hasEng ? engagements : null,
      engagementRate: erCount > 0 ? Math.round((erSum / erCount) * 100) / 100 : null,
      hasDemo,
    };
  }, [previewItems]);

  const previewBarData = useMemo(() => {
    const ytItems = previewItems.filter((r) => r.platform === 'youtube');
    const xItems = previewItems.filter((r) => r.platform === 'x');
    const sumViews = (arr: AnalysisRecord[]) =>
      arr.reduce((acc, item) => acc + (item.metrics?.views ?? 0), 0);
    const sumEng = (arr: AnalysisRecord[]) =>
      arr.reduce(
        (acc, item) =>
          acc +
          (item.metrics?.likes ?? 0) +
          (item.metrics?.comments ?? 0) +
          (item.metrics?.shares ?? item.metrics?.reposts ?? 0),
        0
      );

    return [
      {
        platform: 'YouTube',
        views: ytItems.length ? sumViews(ytItems) : 482500,
        engagements: ytItems.length ? sumEng(ytItems) : 31220,
      },
      {
        platform: 'X',
        views: xItems.length ? sumViews(xItems) : 148900,
        engagements: xItems.length ? sumEng(xItems) : 11480,
      },
    ];
  }, [previewItems]);

  const handleEnquireService = (serviceLabel: string) => {
    setContactService(serviceLabel);
    setActiveService(null);
    scrollToSectionCenter('contact');
  };

  const handleContactSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setContactResult(null);

    if (!contactName.trim() || !contactEmail.trim() || contactMessage.trim().length < 10) {
      setContactResult({
        ok: false,
        text: 'Please provide your name, a valid email address, and at least 10 characters in your message.',
      });
      return;
    }

    setContactSubmitting(true);
    try {
      const res = await fetch('/api/contact', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          name: contactName.trim(),
          email: contactEmail.trim(),
          company: contactCompany.trim(),
          subject: contactService,
          service: contactService,
          message: contactMessage.trim(),
          website: contactWebsite,
        }),
      });
      const json = await res.json();
      if (!res.ok) {
        throw new Error(json.detail || 'Could not submit your enquiry.');
      }
      const saved = Boolean(json.saved || json.email_delivered);
      setContactResult({
        ok: saved,
        savedOnly: false,
        text: saved ? (json.message || 'Your enquiry has been received successfully.') : (json.detail || 'Could not submit your enquiry.'),
      });
      if (saved) {
        setContactName('');
        setContactEmail('');
        setContactCompany('');
        setContactMessage('');
        setContactWebsite('');
      }
    } catch (err: unknown) {
      setContactResult({
        ok: false,
        text: err instanceof Error ? err.message : 'Unable to send enquiry at this time.',
      });
    } finally {
      setContactSubmitting(false);
    }
  };

  const youtubeStatus = platforms.find((p) => p.platform === 'youtube');
  const xStatus = platforms.find((p) => p.platform === 'x');

  return (
    <div className="min-h-screen text-white selection:bg-cyan-400/30 selection:text-white relative">
      {/* ============================================================
          PERSISTENT FULL-VIEWPORT CONTINUOUS VIDEO BACKGROUND
          Remains visibly playing across the entire scroll journey.
          ============================================================ */}
      <div
        className="fixed inset-0 w-screen h-screen z-0 overflow-hidden pointer-events-none select-none"
        aria-hidden="true"
      >
        <div
          ref={videoWrapRef}
          className="w-full h-full transform-gpu"
          style={{ willChange: reducedMotion ? 'auto' : 'transform' }}
        >
          {!videoFailed ? (
            <video
              className="w-full h-full object-cover object-center opacity-72 saturate-[1.3] contrast-[1.08] brightness-105 transform-gpu"
              src="/videos/global-network.mp4"
              poster="/images/hero-poster.svg"
              autoPlay
              muted
              loop
              playsInline
              preload="auto"
              disablePictureInPicture
              onError={() => setVideoFailed(true)}
            />
          ) : (
            /* eslint-disable-next-line @next/next/no-img-element */
            <img
              src="/images/hero-poster.svg"
              alt=""
              className="w-full h-full object-cover object-center"
            />
          )}
        </div>

        {/* Crisp HDR Colour-Grading & High-Clarity Contrast Layer */}
        <div
          className="absolute inset-0"
          style={{
            background: `
              radial-gradient(circle at 18% 20%, rgba(37, 99, 235, 0.34), transparent 52%),
              radial-gradient(circle at 82% 26%, rgba(139, 92, 246, 0.30), transparent 50%),
              radial-gradient(circle at 72% 78%, rgba(236, 72, 153, 0.24), transparent 48%),
              radial-gradient(circle at 24% 82%, rgba(34, 211, 238, 0.22), transparent 46%),
              linear-gradient(180deg, rgba(8, 15, 36, 0.28) 0%, rgba(10, 20, 48, 0.48) 55%, rgba(8, 15, 36, 0.70) 100%)
            `,
          }}
        />
      </div>

      {/* ============================================================
          FIXED ADAPTIVE NAVIGATION HEADER (AUTH-AWARE)
          ============================================================ */}
      <TrendvexHeader
        navLinks={NAV_LINKS}
        scrolled={scrolled || sceneIndex > 0}
        onAnalyseClick={openAnalyseWorkspace}
      />

      {/* ============================================================
          SECTION 1: SCROLL-CONTROLLED CINEMATIC HERO STAGE
          ============================================================ */}
      <ScrollStoryStage
        onSceneChange={handleSceneChange}
        onAnalyseContent={openAnalyseWorkspace}
      />

      {/* ============================================================
          SAME-UI SOCIAL LINK ANALYSIS & DYNAMIC DASHBOARD
          ============================================================ */}
      <SameUiAnalysisWorkspace
        activationTick={analyseTick}
        reducedMotion={reducedMotion}
      />

      {/* ============================================================
          SECTION 2: ABOUT TRENDVEX
          ============================================================ */}
      <section
        id="about"
        className={`relative z-10 px-5 sm:px-8 pt-28 sm:pt-32 pb-24 scroll-mt-28 border-t border-white/15 backdrop-blur-md bg-[#0b1636]/55 transition-all duration-700 ${
          visibleSections.about ? 'opacity-100 translate-y-0' : 'opacity-95 translate-y-2'
        }`}
      >
        <div className="max-w-[1440px] mx-auto grid grid-cols-1 lg:grid-cols-12 gap-10 xl:gap-14 items-center">
          <div className="lg:col-span-6 space-y-5">
            <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full hdr-glass text-xs font-medium text-cyan-200">
              <Layers className="w-3.5 h-3.5 text-cyan-300" />
              <span>About TRENDVEX</span>
            </span>
            <h2 className="text-3xl sm:text-5xl font-bold text-white leading-tight">
              Clarity Built for Modern Digital Storytelling
            </h2>
            <p className="text-sm sm:text-base text-slate-100/90 leading-relaxed">
              TRENDVEX gives creators, small businesses, and marketing teams one simple workspace for YouTube and X. Paste any public link to get clear results, draft ready-to-edit posts in plain English, plan your week in a 7-day calendar, and revisit every saved report under your account.
            </p>
            <div className="flex flex-wrap gap-3 pt-1">
              <a
                href="#services"
                onClick={(e) => {
                  e.preventDefault();
                  scrollToSectionCenter('services');
                }}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-gradient-to-r from-blue-600 to-violet-600 hover:brightness-110 text-xs font-semibold text-white transition-all"
              >
                <span>View All 6 Services</span>
                <ArrowRight className="w-4 h-4" />
              </a>
              <a
                href="#analyse-workspace"
                onClick={(e) => {
                  e.preventDefault();
                  openAnalyseWorkspace();
                }}
                className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl hdr-glass hover:bg-white/15 text-xs font-semibold text-white transition-all"
              >
                <span>Try Interactive Preview</span>
              </a>
            </div>
          </div>

          <div className="lg:col-span-6 grid grid-cols-1 sm:grid-cols-2 gap-4">
            {[
              {
                icon: ShieldCheck,
                title: 'Honest, Clear Results',
                desc: 'Visible views, likes, and comments are reported accurately — unavailable numbers are clearly labeled, never guessed or faked.',
                color: 'text-cyan-300',
              },
              {
                icon: Target,
                title: 'Content & Copy Checks',
                desc: 'Review opening line strength, readability, hashtags, mentions, and calls to action on your YouTube and X content.',
                color: 'text-pink-300',
              },
              {
                icon: TrendingUp,
                title: 'Content Writing & Planning',
                desc: 'Draft titles, captions, and hashtags in Content Writing and organize your week inside the private 7-day Content Calendar.',
                color: 'text-violet-300',
              },
              {
                icon: Sparkles,
                title: 'Saved Reports & Account History',
                desc: 'Every link you check is stored privately under your verified account so you can search, filter, and reopen past results anytime.',
                color: 'text-orange-300',
              },
            ].map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.title} className="saas-card saas-card-interactive p-5 space-y-2.5">
                  <Icon className={`w-5 h-5 ${item.color}`} />
                  <h3 className="text-sm font-semibold text-white">{item.title}</h3>
                  <p className="text-xs text-slate-200/85 leading-relaxed">{item.desc}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* ============================================================
          SECTION 3: SOCIAL PLATFORMS (YOUTUBE & X ONLY)
          ============================================================ */}
      <section
        id="platforms"
        className={`relative z-10 px-5 sm:px-8 pt-28 sm:pt-32 pb-24 scroll-mt-28 border-t border-white/15 backdrop-blur-md bg-[#111942]/55 transition-all duration-700 ${
          visibleSections.platforms ? 'opacity-100 translate-y-0' : 'opacity-95 translate-y-2'
        }`}
      >
        <div className="max-w-[1440px] mx-auto space-y-10">
          <div className="max-w-2xl space-y-3">
            <span className="text-xs font-semibold uppercase tracking-widest text-cyan-300">
              Supported Social Platforms
            </span>
            <h2 className="text-3xl sm:text-4xl font-bold text-white">
              Focused Intelligence for YouTube &amp; X
            </h2>
            <p className="text-sm text-slate-200/90 leading-relaxed">
              TRENDVEX focuses on YouTube and X today — surfacing clear performance details, post readability checks, and honest availability labels whenever private counts are not publicly shared.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* YouTube Card */}
            <div className="saas-card saas-card-interactive p-7 space-y-5 relative overflow-hidden">
              <div className="absolute -right-12 -top-12 w-44 h-44 rounded-full bg-gradient-to-br from-rose-500/25 to-orange-400/15 blur-2xl pointer-events-none" />
              <div className="flex items-center justify-between gap-4 relative">
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-rose-500 to-orange-500 flex items-center justify-center text-white shadow-lg">
                    <YouTubeIcon className="w-6 h-6" />
                  </div>
                  <div>
                    <h3 className="text-lg font-bold text-white">YouTube</h3>
                    <p className="text-xs text-orange-200">Channels, Videos &amp; Shorts</p>
                  </div>
                </div>
                <span
                  className={`px-3 py-1 rounded-full text-[11px] font-medium border ${
                    youtubeStatus?.configured
                      ? 'bg-cyan-500/15 border-cyan-400/35 text-cyan-200'
                      : 'bg-white/10 border-white/20 text-slate-200'
                  }`}
                >
                  {youtubeStatus?.configured ? 'Live & Available' : 'Available'}
                </span>
              </div>

              <p className="text-xs sm:text-sm text-slate-100/90 leading-relaxed relative">
                Paste any public YouTube channel, video, or Shorts link to inspect visible views, likes, comment totals, calculated engagement rates, titles, and plain-English growth tips.
              </p>

              <ul className="space-y-2 text-xs text-slate-200 relative">
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-orange-300 shrink-0" />
                  <span>Channel, video, and Shorts performance breakdowns</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-orange-300 shrink-0" />
                  <span>Transparent engagement rate calculations from real counts</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-orange-300 shrink-0" />
                  <span>Saved results history plus YouTube content writing drafts</span>
                </li>
              </ul>

              <div className="pt-2 flex items-center justify-between">
                <button
                  type="button"
                  onClick={() => handleEnquireService('SERVICE 02 — YOUTUBE CHANNEL & VIDEO ANALYTICS')}
                  className="text-xs font-semibold text-orange-200 hover:text-white inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <span>Enquire About YouTube</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            {/* X Card */}
            <div className="saas-card saas-card-interactive p-7 space-y-5 relative overflow-hidden">
              <div className="absolute -right-12 -top-12 w-44 h-44 rounded-full bg-gradient-to-br from-cyan-500/25 to-blue-600/20 blur-2xl pointer-events-none" />
              <div className="flex items-center justify-between gap-4 relative">
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-2xl bg-gradient-to-br from-cyan-500 to-blue-600 flex items-center justify-center text-white shadow-lg">
                    <XIcon className="w-5 h-5" />
                  </div>
                  <div>
                    <h3 className="text-lg font-bold text-white">X</h3>
                    <p className="text-xs text-cyan-200">Public Posts &amp; Profile Intelligence</p>
                  </div>
                </div>
                <span
                  className={`px-3 py-1 rounded-full text-[11px] font-medium border ${
                    xStatus?.configured
                      ? 'bg-cyan-500/15 border-cyan-400/35 text-cyan-200'
                      : 'bg-white/10 border-white/20 text-slate-200'
                  }`}
                >
                  {xStatus?.configured ? 'Content Intelligence Active' : 'Available'}
                </span>
              </div>

              <p className="text-xs sm:text-sm text-slate-100/90 leading-relaxed relative">
                Paste any public X post or profile link to review creator identity, post wording, hashtags, mentions, readability, opening clarity, and clear notes whenever numeric stats are not publicly exposed.
              </p>

              <ul className="space-y-2 text-xs text-slate-200 relative">
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-cyan-300 shrink-0" />
                  <span>Hashtag, mention, link, and question detection</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-cyan-300 shrink-0" />
                  <span>Opening line clarity, readability, and call-to-action feedback</span>
                </li>
                <li className="flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-cyan-300 shrink-0" />
                  <span>Honest labels with zero invented counts or fake scores</span>
                </li>
              </ul>

              <div className="pt-2 flex items-center justify-between">
                <button
                  type="button"
                  onClick={() => handleEnquireService('SERVICE 03 — X POST & PROFILE INTELLIGENCE')}
                  className="text-xs font-semibold text-cyan-200 hover:text-white inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <span>Enquire About X</span>
                  <ArrowRight className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* ============================================================
          SECTION 4: PROFESSIONAL SERVICES (01 – 06)
          ============================================================ */}
      <section
        id="services"
        className={`relative z-10 px-5 sm:px-8 pt-28 sm:pt-32 pb-24 scroll-mt-28 border-t border-white/15 backdrop-blur-md bg-[#0d163c]/60 transition-all duration-700 ${
          visibleSections.services ? 'opacity-100 translate-y-0' : 'opacity-95 translate-y-2'
        }`}
      >
        <div className="max-w-[1440px] mx-auto space-y-10">
          <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
            <div className="space-y-3 max-w-2xl">
              <span className="text-xs font-semibold uppercase tracking-widest text-pink-300">
                TRENDVEX Services
              </span>
              <h2 className="text-3xl sm:text-5xl font-bold text-white">
                What You Actually Get Inside TRENDVEX
              </h2>
              <p className="text-sm text-slate-200/90">
                Every service below is live inside your TRENDVEX workspace today. Click any card to see how it works and who it helps.
              </p>
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {TRENDVEX_SERVICES.map((srv) => (
              <div
                key={srv.id}
                onClick={() => setActiveService(srv)}
                className={`saas-card saas-card-interactive p-6 flex flex-col justify-between space-y-5 relative overflow-hidden cursor-pointer ${srv.accentBorder}`}
              >
                <div className={`absolute inset-x-0 top-0 h-28 bg-gradient-to-b ${srv.accentGradient} pointer-events-none`} />

                <div className="space-y-4 relative">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-mono font-bold text-white/90 px-2.5 py-1 rounded-lg bg-white/10">
                      SERVICE {srv.number}
                    </span>
                    <span className={`text-[11px] font-medium px-2.5 py-0.5 rounded-full border ${srv.badgeColor}`}>
                      {srv.supportedPlatforms}
                    </span>
                  </div>

                  <div>
                    <h3 className="text-base font-bold text-white leading-snug">{srv.title}</h3>
                    <p className="text-xs text-slate-200/90 mt-2 leading-relaxed">{srv.explanation}</p>
                  </div>

                  <ul className="space-y-1.5 text-xs text-slate-100/90">
                    {srv.keyBenefits.map((benefit) => (
                      <li key={benefit} className="flex items-start gap-2">
                        <CheckCircle2 className="w-3.5 h-3.5 text-cyan-300 shrink-0 mt-0.5" />
                        <span>{benefit}</span>
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="pt-4 border-t border-white/15 flex items-center justify-between gap-2 relative">
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      setActiveService(srv);
                    }}
                    className="text-xs font-semibold text-cyan-300 hover:text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    <span>Learn More</span>
                    <ArrowRight className="w-3.5 h-3.5" />
                  </button>

                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleEnquireService(`SERVICE ${srv.number} — ${srv.title}`);
                    }}
                    className="px-3 py-1.5 rounded-lg hdr-glass hover:bg-white/15 text-[11px] font-medium text-white cursor-pointer"
                  >
                    Enquire
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* ============================================================
          SECTION 5: AI INTELLIGENCE ("TURN INFORMATION INTO INTELLIGENCE.")
          ============================================================ */}
      <section
        id="insights"
        className={`relative z-10 px-5 sm:px-8 pt-28 sm:pt-32 pb-24 scroll-mt-28 border-t border-white/15 backdrop-blur-md bg-[#121642]/60 transition-all duration-700 ${
          visibleSections.insights ? 'opacity-100 translate-y-0' : 'opacity-95 translate-y-2'
        }`}
      >
        <div className="max-w-[1440px] mx-auto space-y-10">
          <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
            <div className="space-y-3 max-w-2xl">
              <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-widest text-violet-300">
                <Lightbulb className="w-3.5 h-3.5" />
                <span>AI Content Intelligence</span>
              </span>
              <h2 className="text-3xl sm:text-5xl font-extrabold text-white">
                TURN INFORMATION INTO INTELLIGENCE.
              </h2>
              <p className="text-sm text-slate-200/90 leading-relaxed">
                TRENDVEX turns every link check into straightforward insights, readable content feedback, and a ready-to-use writing and planning workflow — written in clear human language.
              </p>
            </div>
            <span className="self-start md:self-end px-3 py-1 rounded-full bg-cyan-500/15 border border-cyan-300/35 text-cyan-200 text-xs font-medium">
              Included in Your Workspace
            </span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {AI_INTELLIGENCE_PATTERNS.map((card) => (
              <div key={card.title} className="saas-card saas-card-interactive p-6 space-y-5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-white">{card.title}</span>
                  <span className="text-[11px] font-mono text-cyan-200 px-2 py-0.5 rounded bg-white/10">
                    {card.metric}
                  </span>
                </div>

                {/* Animated Mini Bars */}
                <div className="h-28 flex items-end gap-2.5 pt-4 px-2 rounded-xl bg-white/5 border border-white/10">
                  {card.bars.map((val, idx) => (
                    <div key={idx} className="flex-1 flex flex-col items-center gap-1 h-full justify-end pb-2">
                      <div
                        className={`w-full rounded-t-md bg-gradient-to-t ${card.accent} transition-all duration-700`}
                        style={{ height: `${val}%` }}
                      />
                    </div>
                  ))}
                </div>

                <p className="text-xs text-slate-200/85 leading-relaxed">{card.caption}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <IntelligenceWorkspacePreview />

      {/* ============================================================
          SECTION 7: CONTACT & ENQUIRY
          ============================================================ */}
      <section
        id="contact"
        className={`relative z-10 px-5 sm:px-8 pt-28 sm:pt-32 pb-24 scroll-mt-28 border-t border-white/15 backdrop-blur-md bg-[#0f1740]/70 transition-all duration-700 ${
          visibleSections.contact ? 'opacity-100 translate-y-0' : 'opacity-95 translate-y-2'
        }`}
      >
        <div className="max-w-4xl mx-auto space-y-8">
          <div className="text-center space-y-3">
            <span className="text-xs font-semibold uppercase tracking-widest text-rose-300">
              Start a Conversation
            </span>
            <h2 className="text-3xl sm:text-5xl font-extrabold text-white">
              LET&apos;S MAKE YOUR SOCIAL PRESENCE SMARTER.
            </h2>
            <p className="text-sm text-slate-200/90 max-w-xl mx-auto">
              Ask us about YouTube &amp; X link analysis, Content Writing, the 7-day Content Calendar, or custom onboarding for your team.
            </p>
          </div>

          <form onSubmit={handleContactSubmit} className="saas-card p-6 sm:p-8 space-y-5">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label htmlFor="contact-name" className="block text-xs font-medium text-slate-200 mb-1.5">
                  Full Name *
                </label>
                <input
                  id="contact-name"
                  type="text"
                  value={contactName}
                  onChange={(e) => setContactName(e.target.value)}
                  placeholder="Your full name"
                  required
                  className="w-full rounded-xl bg-white/10 border border-white/20 px-3.5 py-2.5 text-sm text-white placeholder-slate-300/60 focus:border-cyan-300 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="contact-email" className="block text-xs font-medium text-slate-200 mb-1.5">
                  Email Address *
                </label>
                <input
                  id="contact-email"
                  type="email"
                  value={contactEmail}
                  onChange={(e) => setContactEmail(e.target.value)}
                  placeholder="you@company.com"
                  required
                  className="w-full rounded-xl bg-white/10 border border-white/20 px-3.5 py-2.5 text-sm text-white placeholder-slate-300/60 focus:border-cyan-300 focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label htmlFor="contact-company" className="block text-xs font-medium text-slate-200 mb-1.5">
                  Company or Brand (optional)
                </label>
                <input
                  id="contact-company"
                  type="text"
                  value={contactCompany}
                  onChange={(e) => setContactCompany(e.target.value)}
                  placeholder="Your brand or organization"
                  className="w-full rounded-xl bg-white/10 border border-white/20 px-3.5 py-2.5 text-sm text-white placeholder-slate-300/60 focus:border-cyan-300 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="contact-service" className="block text-xs font-medium text-slate-200 mb-1.5">
                  Enquiry Subject *
                </label>
                <select
                  id="contact-service"
                  value={contactService}
                  onChange={(e) => setContactService(e.target.value)}
                  className="w-full rounded-xl bg-[#101d42] border border-white/20 pl-3.5 pr-9 py-2.5 text-sm text-white truncate focus:border-cyan-300 focus:outline-none"
                >
                  {TRENDVEX_SERVICES.map((s) => {
                    const val = `SERVICE ${s.number} — ${s.title}`;
                    return (
                      <option key={s.id} value={val}>
                        {val}
                      </option>
                    );
                  })}
                  <option value="General TRENDVEX Consultation">General TRENDVEX Consultation</option>
                  <option value="Custom Integration Enquiry">Custom Integration Enquiry</option>
                </select>
              </div>
            </div>

            {/* Hidden anti-spam honeypot field */}
            <input
              type="text"
              name="website"
              tabIndex={-1}
              autoComplete="off"
              value={contactWebsite}
              onChange={(e) => setContactWebsite(e.target.value)}
              className="hidden"
              aria-hidden="true"
            />

            <div>
              <label htmlFor="contact-message" className="block text-xs font-medium text-slate-200 mb-1.5">
                Message
              </label>
              <textarea
                id="contact-message"
                rows={4}
                value={contactMessage}
                onChange={(e) => setContactMessage(e.target.value)}
                placeholder="Tell us about your YouTube or X goals, content writing needs, or team onboarding..."
                required
                className="w-full rounded-xl bg-white/10 border border-white/20 px-3.5 py-2.5 text-sm text-white placeholder-slate-300/60 focus:border-cyan-300 focus:outline-none"
              />
            </div>

            {contactResult && (
              <div
                className={`p-3.5 rounded-xl text-xs flex items-center gap-2 border ${
                  contactResult.ok
                    ? 'bg-cyan-500/15 border-cyan-300/40 text-cyan-100'
                    : contactResult.savedOnly
                      ? 'bg-amber-500/15 border-amber-300/40 text-amber-100'
                      : 'bg-rose-500/15 border-rose-400/40 text-rose-100'
                }`}
              >
                {contactResult.ok ? (
                  <CheckCircle2 className="w-4 h-4 text-cyan-300 shrink-0" />
                ) : (
                  <AlertCircle className={`w-4 h-4 shrink-0 ${contactResult.savedOnly ? 'text-amber-300' : 'text-rose-300'}`} />
                )}
                <span>{contactResult.text}</span>
              </div>
            )}

            <button
              type="submit"
              disabled={contactSubmitting}
              className="w-full sm:w-auto px-7 py-3 rounded-xl bg-gradient-to-r from-cyan-500 via-blue-600 to-pink-500 hover:brightness-110 text-white text-xs sm:text-sm font-semibold inline-flex items-center justify-center gap-2 shadow-lg shadow-blue-500/30 transition-all cursor-pointer disabled:opacity-50"
            >
              <Send className="w-4 h-4" />
              <span>{contactSubmitting ? 'Submitting...' : 'Send Enquiry'}</span>
            </button>
          </form>
        </div>
      </section>

      {/* ============================================================
          UNIFIED FOOTER
          ============================================================ */}
      <footer className="relative z-10 border-t border-white/15 bg-[#091128]/90 backdrop-blur-lg px-5 sm:px-8 py-10">
        <div className="max-w-[1440px] mx-auto flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-300">
          <div className="flex items-center gap-2">
            <span className="font-extrabold tracking-widest text-white">TRENDVEX</span>
            <span className="text-slate-400">&middot; Social Media Intelligence Platform</span>
          </div>

          <div className="flex flex-wrap items-center justify-center gap-5">
            {NAV_LINKS.map((l) => (
              <a key={l.href} href={l.href} className="hover:text-cyan-300 transition-colors">
                {l.label}
              </a>
            ))}
          </div>
        </div>
      </footer>

      {/* Floating Back-to-Top Control */}
      {scrolled && (
        <button
          type="button"
          onClick={() => window.scrollTo({ top: 0, behavior: reducedMotion ? 'auto' : 'smooth' })}
          aria-label="Back to top"
          className="fixed bottom-5 right-5 z-40 p-3 rounded-full hdr-glass text-white hover:bg-white/15 shadow-xl cursor-pointer transition-all"
        >
          <ArrowUp className="w-4 h-4 text-cyan-300" />
        </button>
      )}

      {/* ============================================================
          DETAILED SERVICE MODAL (7 REQUIRED DIMENSIONS)
          ============================================================ */}
      {activeService && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-[#050b1d]/80 backdrop-blur-md"
          onClick={() => setActiveService(null)}
          role="dialog"
          aria-modal="true"
          aria-labelledby="service-modal-title"
        >
          <div
            className="w-full max-w-2xl max-h-[88vh] overflow-y-auto saas-card p-6 sm:p-8 space-y-5 shadow-2xl border-cyan-400/35 animate-fadeIn"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-4 pb-4 border-b border-white/15">
              <div className="space-y-1.5">
                <span className={`inline-block text-[11px] font-medium px-2.5 py-0.5 rounded-full border ${activeService.badgeColor}`}>
                  SERVICE {activeService.number} &middot; {activeService.supportedPlatforms}
                </span>
                <h3 id="service-modal-title" className="text-xl sm:text-2xl font-bold text-white">
                  {activeService.title}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setActiveService(null)}
                className="p-2 rounded-xl hdr-glass text-white hover:bg-white/15 cursor-pointer"
                aria-label="Close service details"
              >
                <CloseIcon className="w-4 h-4" />
              </button>
            </div>

            <div className="space-y-4 text-xs sm:text-sm">
              <div>
                <h4 className="font-semibold text-cyan-300 mb-1">1. What This Service Does</h4>
                <p className="text-slate-100 leading-relaxed">{activeService.detail.whatItDoes}</p>
              </div>
              <div>
                <h4 className="font-semibold text-cyan-300 mb-1">2. Who Benefits Most</h4>
                <p className="text-slate-100 leading-relaxed">{activeService.detail.whoBenefits}</p>
              </div>
              <div>
                <h4 className="font-semibold text-cyan-300 mb-1">3. Information Analysed</h4>
                <p className="text-slate-100 leading-relaxed">{activeService.detail.informationAnalysed}</p>
              </div>
              <div>
                <h4 className="font-semibold text-cyan-300 mb-1">4. What You Receive</h4>
                <p className="text-slate-100 leading-relaxed">{activeService.detail.resultsReceived}</p>
              </div>
              <div>
                <h4 className="font-semibold text-cyan-300 mb-1.5">5. Practical Use Cases</h4>
                <ul className="space-y-1.5 text-slate-100">
                  {activeService.detail.useCases.map((uc) => (
                    <li key={uc} className="flex items-start gap-2">
                      <CheckCircle2 className="w-4 h-4 text-pink-300 shrink-0 mt-0.5" />
                      <span>{uc}</span>
                    </li>
                  ))}
                </ul>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                <div className="p-3.5 rounded-xl bg-white/5 border border-white/15">
                  <div className="text-[11px] font-semibold text-violet-300 mb-1">6. Supported Platforms</div>
                  <p className="text-xs text-slate-100">{activeService.detail.supportedPlatforms}</p>
                </div>
                <div className="p-3.5 rounded-xl bg-white/5 border border-white/15">
                  <div className="text-[11px] font-semibold text-orange-300 mb-1">7. Next Step</div>
                  <p className="text-xs text-slate-100">{activeService.detail.nextStep}</p>
                </div>
              </div>
            </div>

            <div className="pt-4 border-t border-white/15 flex flex-wrap items-center justify-end gap-3">
              <button
                type="button"
                onClick={() => setActiveService(null)}
                className="px-4 py-2 rounded-xl hdr-glass text-xs font-medium text-white cursor-pointer"
              >
                Close
              </button>
              <button
                type="button"
                onClick={() =>
                  handleEnquireService(`SERVICE ${activeService.number} — ${activeService.title}`)
                }
                className="px-5 py-2 rounded-xl bg-gradient-to-r from-cyan-500 via-blue-600 to-pink-500 text-xs font-semibold text-white inline-flex items-center gap-1.5 cursor-pointer"
              >
                <span>Enquire About This Service</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
