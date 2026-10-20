'use client';

import React from 'react';
import { Smile, Meh, Frown, MessageSquare, AlertTriangle, Sparkles, Tag } from 'lucide-react';
import { SentimentBreakdown } from '@/types/trendvex';

interface SentimentPanelProps {
  sentiment: SentimentBreakdown;
}

export function SentimentPanel({ sentiment }: SentimentPanelProps) {
  const {
    positive = 0,
    neutral = 0,
    negative = 0,
    sample_size = 0,
    caption_sentiment = 'unavailable',
    comments_sentiment = 'unavailable',
    sampling_limitations,
    themes = []
  } = sentiment;

  const formatSentimentLabel = (label: string) => {
    switch (label) {
      case 'predominantly_positive':
      case 'positive':
        return { text: 'Predominantly Positive', color: 'text-emerald-400 bg-emerald-950/60 border-emerald-500/30' };
      case 'favorable_leaning':
        return { text: 'Favorable Affinity', color: 'text-teal-400 bg-teal-950/60 border-teal-500/30' };
      case 'predominantly_critical':
      case 'negative':
        return { text: 'Critical / Counter-Arguments', color: 'text-red-400 bg-red-950/60 border-red-500/30' };
      case 'mixed_or_neutral':
      case 'neutral':
        return { text: 'Neutral / Balanced', color: 'text-zinc-300 bg-zinc-800 border-zinc-700' };
      default:
        return { text: label.replace(/_/g, ' '), color: 'text-zinc-400 bg-zinc-900 border-zinc-800' };
    }
  };

  const audienceTone = formatSentimentLabel(comments_sentiment);
  const captionTone = formatSentimentLabel(caption_sentiment);

  return (
    <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-6">
      {/* Header with Live Soundwave Visualizer */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h3 className="text-lg font-bold text-white flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-violet-400" />
            <span>Audience Reaction & Sentiment</span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Classified via NLP polarity evaluation on accessible caption text and public audience comments.
          </p>
        </div>
        
        {/* Live Audio / Polarity Equalizer Waves */}
        <div className="flex items-center gap-2.5">
          <div className="flex items-end gap-1 h-5 px-2 py-1 rounded-lg bg-zinc-900 border border-zinc-800">
            <span className="w-1 bg-emerald-400 rounded-full animate-soundwave-1" />
            <span className="w-1 bg-emerald-500 rounded-full animate-soundwave-2" />
            <span className="w-1 bg-amber-400 rounded-full animate-soundwave-3" />
            <span className="w-1 bg-rose-500 rounded-full animate-soundwave-4" />
            <span className="w-1 bg-red-500 rounded-full animate-soundwave-5" />
          </div>

          <span className="px-3 py-1 rounded-full bg-zinc-900/90 border border-zinc-800 text-xs font-mono text-zinc-300 flex items-center gap-1.5 shadow-sm">
            <MessageSquare className="w-3.5 h-3.5 text-zinc-400" />
            <span>{sample_size} comments analyzed</span>
          </span>
        </div>
      </div>

      {/* Progress Breakdown Bar */}
      <div className="space-y-2">
        <div className="flex justify-between text-xs font-semibold">
          <span className="text-emerald-400 flex items-center gap-1">
            <Smile className="w-3.5 h-3.5" /> Positive {positive}%
          </span>
          <span className="text-zinc-400 flex items-center gap-1">
            <Meh className="w-3.5 h-3.5" /> Neutral {neutral}%
          </span>
          <span className="text-red-400 flex items-center gap-1">
            <Frown className="w-3.5 h-3.5" /> Negative {negative}%
          </span>
        </div>
        
        {/* Multi-segment bar */}
        <div className="h-3 w-full bg-zinc-900 rounded-full overflow-hidden flex p-0.5 border border-zinc-800">
          <div
            style={{ width: `${positive}%` }}
            className="bg-emerald-500 rounded-l-full transition-all duration-500"
            title={`Positive: ${positive}%`}
          />
          <div
            style={{ width: `${neutral}%` }}
            className="bg-zinc-600 transition-all duration-500"
            title={`Neutral: ${neutral}%`}
          />
          <div
            style={{ width: `${negative}%` }}
            className="bg-red-500 rounded-r-full transition-all duration-500"
            title={`Negative: ${negative}%`}
          />
        </div>
      </div>

      {/* Tone Distinction Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
        <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800/80">
          <span className="text-xs text-zinc-400 block mb-1">Creator Caption Stance</span>
          <span className={`inline-flex px-2.5 py-1 rounded-lg border text-xs font-semibold capitalize ${captionTone.color}`}>
            {captionTone.text}
          </span>
        </div>
        <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800/80">
          <span className="text-xs text-zinc-400 block mb-1">Audience Comment Reaction</span>
          <span className={`inline-flex px-2.5 py-1 rounded-lg border text-xs font-semibold capitalize ${audienceTone.color}`}>
            {audienceTone.text}
          </span>
        </div>
      </div>

      {/* Themes in Audience Reactions */}
      {themes.length > 0 && (
        <div className="pt-1">
          <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider block mb-2">
            Identified Reaction Themes
          </span>
          <div className="flex flex-wrap gap-2">
            {themes.map((theme, i) => (
              <span
                key={i}
                className="px-3 py-1 rounded-lg bg-zinc-900 border border-zinc-800 text-xs font-medium text-zinc-300 flex items-center gap-1.5"
              >
                <Tag className="w-3 h-3 text-red-400" />
                {theme}
              </span>
            ))}
          </div>
        </div>
      )}

      {/* Transparent Limitation Disclosure */}
      {sampling_limitations && (
        <div className="p-3 rounded-xl bg-zinc-900/40 border border-zinc-800/60 text-xs text-zinc-400 flex items-start gap-2.5">
          <AlertTriangle className="w-4 h-4 text-amber-500/80 shrink-0 mt-0.5" />
          <p className="leading-relaxed">
            <span className="font-semibold text-zinc-300">Sampling Disclosure: </span>
            {sampling_limitations}
          </p>
        </div>
      )}
    </div>
  );
}
