'use client';

import React from 'react';
import { BrainCircuit, Hash, BookOpen, KeyRound, Lightbulb, CheckCircle2, XCircle } from 'lucide-react';
import { ContentIntelligence } from '@/types/trendvex';

interface ContentIntelligenceProps {
  intel: ContentIntelligence;
}

export function ContentIntelligenceCard({ intel }: ContentIntelligenceProps) {
  const {
    keywords = [],
    hashtags = [],
    topics = [],
    caption_readability: readability,
    hook_clarity: hook,
    cta_presence: cta
  } = intel;

  return (
    <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-6">
      {/* Header */}
      <div>
        <h3 className="text-lg font-bold text-white flex items-center gap-2">
          <BrainCircuit className="w-5 h-5 text-red-500" />
          <span>Content Intelligence & Structure</span>
        </h3>
        <p className="text-xs text-zinc-400 mt-0.5">
          Algorithmic extraction of structural copywriting hooks, readability indexes, keywords, and topical clustering.
        </p>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Hook Clarity Card */}
        <div className="p-4 rounded-xl bg-zinc-900/60 border border-zinc-800/80 space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-1.5">
              <Lightbulb className="w-3.5 h-3.5 text-amber-400" />
              Hook Clarity & Pacing
            </span>
            <span className="text-[11px] font-mono text-zinc-400">
              {hook?.opening_length_chars || 0} chars
            </span>
          </div>
          <div className="text-sm font-semibold text-zinc-200">
            {hook?.clarity_rating || 'No Hook Identified'}
          </div>
          {hook?.hook_text && (
            <p className="text-xs text-zinc-400 italic bg-black/40 p-2.5 rounded-lg border border-zinc-800/60 leading-relaxed font-sans">
              &ldquo;{hook.hook_text}&rdquo;
            </p>
          )}
          <div className="flex items-center gap-2 pt-1 text-[11px] text-zinc-400">
            <span>Question Prompt:</span>
            {hook?.has_question ? (
              <span className="text-emerald-400 font-semibold flex items-center gap-1">
                <CheckCircle2 className="w-3 h-3" /> Yes
              </span>
            ) : (
              <span className="text-zinc-500 flex items-center gap-1">
                <XCircle className="w-3 h-3" /> Statement Only
              </span>
            )}
          </div>
        </div>

        {/* Readability & CTA */}
        <div className="p-4 rounded-xl bg-zinc-900/60 border border-zinc-800/80 space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-1.5">
              <BookOpen className="w-3.5 h-3.5 text-violet-400" />
              Copy Readability
            </span>
            <span className="text-xs font-bold text-violet-400 font-mono">
              Flesch: {readability?.reading_ease_score || 'N/A'}/100
            </span>
          </div>
          <div className="text-xs text-zinc-300">
            <span className="font-semibold text-white">Score Tier: </span>
            {readability?.reading_level || 'Not computed'}
          </div>

          <div className="pt-2 border-t border-zinc-800/60">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider block mb-1.5">
              Call-to-Action (CTA) Directives
            </span>
            {cta?.has_cta ? (
              <div className="flex flex-wrap gap-1.5">
                {cta.detected_types?.map((type, i) => (
                  <span
                    key={i}
                    className="px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30 text-emerald-300 text-[11px] font-semibold"
                  >
                    {type}
                  </span>
                ))}
              </div>
            ) : (
              <span className="text-xs text-zinc-500 italic">No explicit call-to-action detected.</span>
            )}
          </div>
        </div>
      </div>

      {/* Keywords & Topics Grid */}
      <div className="space-y-4 pt-1">
        {/* Keywords */}
        <div>
          <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider block mb-2 flex items-center gap-1.5">
            <KeyRound className="w-3.5 h-3.5 text-red-400" />
            Top Frequently Occurring Keywords
          </span>
          {keywords.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {keywords.map((item, i) => (
                <span
                  key={i}
                  className="px-3 py-1 rounded-lg bg-zinc-900 border border-zinc-800 text-xs font-medium text-zinc-200 flex items-center gap-1.5 hover:border-zinc-700 transition-colors"
                >
                  <span className="text-white font-semibold">{item.word}</span>
                  <span className="text-[10px] text-zinc-500 font-mono bg-zinc-800 px-1 rounded">{item.count}</span>
                </span>
              ))}
            </div>
          ) : (
            <p className="text-xs text-zinc-500 italic">No recurring keywords extracted from caption.</p>
          )}
        </div>

        {/* Hashtags */}
        {hashtags.length > 0 && (
          <div>
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider block mb-2 flex items-center gap-1.5">
              <Hash className="w-3.5 h-3.5 text-pink-400" />
              Detected Hashtags
            </span>
            <div className="flex flex-wrap gap-2">
              {hashtags.map((item, i) => (
                <span
                  key={i}
                  className="px-2.5 py-1 rounded-lg bg-pink-950/20 border border-pink-500/20 text-pink-300 text-xs font-mono font-medium"
                >
                  {item.tag}
                </span>
              ))}
            </div>
          </div>
        )}

        {/* Topics */}
        {topics.length > 0 && (
          <div>
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider block mb-2">
              Thematic Categories
            </span>
            <div className="flex flex-wrap gap-2">
              {topics.map((topic, i) => (
                <span
                  key={i}
                  className="px-3 py-1 rounded-lg bg-violet-950/20 border border-violet-500/20 text-violet-300 text-xs font-semibold"
                >
                  {topic}
                </span>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
