'use client';

import React from 'react';
import { Eye, ThumbsUp, MessageSquare, Share2, Percent, HelpCircle, LucideIcon } from 'lucide-react';

interface MetricCardProps {
  label: string;
  value: number | string | null | undefined;
  icon: LucideIcon;
  color?: string;
  subtitle?: string;
  formula?: string;
  badge?: string;
}

export function MetricCard({
  label,
  value,
  icon: Icon,
  color = 'text-red-500',
  subtitle,
  formula,
  badge
}: MetricCardProps) {
  const isMissing = value === null || value === undefined;

  const formattedValue = isMissing
    ? 'Not Disclosed'
    : typeof value === 'number'
    ? value >= 1_000_000
      ? `${(value / 1_000_000).toFixed(1)}M`
      : value >= 1_000
      ? `${(value / 1_000).toFixed(1)}K`
      : value.toLocaleString()
    : value;

  return (
    <div className="p-5 rounded-2xl bg-[#12121a] border border-[#20202e] hover:border-red-500/25 transition-all duration-200 group relative">
      <div className="flex items-center justify-between mb-3">
        <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider">
          {label}
        </span>
        <div className={`p-2 rounded-xl bg-zinc-900 border border-zinc-800/80 ${color} group-hover:scale-110 transition-transform`}>
          <Icon className="w-4 h-4" />
        </div>
      </div>

      <div className="flex items-baseline gap-2">
        <div className={`text-2xl sm:text-3xl font-extrabold tracking-tight ${
          isMissing ? 'text-zinc-500 text-lg sm:text-xl font-medium italic' : 'text-white'
        }`}>
          {formattedValue}
        </div>
        {badge && (
          <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-red-950/60 border border-red-500/30 text-red-400">
            {badge}
          </span>
        )}
      </div>

      {formula ? (
        <div className="mt-2.5 pt-2.5 border-t border-zinc-800/60 text-[11px] text-zinc-400 font-mono truncate" title={formula}>
          <span className="text-zinc-500">Formula: </span>{formula}
        </div>
      ) : subtitle ? (
        <p className="mt-2 text-xs text-zinc-400 leading-tight">
          {subtitle}
        </p>
      ) : (
        <p className="mt-2 text-xs text-zinc-400 leading-tight">
          Verified platform metric.
        </p>
      )}
    </div>
  );
}
