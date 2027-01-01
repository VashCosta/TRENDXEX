'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import {
  ArrowRight,
  BarChart3,
  CheckCircle2,
  FlaskConical,
  Lightbulb,
  SearchCheck,
  TrendingUp,
} from 'lucide-react';

type PreviewTab =
  | 'performance'
  | 'diagnosis'
  | 'recommendations'
  | 'experiments'
  | 'outcomes';

const SAMPLE_BARS = [
  { label: 'Video A', views: 1850, engagementPct: 4.1 },
  { label: 'Video B', views: 2450, engagementPct: 5.2 },
  { label: 'Video C', views: 4120, engagementPct: 6.4 },
  { label: 'Video D', views: 2180, engagementPct: 3.8 },
  { label: 'Video E', views: 3890, engagementPct: 5.9 },
];

const TABS: { id: PreviewTab; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
  { id: 'performance', label: 'Performance Snapshot', icon: BarChart3 },
  { id: 'diagnosis', label: 'What We Notice', icon: SearchCheck },
  { id: 'recommendations', label: 'Growth Ideas', icon: Lightbulb },
  { id: 'experiments', label: 'Try It Out', icon: FlaskConical },
  { id: 'outcomes', label: 'Track Results', icon: TrendingUp },
];

export function IntelligenceWorkspacePreview() {
  const [activeTab, setActiveTab] = useState<PreviewTab>('performance');

  return (
    <section
      id="preview"
      className="relative z-10 px-5 sm:px-8 py-24 border-t border-white/15 backdrop-blur-md bg-[#0a1436]/65"
    >
      <div className="max-w-6xl mx-auto space-y-8">
        <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4">
          <div className="space-y-2.5 max-w-2xl">
            <div className="flex flex-wrap items-center gap-2.5">
              <span className="text-xs font-semibold uppercase tracking-widest text-cyan-300">
                TRENDVEX INTELLIGENCE WORKSPACE
              </span>
              <span className="px-2.5 py-0.5 rounded-full bg-amber-400/15 border border-amber-300/40 text-amber-200 text-[11px] font-medium">
                Sample Dataset Demonstration
              </span>
            </div>
            <h2 className="text-2xl sm:text-4xl font-bold text-white">
              Watch how social performance becomes actionable intelligence.
            </h2>
            <p className="text-xs sm:text-sm text-slate-200/90 leading-relaxed">
              See how TRENDVEX turns your numbers into clear, everyday growth tips using a sample preview—never presented as live customer data.
            </p>
          </div>

          <Link
            href="/ai-insights"
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-gradient-to-r from-cyan-500 via-blue-600 to-violet-600 hover:brightness-110 text-xs font-semibold text-white transition-all shrink-0 self-start lg:self-end shadow-lg shadow-blue-500/25"
          >
            <span>Open Live Workspace</span>
            <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {/* Navigation Tabs */}
        <div className="flex flex-wrap gap-2">
          {TABS.map((t) => {
            const Icon = t.icon;
            const active = activeTab === t.id;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => setActiveTab(t.id)}
                className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl text-xs font-medium transition-all cursor-pointer border ${
                  active
                    ? 'bg-gradient-to-r from-blue-600/80 to-cyan-500/70 text-white border-cyan-300/50 shadow-md'
                    : 'hdr-glass text-slate-200 hover:text-white border-white/15'
                }`}
              >
                <Icon className="w-3.5 h-3.5" />
                <span>{t.label}</span>
              </button>
            );
          })}
        </div>

        {/* Interactive Stage Panel */}
        <div className="saas-card p-6 sm:p-7 min-h-[300px] animate-fadeIn">
          {activeTab === 'performance' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-center">
              <div className="lg:col-span-4 space-y-4">
                <div className="p-4 rounded-xl bg-white/5 border border-white/15 space-y-1">
                  <span className="text-[11px] text-slate-300">Sample Median Views</span>
                  <div className="text-2xl font-bold font-mono text-white">2,450</div>
                  <span className="text-[11px] text-cyan-300">Baseline across 12 sample videos</span>
                </div>
                <div className="p-4 rounded-xl bg-white/5 border border-white/15 space-y-1">
                  <span className="text-[11px] text-slate-300">Median Engagement Rate</span>
                  <div className="text-2xl font-bold font-mono text-white">5.2%</div>
                  <span className="text-[11px] text-pink-300">(Likes + Comments) ÷ Views</span>
                </div>
                <div className="text-[11px] text-amber-200/90">
                  Simulated demonstration figures illustrating robust median comparisons.
                </div>
              </div>

              <div className="lg:col-span-8 h-60 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={SAMPLE_BARS} margin={{ top: 10, right: 10, left: -12, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="rgba(255,255,255,0.1)" vertical={false} />
                    <XAxis dataKey="label" stroke="#cbd5e1" fontSize={11} tickLine={false} />
                    <YAxis stroke="#cbd5e1" fontSize={11} tickLine={false} axisLine={false} />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#0e1a3d',
                        borderColor: 'rgba(56,189,248,0.35)',
                        borderRadius: '12px',
                        fontSize: '12px',
                        color: '#fff',
                      }}
                    />
                    <Bar dataKey="views" name="Sample Views" fill="#38BDF8" radius={[8, 8, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          )}

          {activeTab === 'diagnosis' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-cyan-300">More Consistent Views</span>
                  <span className="px-2 py-0.5 rounded-full bg-cyan-500/20 text-cyan-200 border border-cyan-400/35 text-[10px]">
                    Key Pattern
                  </span>
                </div>
                <h3 className="text-base font-bold text-white">Your views swing widely from video to video</h3>
                <p className="text-xs text-slate-200 leading-relaxed">
                  In this sample, videos range from 1,850 to 4,120 views, while a typical upload lands around 2,450 views.
                </p>
              </div>

              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-3">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-pink-300">Why this might be happening</span>
                  <span className="px-2 py-0.5 rounded-full bg-violet-500/20 text-violet-200 border border-violet-400/35 text-[10px]">
                    Worth Checking
                  </span>
                </div>
                <ul className="space-y-2 text-xs text-slate-200">
                  <li>&bull; Some topics naturally draw stronger interest than others.</li>
                  <li>&bull; Your opening few seconds can shape how quickly viewers stick around.</li>
                </ul>
                <div className="p-3 rounded-lg bg-amber-400/10 border border-amber-300/30 text-[11px] text-amber-100">
                  Good to know: Private details like click-through rate and watch-time retention only live inside YouTube Studio.
                </div>
              </div>
            </div>
          )}

          {activeTab === 'recommendations' && (
            <div className="p-5 rounded-xl bg-gradient-to-br from-[#4F5BD5]/15 via-[#962FBF]/15 to-[#D62976]/10 border border-pink-400/30 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-xs font-semibold text-amber-200">Top Growth Idea</span>
                <span className="px-2.5 py-0.5 rounded-full bg-pink-500/20 border border-pink-400/35 text-[11px] text-pink-100">
                  High Impact
                </span>
              </div>
              <h3 className="text-base font-bold text-white">
                Test one small change across your next 4 similar videos.
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-xs text-slate-200">
                <div className="p-3.5 rounded-lg bg-white/5">
                  <strong className="text-white block mb-1">Why This Matters</strong>
                  Keeping everything else steady helps you clearly see whether a fresh opening or topic lifts views.
                </div>
                <div className="p-3.5 rounded-lg bg-white/5">
                  <strong className="text-white block mb-1">What To Watch</strong>
                  Views after two weeks compared with your usual video performance (2,450 views).
                </div>
                <div className="p-3.5 rounded-lg bg-white/5">
                  <strong className="text-white block mb-1">When To Check Back</strong>
                  14 days after publishing each video.
                </div>
              </div>
            </div>
          )}

          {activeTab === 'experiments' && (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5 text-xs">
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-3">
                <span className="text-violet-300 font-mono">EXP-SAMPLE-01 &middot; PLANNED</span>
                <h3 className="text-sm font-bold text-white">Opening Approach Controlled Test</h3>
                <p className="text-slate-200 leading-relaxed">
                  <strong>Hypothesis:</strong> Different opening approaches may influence early view momentum on comparable uploads.
                </p>
                <p className="text-slate-300">
                  <strong>Baseline:</strong> 2,450 median views (sample 14-day window).
                </p>
              </div>
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-2.5 flex flex-col justify-center">
                <div className="flex items-center gap-2 text-cyan-200 font-semibold">
                  <CheckCircle2 className="w-4 h-4" />
                  <span>No Guaranteed Outcomes</span>
                </div>
                <p className="text-slate-200 leading-relaxed">
                  Every experiment records baseline values, compatible measurement windows, primary metrics, and secondary ratios so before-and-after results remain auditable.
                </p>
              </div>
            </div>
          )}

          {activeTab === 'outcomes' && (
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-xs">
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-1.5">
                <span className="text-slate-300">Sample Baseline</span>
                <div className="text-2xl font-bold font-mono text-white">2,450 views</div>
                <span className="text-slate-300">Matched 14-day window</span>
              </div>
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-1.5">
                <span className="text-slate-300">Illustrative Outcome</span>
                <div className="text-2xl font-bold font-mono text-cyan-300">2,980 views</div>
                <span className="text-emerald-300">+21.63% observed delta</span>
              </div>
              <div className="p-5 rounded-xl bg-white/5 border border-white/15 space-y-1.5">
                <span className="text-slate-300">Adaptive Learning Status</span>
                <div className="text-sm font-bold text-pink-300">Encouraging Lift</div>
                <span className="text-slate-300">Try it once more to make sure the pattern sticks.</span>
              </div>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
