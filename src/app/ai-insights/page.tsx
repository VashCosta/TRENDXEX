'use client';

import React, { useState } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import { DEMO_FITNESS_POSTS } from '@/lib/demo-data';
import { calculateKPIs, aggregateByFormat } from '@/lib/analytics';
import { AIInsightResult, DateRangePreset } from '@/lib/types';
import {
  Sparkles,
  CheckCircle2,
  FlaskConical,
  Calendar,
  AlertTriangle,
  Lightbulb,
  Clock,
  ChevronRight,
  TrendingUp,
  ShieldAlert,
  Zap,
} from 'lucide-react';

export default function AIInsightsPage() {
  const [dateRange, setDateRange] = useState<DateRangePreset>('30d');
  const [insight, setInsight] = useState<AIInsightResult | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Compute live filtered stats to send to server AI endpoint
  const handleRunAudit = async () => {
    setIsLoading(true);
    setError(null);

    const kpis = calculateKPIs(DEMO_FITNESS_POSTS, DEMO_FITNESS_POSTS, dateRange);
    const formatBreakdown = aggregateByFormat(DEMO_FITNESS_POSTS);

    try {
      const res = await fetch('/api/ai/insights', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          dateRange,
          platform: 'all',
          totalReach: kpis.totalReach,
          totalImpressions: kpis.totalImpressions,
          totalInteractions: kpis.totalInteractions,
          engagementRate: kpis.engagementRate,
          followersGained: kpis.followersGained,
          postCount: kpis.postCount,
          topPostSummary: kpis.topPost ? kpis.topPost.caption : undefined,
          formatBreakdown: formatBreakdown.map((f) => ({
            format: f.format,
            count: f.count,
            reach: f.totalReach,
            engagementRate: f.avgEngagementRate,
          })),
        }),
      });

      const json = await res.json();
      if (!res.ok) {
        throw new Error(json.message || 'AI request failed');
      }

      setInsight(json.data);
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : String(err);
      setError(msg);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <AppLayout
      title="AI Growth & Performance Audit"
      subtitle="Structured algorithmic evaluation separating measured observations from testable growth hypotheses"
    >
      {/* Top Action Bar */}
      <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
            <Zap className="w-4 h-4 text-red-500" />
            <span>Generate Comprehensive Audit</span>
          </h2>
          <p className="text-xs text-zinc-400 mt-0.5">
            Evaluates current reporting period using server-side OpenAI or Gemini fallback
          </p>
        </div>

        <div className="flex items-center gap-3">
          <select
            value={dateRange}
            onChange={(e) => setDateRange(e.target.value as DateRangePreset)}
            className="bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
          >
            <option value="7d">Analyze Last 7 Days</option>
            <option value="14d">Analyze Last 14 Days</option>
            <option value="30d">Analyze Last 30 Days</option>
            <option value="90d">Analyze Last 90 Days</option>
          </select>

          <button
            type="button"
            onClick={handleRunAudit}
            disabled={isLoading}
            className="px-5 py-2.5 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-500 hover:to-rose-500 text-white text-xs font-bold shadow-lg shadow-red-950/40 inline-flex items-center gap-2 transition-all active:scale-95 disabled:opacity-50"
          >
            <Sparkles className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
            <span>{isLoading ? 'Running Dual AI Engine...' : 'Run Audit'}</span>
          </button>
        </div>
      </div>

      {/* Error message if provider fails */}
      {error && (
        <div className="p-4 rounded-xl bg-rose-950/40 border border-rose-500/30 text-rose-200 text-xs flex items-center gap-2">
          <AlertTriangle className="w-4 h-4 text-rose-400 shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Audit Results View */}
      {insight ? (
        <div className="space-y-6 animate-in fade-in duration-300">
          {/* Provider Badge & Generation Metadata */}
          <div className="flex items-center justify-between text-xs text-zinc-400 bg-zinc-900/60 p-3 rounded-xl border border-zinc-800">
            <div className="flex items-center gap-2">
              <span className="w-2 h-2 rounded-full bg-emerald-400 animate-pulse" />
              <span>
                Generated by{' '}
                <strong className="text-white uppercase">
                  {insight.provider} ({insight.modelUsed})
                </strong>
              </span>
            </div>
            <span className="text-zinc-500 text-[11px]">
              Audit timestamp: {new Date(insight.generatedAt).toLocaleTimeString()}
            </span>
          </div>

          {/* 1. Performance Summary */}
          <div className="p-6 rounded-2xl bg-[#121217] border border-red-500/30 shadow-xl shadow-red-950/20">
            <span className="text-[11px] uppercase tracking-wider font-bold text-red-400 block mb-2">
              Executive Performance Summary
            </span>
            <p className="text-sm sm:text-base text-zinc-100 font-medium leading-relaxed">
              {insight.performanceSummary}
            </p>
          </div>

          {/* 2. Three Evidence-Based Observations */}
          <div className="space-y-3">
            <h3 className="text-sm font-bold uppercase tracking-wider text-zinc-300 flex items-center gap-2">
              <Lightbulb className="w-4 h-4 text-amber-400" />
              <span>Evidence-Based Observations</span>
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {insight.observations.map((obs, idx) => (
                <div key={idx} className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] flex flex-col justify-between">
                  <div>
                    <div className="flex items-center justify-between mb-2">
                      <span className="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded bg-zinc-800 text-zinc-300">
                        Signal #{idx + 1}
                      </span>
                      <span
                        className={`text-[10px] font-bold uppercase px-2 py-0.5 rounded ${
                          obs.impactLevel === 'high'
                            ? 'bg-red-950/60 text-red-300 border border-red-500/30'
                            : 'bg-zinc-800 text-zinc-400'
                        }`}
                      >
                        {obs.impactLevel} Impact
                      </span>
                    </div>
                    <h4 className="text-sm font-bold text-white mb-2">{obs.title}</h4>
                    <p className="text-xs text-zinc-300 leading-relaxed mb-3">{obs.description}</p>
                  </div>
                  <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800/80 text-[11px] text-zinc-400">
                    <strong className="text-zinc-200">Data Evidence:</strong> {obs.dataEvidence}
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* 3. Three Recommended Experiments */}
          <div className="space-y-3">
            <h3 className="text-sm font-bold uppercase tracking-wider text-zinc-300 flex items-center gap-2">
              <FlaskConical className="w-4 h-4 text-rose-400" />
              <span>Recommended Growth Experiments</span>
            </h3>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {insight.experiments.map((exp, idx) => (
                <div key={idx} className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] space-y-3">
                  <span className="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded bg-rose-950/60 text-rose-300 border border-rose-500/30">
                    Test #{idx + 1} ({exp.durationDays} Days)
                  </span>
                  <div>
                    <span className="text-[11px] font-semibold text-zinc-400 uppercase tracking-wider block">Hypothesis</span>
                    <p className="text-xs text-zinc-200 mt-1 leading-relaxed italic font-medium">"{exp.hypothesis}"</p>
                  </div>
                  <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800 text-xs">
                    <span className="text-[10px] font-bold text-red-400 uppercase tracking-wider block">Action Step:</span>
                    <p className="text-zinc-300 mt-0.5">{exp.testAction}</p>
                  </div>
                  <div className="text-[11px] text-emerald-400 font-semibold">
                    Target Metric: {exp.successMetric}
                  </div>
                </div>
              ))}
            </div>
          </div>

          {/* 4. Suggested Content Formats & Posting Strategy */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            {/* Format Recommendations */}
            <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] space-y-3">
              <h3 className="text-sm font-bold text-white uppercase tracking-wider">Format Playbook</h3>
              <div className="space-y-2.5">
                {insight.suggestedFormats.map((f, idx) => (
                  <div key={idx} className="p-3 rounded-xl bg-zinc-900 border border-zinc-800 text-xs space-y-1">
                    <div className="flex items-center justify-between">
                      <span className="font-bold text-white uppercase text-[11px]">{f.format}</span>
                      <span className="text-[10px] text-zinc-400">Pillar {idx + 1}</span>
                    </div>
                    <p className="text-zinc-200 font-medium">{f.recommendation}</p>
                    <p className="text-[11px] text-zinc-400 italic">Rationale: {f.rationale}</p>
                  </div>
                ))}
              </div>
            </div>

            {/* Posting Strategy Schedule */}
            <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] space-y-4">
              <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
                <Clock className="w-4 h-4 text-red-400" />
                <span>Optimal Schedule & Timing</span>
              </h3>
              <div className="grid grid-cols-2 gap-3 text-xs">
                <div className="p-3 rounded-xl bg-zinc-900 border border-zinc-800">
                  <span className="text-[10px] font-bold uppercase text-zinc-400 block mb-1">Peak Days</span>
                  <div className="flex flex-wrap gap-1">
                    {insight.postingStrategy.bestDays.map((day, i) => (
                      <span key={i} className="px-2 py-0.5 rounded bg-zinc-800 text-white font-medium text-[11px]">
                        {day}
                      </span>
                    ))}
                  </div>
                </div>
                <div className="p-3 rounded-xl bg-zinc-900 border border-zinc-800">
                  <span className="text-[10px] font-bold uppercase text-zinc-400 block mb-1">Peak Times</span>
                  <div className="flex flex-wrap gap-1">
                    {insight.postingStrategy.bestTimes.map((t, i) => (
                      <span key={i} className="px-2 py-0.5 rounded bg-zinc-800 text-rose-300 font-medium text-[11px]">
                        {t}
                      </span>
                    ))}
                  </div>
                </div>
              </div>
              <div className="p-3 rounded-xl bg-zinc-900 border border-zinc-800 text-xs text-zinc-300">
                <strong className="text-white">Cadence Notes:</strong> {insight.postingStrategy.notes}
              </div>
            </div>
          </div>

          {/* 5. Seven-Day Action Plan */}
          <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-3">
            <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center gap-2">
              <Calendar className="w-4 h-4 text-red-500" />
              <span>7-Day Tactical Action Roadmap</span>
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-7 gap-2.5">
              {insight.sevenDayActionPlan.map((step) => (
                <div key={step.day} className="p-3 rounded-xl bg-zinc-900/80 border border-zinc-800 space-y-1.5 text-xs">
                  <span className="text-[10px] font-bold uppercase text-red-400 block">{step.dayName}</span>
                  <span className="text-[10px] font-semibold uppercase px-1.5 py-0.5 rounded bg-zinc-800 text-zinc-300 block w-fit">
                    {step.format}
                  </span>
                  <p className="text-zinc-200 text-[11px] leading-relaxed line-clamp-3">{step.action}</p>
                </div>
              ))}
            </div>
          </div>

          {/* 6. Honest Limitations & Data Hygiene Disclaimer */}
          <div className="p-4 rounded-xl bg-zinc-900/60 border border-zinc-800 flex items-start gap-2.5 text-xs text-zinc-400">
            <ShieldAlert className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
            <div>
              <strong className="text-zinc-200">Data Limitations & Heuristic Boundaries:</strong> {insight.limitations} Recommendations represent empirical hypotheses to be validated through controlled posting experiments.
            </div>
          </div>
        </div>
      ) : (
        /* Empty State before running first audit */
        <div className="p-12 rounded-2xl bg-[#121217] border border-[#22222d] text-center max-w-xl mx-auto space-y-4">
          <div className="w-12 h-12 rounded-2xl bg-gradient-to-tr from-red-600 to-rose-500 flex items-center justify-center mx-auto text-white shadow-lg shadow-red-950/40">
            <Sparkles className="w-6 h-6" />
          </div>
          <div>
            <h3 className="text-base font-bold text-white">No Audit Generated Yet</h3>
            <p className="text-xs text-zinc-400 mt-1 leading-relaxed">
              Select your reporting period above and click "Run Audit" to trigger our server-side Dual AI analysis engine.
            </p>
          </div>
          <button
            type="button"
            onClick={handleRunAudit}
            className="px-5 py-2.5 rounded-xl bg-red-600 hover:bg-red-500 text-white text-xs font-semibold shadow-md shadow-red-950/40 transition-colors"
          >
            Run 30-Day Audit Now
          </button>
        </div>
      )}
    </AppLayout>
  );
}
