import React from 'react';
import { TrendingUp, LucideIcon, Sparkles } from 'lucide-react';

interface MetricCardProps {
  label: string;
  value: number | string | null | undefined;
  icon: LucideIcon;
  color?: string;
  subtitle?: string;
  formula?: string;
  badge?: string;
  trendVelocity?: string;
}

export function MetricCard({
  label,
  value,
  icon: Icon,
  color = 'text-red-500',
  subtitle,
  formula,
  badge,
  trendVelocity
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
    <div className="p-5 rounded-2xl bg-[#111119]/85 border border-[#1e1e2d] hover:border-zinc-700 transition-all duration-300 group relative overflow-hidden hover:shadow-xl hover:shadow-black/60">
      {/* Holographic shimmer on card hover */}
      <div className="absolute inset-0 opacity-0 group-hover:opacity-100 transition-opacity duration-500 pointer-events-none holographic-shimmer" />

      {/* Header: Label + Icon */}
      <div className="flex items-center justify-between mb-3 relative z-10">
        <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider">
          {label}
        </span>
        <div className={`p-2 rounded-xl bg-zinc-900/90 border border-zinc-800/80 ${color} group-hover:scale-110 transition-transform shadow-sm`}>
          <Icon className="w-4 h-4" />
        </div>
      </div>

      {/* Main Metric Value + Trend Velocity Pill */}
      <div className="flex items-baseline gap-2 relative z-10">
        <div className={`text-2xl sm:text-3xl font-extrabold tracking-tight ${
          isMissing ? 'text-zinc-500 text-lg sm:text-xl font-medium italic' : 'text-white'
        }`}>
          {formattedValue}
        </div>
        {badge && (
          <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-red-950/70 border border-red-500/40 text-red-400 font-mono">
            {badge}
          </span>
        )}
      </div>

      {/* Trend Velocity Motion Indicator */}
      {trendVelocity && !isMissing && (
        <div className="mt-2 flex items-center gap-1 text-[11px] font-mono text-emerald-400 font-semibold relative z-10">
          <TrendingUp className="w-3 h-3" />
          <span>{trendVelocity}</span>
        </div>
      )}

      {/* Formula or Subtitle */}
      {formula ? (
        <div className="mt-2.5 pt-2.5 border-t border-zinc-800/60 text-[11px] text-zinc-400 font-mono truncate relative z-10" title={formula}>
          <span className="text-zinc-500">Formula: </span>{formula}
        </div>
      ) : subtitle ? (
        <p className="mt-2 text-xs text-zinc-400 leading-tight relative z-10">
          {subtitle}
        </p>
      ) : (
        <p className="mt-2 text-xs text-zinc-400 leading-tight relative z-10">
          Verified platform metric.
        </p>
      )}
    </div>
  );
}
