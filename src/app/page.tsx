'use client';

import React from 'react';
import Link from 'next/link';
import {
  Zap,
  ShieldCheck,
  BarChart3,
  Sparkles,
  ArrowRight,
  CheckCircle2,
  Lock,
  Layers,
  FileSpreadsheet,
  FileText,
  Search,
  ExternalLink
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-[#09090e] text-white selection:bg-red-500 selection:text-white flex flex-col">
      {/* Top Navigation */}
      <header className="h-20 px-6 sm:px-12 border-b border-[#1e1e28] bg-[#0c0c14]/80 backdrop-blur-md sticky top-0 z-40 flex items-center justify-between">
        <Link href="/" className="flex items-center gap-3 group">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-red-600 via-rose-500 to-violet-600 flex items-center justify-center shadow-lg shadow-red-950/50 group-hover:scale-105 transition-transform duration-200">
            <Zap className="w-5 h-5 text-white fill-white" />
          </div>
          <div className="flex flex-col">
            <div className="flex items-center gap-1.5">
              <span className="font-black tracking-wider text-xl text-white">
                TREND<span className="text-red-500">VEX</span>
              </span>
            </div>
            <span className="text-[10px] text-zinc-400 font-medium tracking-tight">
              Decode the Trend. Dominate the Feed.
            </span>
          </div>
        </Link>

        <div className="flex items-center gap-3 sm:gap-6 text-sm font-medium">
          <Link href="/dashboard" className="text-zinc-400 hover:text-white transition-colors hidden sm:block">
            Workspace
          </Link>
          <Link href="/history" className="text-zinc-400 hover:text-white transition-colors hidden sm:block">
            History
          </Link>
          <Link href="/settings" className="text-zinc-400 hover:text-white transition-colors">
            API Status
          </Link>
          <Link
            href="/dashboard"
            className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-zinc-900 border border-zinc-700/80 hover:border-red-500/40 text-white font-semibold text-xs transition-all hover:scale-105"
          >
            <span>Open Dashboard</span>
            <ArrowRight className="w-3.5 h-3.5 text-red-400" />
          </Link>
        </div>
      </header>

      {/* Hero Section */}
      <section className="relative px-6 sm:px-12 pt-20 pb-24 max-w-6xl mx-auto flex flex-col items-center text-center space-y-8">
        {/* Glow backdrop */}
        <div className="absolute top-1/4 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[300px] bg-red-600/10 rounded-full blur-[140px] pointer-events-none -z-10" />

        {/* Pill Tag */}
        <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-zinc-900/90 border border-red-500/30 text-xs font-semibold text-red-400 shadow-md shadow-red-950/20">
          <Sparkles className="w-3.5 h-3.5 text-red-400" />
          <span>Real-Time Social Media Intelligence</span>
        </div>

        {/* Main Headline */}
        <h1 className="text-4xl sm:text-6xl lg:text-7xl font-extrabold tracking-tight text-white max-w-4xl leading-[1.1]">
          Understand why <span className="bg-gradient-to-r from-red-500 via-rose-400 to-violet-400 bg-clip-text text-transparent">content performs.</span>
        </h1>

        {/* Supporting text */}
        <p className="text-base sm:text-xl text-zinc-400 max-w-2xl leading-relaxed">
          Paste a post, Reel, video, or profile link to uncover content performance, audience reactions, and AI-powered insights.
        </p>

        {/* URL Input Box */}
        <div className="w-full pt-4">
          <UrlInputBox size="large" />
        </div>

        {/* Platform Coverage Badges */}
        <div className="pt-6 flex flex-wrap items-center justify-center gap-6 text-xs text-zinc-400">
          <span className="text-zinc-400 uppercase tracking-wider text-[11px] font-semibold">Authorized Platforms:</span>
          <div className="flex items-center gap-2">
            <YouTubeIcon className="w-4 h-4 text-red-500" />
            <span className="text-zinc-300 font-medium">YouTube (Videos, Shorts, Channels)</span>
          </div>
          <div className="flex items-center gap-2">
            <InstagramIcon className="w-4 h-4 text-pink-500" />
            <span className="text-zinc-300 font-medium">Instagram (Posts, Reels, Profiles)</span>
          </div>
          <div className="flex items-center gap-2">
            <XIcon className="w-4 h-4 text-sky-400" />
            <span className="text-zinc-300 font-medium">X / Twitter (Posts, Profiles)</span>
          </div>
        </div>
      </section>

      {/* Feature Value Props */}
      <section className="px-6 sm:px-12 py-16 bg-[#0c0c12]/60 border-t border-[#1e1e28]">
        <div className="max-w-6xl mx-auto space-y-12">
          <div className="text-center space-y-2">
            <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-white">
              Built for Truth. Engineered for Intelligence.
            </h2>
            <p className="text-sm text-zinc-400 max-w-xl mx-auto">
              TRENDVEX rejects fabricated vanity statistics. Every metric is backed by verified platform APIs, documented formulas, and transparent limitations.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="p-6 rounded-2xl bg-[#12121c] border border-[#20202e] hover:border-red-500/30 transition-all space-y-3">
              <div className="w-10 h-10 rounded-xl bg-red-950/60 border border-red-500/30 flex items-center justify-center text-red-400">
                <BarChart3 className="w-5 h-5" />
              </div>
              <h3 className="text-base font-bold text-white">Empirical Metric Formulas</h3>
              <p className="text-xs text-zinc-400 leading-relaxed">
                Clear calculations for engagement rates. If a platform does not disclose impressions, the denominator is transparently stated rather than fabricated.
              </p>
            </div>

            <div className="p-6 rounded-2xl bg-[#12121c] border border-[#20202e] hover:border-red-500/30 transition-all space-y-3">
              <div className="w-10 h-10 rounded-xl bg-violet-950/60 border border-violet-500/30 flex items-center justify-center text-violet-400">
                <Sparkles className="w-5 h-5" />
              </div>
              <h3 className="text-base font-bold text-white">Dual NLP Sentiment Audit</h3>
              <p className="text-xs text-zinc-400 leading-relaxed">
                Separates the creator&apos;s caption stance from genuine audience reactions across verified public comments, highlighting sentiment polarity distributions.
              </p>
            </div>

            <div className="p-6 rounded-2xl bg-[#12121c] border border-[#20202e] hover:border-red-500/30 transition-all space-y-3">
              <div className="w-10 h-10 rounded-xl bg-emerald-950/60 border border-emerald-500/30 flex items-center justify-center text-emerald-400">
                <ShieldCheck className="w-5 h-5" />
              </div>
              <h3 className="text-base font-bold text-white">Data Transparency & Audit</h3>
              <p className="text-xs text-zinc-400 leading-relaxed">
                Full disclosure of payload sources, retrieved fields, and sampling limits. Export audit-ready CSV and PDF reports with a single click.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer className="mt-auto px-6 sm:px-12 py-8 border-t border-[#1e1e28] text-xs text-zinc-400 flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="flex items-center gap-2">
          <span className="font-bold text-white">TRENDVEX</span>
          <span>&mdash; Decode the Trend. Dominate the Feed.</span>
        </div>
        <div className="flex items-center gap-6">
          <Link href="/dashboard" className="hover:text-white transition-colors">Workspace</Link>
          <Link href="/history" className="hover:text-white transition-colors">History</Link>
          <Link href="/settings" className="hover:text-white transition-colors">API Settings</Link>
        </div>
      </footer>
    </div>
  );
}
