'use client';

import React from 'react';
import { Target, CheckCircle2, AlertCircle, ArrowUpRight, ShieldCheck, Zap } from 'lucide-react';
import { RecommendationItem } from '@/types/trendvex';

interface RecommendationCardsProps {
  recommendations: RecommendationItem[];
}

export function RecommendationCards({ recommendations }: RecommendationCardsProps) {
  if (!recommendations || recommendations.length === 0) {
    return (
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] text-center text-sm text-zinc-500">
        No recommendations generated for this content.
      </div>
    );
  }

  const getConfidenceBadge = (confidence: string) => {
    switch (confidence.toLowerCase()) {
      case 'high':
        return {
          label: 'High Confidence',
          style: 'bg-emerald-950/60 border-emerald-500/30 text-emerald-300'
        };
      case 'medium':
        return {
          label: 'Medium Confidence',
          style: 'bg-amber-950/60 border-amber-500/30 text-amber-300'
        };
      default:
        return {
          label: 'Observational',
          style: 'bg-zinc-800 border-zinc-700 text-zinc-300'
        };
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h3 className="text-lg font-bold text-white flex items-center gap-2">
            <Zap className="w-5 h-5 text-red-500 fill-red-500" />
            <span>Evidence-Based AI Recommendations</span>
            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-violet-950/80 border border-violet-500/40 text-[10px] font-mono font-bold text-violet-300">
              <span className="w-1.5 h-1.5 rounded-full bg-blue-400 animate-pulse" />
              Gemini 2.5 Flash
            </span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Prescriptive tactical steps derived directly from the observed data metrics, comments, and readability audit.
          </p>
        </div>
        <span className="text-xs text-zinc-400 flex items-center gap-1 font-mono">
          <ShieldCheck className="w-3.5 h-3.5 text-red-400" />
          No Guaranteed Virality
        </span>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {recommendations.map((rec, i) => {
          const badge = getConfidenceBadge(rec.confidence);

          return (
            <div
              key={i}
              className="p-5 rounded-2xl bg-[#12121a] border border-[#20202e] hover:border-red-500/30 transition-all flex flex-col justify-between space-y-4 group"
            >
              <div className="space-y-3">
                {/* Top Badge & Number */}
                <div className="flex items-center justify-between">
                  <span className="text-xs font-mono font-bold text-zinc-400 bg-zinc-900 px-2 py-0.5 rounded border border-zinc-800">
                    STEP {i + 1}
                  </span>
                  <span className={`px-2.5 py-0.5 rounded-full border text-[11px] font-semibold ${badge.style}`}>
                    {badge.label}
                  </span>
                </div>

                {/* Suggested Action */}
                <h4 className="text-sm font-bold text-white leading-snug group-hover:text-red-300 transition-colors">
                  {rec.action}
                </h4>

                {/* Evidence */}
                <div className="p-3 rounded-xl bg-black/40 border border-zinc-800/60 text-xs space-y-1">
                  <span className="text-zinc-400 font-semibold block text-[11px] uppercase tracking-wider">
                    Observed Evidence:
                  </span>
                  <p className="text-zinc-300 leading-relaxed font-sans">
                    {rec.evidence}
                  </p>
                </div>

                {/* Target Goal */}
                <div className="text-xs text-zinc-400 flex items-start gap-1.5 pt-1">
                  <Target className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
                  <span>
                    <strong className="text-zinc-200">Objective: </strong>
                    {rec.goal}
                  </span>
                </div>
              </div>

              {/* Explicit Limitation Safeguard */}
              {rec.limitations && (
                <div className="pt-3 border-t border-zinc-800/60 text-[11px] text-zinc-400 flex items-start gap-1.5 italic">
                  <AlertCircle className="w-3.5 h-3.5 text-zinc-400 shrink-0 mt-0.5" />
                  <span>{rec.limitations}</span>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
