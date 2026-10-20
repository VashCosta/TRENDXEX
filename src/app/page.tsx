'use client';

import React from 'react';
import Link from 'next/link';
import {
  Zap,
  ShieldCheck,
  BarChart3,
  Sparkles,
  ArrowRight,
  TrendingUp,
  Activity,
  Flame,
  Radio
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, InstagramGradientIcon, GoogleIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';
import { LiveTrendTicker } from '@/components/trendvex/LiveTrendTicker';
import { CinematicHeroVideo } from '@/components/trendvex/CinematicHeroVideo';

export default function LandingPage() {
  return (
    <div className="min-h-screen text-white flex flex-col relative">
      {/* Top Google 4-Color Signature Accent Stripe */}
      <div className="h-[2px] w-full gradient-google z-50 sticky top-0 shadow-sm shadow-blue-500/20" />

      {/* Top Navigation */}
      <header className="h-20 px-6 sm:px-12 border-b border-[#1c1c2a] bg-[#08080d]/85 backdrop-blur-xl sticky top-[2px] z-40 flex items-center justify-between">
        <Link href="/" className="flex items-center gap-3 group">
          <div className="w-10 h-10 rounded-xl bg-gradient-to-tr from-red-600 via-pink-600 to-violet-600 flex items-center justify-center shadow-lg shadow-red-950/60 group-hover:scale-105 transition-transform duration-200">
            <Zap className="w-5 h-5 text-white fill-white" />
          </div>
          <div className="flex flex-col">
            <div className="flex items-center gap-1.5">
              <span className="font-black tracking-wider text-xl text-white">
                TREND<span className="text-red-500">VEX</span>
              </span>
              <span className="px-1.5 py-0.5 rounded text-[9px] font-mono font-bold bg-zinc-800 text-zinc-300 border border-zinc-700">
                AI 2.5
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
            System Status
          </Link>
          <Link
            href="/dashboard"
            className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-gradient-to-r from-red-600 via-rose-600 to-red-500 hover:from-red-500 hover:to-rose-500 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40 hover:scale-105 cursor-pointer"
          >
            <span>Open Dashboard</span>
            <ArrowRight className="w-3.5 h-3.5" />
          </Link>
        </div>
      </header>

      {/* Live Marquee Trend Ticker with Authentic Social Media Colors */}
      <LiveTrendTicker />

      {/* Full-Page Cinematic Video Background System */}
      <CinematicHeroVideo />

      {/* Hero Section (Edge-to-Edge Full Screen Immersion) */}
      <section className="relative w-full px-6 sm:px-12 pt-14 pb-24 flex flex-col items-center text-center space-y-8 z-10">
        <div className="max-w-5xl mx-auto flex flex-col items-center text-center space-y-7">
          {/* Pill Tag with Live Trend Radar Pulse */}
          <div className="inline-flex items-center gap-2.5 px-4 py-1.5 rounded-full bg-zinc-900/90 backdrop-blur-md border border-red-500/30 text-xs font-semibold text-red-400 shadow-lg shadow-red-950/30">
            <div className="relative flex items-center justify-center w-2.5 h-2.5">
              <span className="absolute w-2.5 h-2.5 rounded-full bg-red-500 animate-radar-ring opacity-80" />
              <span className="w-1.5 h-1.5 rounded-full bg-red-400" />
            </div>
            <span>Real-Time Social Media Intelligence & Live Trend Radar</span>
            <span className="w-1 h-1 rounded-full bg-zinc-600" />
            <span className="text-zinc-400 font-normal">Gemini 2.5 Flash</span>
          </div>

          {/* Main Headline with Dynamic Gradient */}
          <h1 className="text-4xl sm:text-6xl lg:text-7xl font-extrabold tracking-tight text-white max-w-4xl leading-[1.1] drop-shadow-lg">
            Understand why{' '}
            <span className="bg-gradient-to-r from-red-500 via-pink-500 via-purple-500 to-blue-400 bg-clip-text text-transparent">
              content performs.
            </span>
          </h1>

          {/* Supporting text */}
          <p className="text-base sm:text-xl text-zinc-300 max-w-2xl leading-relaxed drop-shadow-sm font-normal">
            Paste a post, Reel, video, or profile link to uncover content performance, audience reactions, and AI-powered insights.
          </p>

          {/* URL Input Box with Laser Scan VFX */}
          <div className="w-full pt-1">
            <UrlInputBox size="large" />
          </div>

          {/* Platform Coverage Showcase Cards */}
          <div className="w-full max-w-4xl pt-4 grid grid-cols-2 sm:grid-cols-4 gap-3 text-left">
          {/* YouTube Card */}
          <div className="p-3.5 rounded-2xl bg-[#111119]/80 border border-[#202030] hover:border-red-500/50 transition-all group relative overflow-hidden">
            <div className="absolute top-0 right-0 w-20 h-20 bg-red-600/10 rounded-full blur-xl group-hover:bg-red-600/20 transition-colors pointer-events-none" />
            <div className="flex items-center justify-between mb-2">
              <div className="p-2 rounded-xl bg-red-950/60 border border-red-500/40 text-red-500">
                <YouTubeIcon className="w-4 h-4" />
              </div>
              <span className="text-[10px] font-mono font-bold text-red-400 bg-red-950/60 px-1.5 py-0.5 rounded border border-red-500/30">
                YOUTUBE
              </span>
            </div>
            <div className="font-bold text-white text-sm">Videos & Shorts</div>
            <p className="text-[11px] text-zinc-400 mt-1 leading-snug">
              Retention pacing, comment polarity & search shelf-life.
            </p>
          </div>

          {/* Instagram Card */}
          <div className="p-3.5 rounded-2xl bg-[#111119]/80 border border-[#202030] hover:border-pink-500/50 transition-all group relative overflow-hidden">
            <div className="absolute top-0 right-0 w-20 h-20 bg-pink-600/10 rounded-full blur-xl group-hover:bg-pink-600/20 transition-colors pointer-events-none" />
            <div className="flex items-center justify-between mb-2">
              <div className="p-2 rounded-xl bg-pink-950/60 border border-pink-500/40">
                <InstagramGradientIcon className="w-4 h-4" />
              </div>
              <span className="text-[10px] font-mono font-bold text-pink-400 bg-pink-950/60 px-1.5 py-0.5 rounded border border-pink-500/30">
                INSTAGRAM
              </span>
            </div>
            <div className="font-bold text-white text-sm">Reels & Carousels</div>
            <p className="text-[11px] text-zinc-400 mt-1 leading-snug">
              Hook velocity, save-to-share ratios & aesthetic cues.
            </p>
          </div>

          {/* Google Gemini AI Card */}
          <div className="p-3.5 rounded-2xl bg-[#111119]/80 border border-[#202030] hover:border-blue-500/50 transition-all group relative overflow-hidden">
            <div className="absolute top-0 right-0 w-20 h-20 bg-blue-600/10 rounded-full blur-xl group-hover:bg-blue-600/20 transition-colors pointer-events-none" />
            <div className="flex items-center justify-between mb-2">
              <div className="p-2 rounded-xl bg-blue-950/60 border border-blue-500/40">
                <GoogleIcon className="w-4 h-4" />
              </div>
              <span className="text-[10px] font-mono font-bold text-blue-400 bg-blue-950/60 px-1.5 py-0.5 rounded border border-blue-500/30">
                GOOGLE AI
              </span>
            </div>
            <div className="font-bold text-white text-sm">Gemini 2.5 Flash</div>
            <p className="text-[11px] text-zinc-400 mt-1 leading-snug">
              Multi-modal synthesis, grounded evidence & JSON mode.
            </p>
          </div>

          {/* X / Twitter Card */}
          <div className="p-3.5 rounded-2xl bg-[#111119]/80 border border-[#202030] hover:border-sky-500/50 transition-all group relative overflow-hidden">
            <div className="absolute top-0 right-0 w-20 h-20 bg-sky-600/10 rounded-full blur-xl group-hover:bg-sky-600/20 transition-colors pointer-events-none" />
            <div className="flex items-center justify-between mb-2">
              <div className="p-2 rounded-xl bg-sky-950/60 border border-sky-500/40 text-sky-400">
                <XIcon className="w-4 h-4" />
              </div>
              <span className="text-[10px] font-mono font-bold text-sky-400 bg-sky-950/60 px-1.5 py-0.5 rounded border border-sky-500/30">
                X / TWITTER
              </span>
            </div>
            <div className="font-bold text-white text-sm">Posts & Threads</div>
            <p className="text-[11px] text-zinc-400 mt-1 leading-snug">
              Repost velocity, reply depth & viral hook structures.
            </p>
          </div>
        </div>
        </div>
      </section>

      {/* Feature Value Props with Live Effects */}
      <section className="px-6 sm:px-12 py-16 bg-[#0c0c14]/70 border-t border-[#1e1e2d] relative">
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
            <div className="p-6 rounded-2xl bg-[#111119]/90 border border-[#202030] hover:border-red-500/40 transition-all space-y-3 group hover:shadow-xl hover:shadow-red-950/20">
              <div className="w-10 h-10 rounded-xl bg-red-950/60 border border-red-500/30 flex items-center justify-center text-red-400 group-hover:scale-110 transition-transform">
                <BarChart3 className="w-5 h-5" />
              </div>
              <h3 className="text-base font-bold text-white">Empirical Metric Formulas</h3>
              <p className="text-xs text-zinc-400 leading-relaxed">
                Clear calculations for engagement rates. If a platform does not disclose impressions, the denominator is transparently stated rather than fabricated.
              </p>
            </div>

            <div className="p-6 rounded-2xl bg-[#111119]/90 border border-[#202030] hover:border-violet-500/40 transition-all space-y-3 group hover:shadow-xl hover:shadow-violet-950/20">
              <div className="w-10 h-10 rounded-xl bg-violet-950/60 border border-violet-500/30 flex items-center justify-center text-violet-400 group-hover:scale-110 transition-transform">
                <Sparkles className="w-5 h-5" />
              </div>
              <h3 className="text-base font-bold text-white">Dual NLP Sentiment Audit</h3>
              <p className="text-xs text-zinc-400 leading-relaxed">
                Separates the creator&apos;s caption stance from genuine audience reactions across verified public comments, highlighting sentiment polarity distributions.
              </p>
            </div>

            <div className="p-6 rounded-2xl bg-[#111119]/90 border border-[#202030] hover:border-emerald-500/40 transition-all space-y-3 group hover:shadow-xl hover:shadow-emerald-950/20">
              <div className="w-10 h-10 rounded-xl bg-emerald-950/60 border border-emerald-500/30 flex items-center justify-center text-emerald-400 group-hover:scale-110 transition-transform">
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
      <footer className="mt-auto px-6 sm:px-12 py-8 border-t border-[#1e1e2d] text-xs text-zinc-400 flex flex-col sm:flex-row items-center justify-between gap-4 bg-[#08080d]">
        <div className="flex items-center gap-2">
          <span className="font-bold text-white tracking-wide">TRENDVEX</span>
          <span>&mdash; Decode the Trend. Dominate the Feed.</span>
        </div>
        <div className="flex items-center gap-6">
          <Link href="/dashboard" className="hover:text-white transition-colors">Workspace</Link>
          <Link href="/history" className="hover:text-white transition-colors">History</Link>
          <Link href="/settings" className="hover:text-white transition-colors">System Status</Link>
        </div>
      </footer>
    </div>
  );
}
