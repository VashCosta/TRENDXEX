'use client';

import React from 'react';
import { LucideIcon, TrendingUp, TrendingDown, Minus } from 'lucide-react';

interface KPICardProps {
  title: string;
  value: string | number;
  delta?: number;
  deltaPeriod?: string;
  icon: LucideIcon;
  subtext?: string;
  isRate?: boolean;
}

export function KPICard({
  title,
  value,
  delta,
  deltaPeriod = 'vs prev period',
  icon: Icon,
  subtext,
  isRate = false,
}: KPICardProps) {
  const isPositive = delta !== undefined && delta > 0;
  const isNegative = delta !== undefined && delta < 0;

  return (
    <div className="relative p-5 rounded-2xl bg-[#121217] border border-[#22222d] hover:border-red-500/30 transition-all duration-200 group shadow-lg shadow-black/40">
      {/* Top Row: Title + Icon */}
      <div className="flex items-center justify-between">
        <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider">
          {title}
        </span>
        <div className="w-8 h-8 rounded-xl bg-zinc-900 border border-zinc-800 flex items-center justify-center text-zinc-300 group-hover:text-red-400 group-hover:border-red-500/20 transition-colors">
          <Icon className="w-4 h-4" />
        </div>
      </div>

      {/* Main Metric Value */}
      <div className="mt-3 flex items-baseline gap-2">
        <span className="text-2xl sm:text-3xl font-extrabold tracking-tight text-white">
          {value}
        </span>
        {isRate && <span className="text-sm font-semibold text-zinc-400">%</span>}
      </div>

      {/* Bottom Row: Delta Pill & Subtext */}
      <div className="mt-3 flex items-center gap-2 flex-wrap text-xs">
        {delta !== undefined && (
          <div
            className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-md font-semibold text-[11px] ${
              isPositive
                ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                : isNegative
                ? 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                : 'bg-zinc-800 text-zinc-400 border border-zinc-700'
            }`}
          >
            {isPositive && <TrendingUp className="w-3 h-3" />}
            {isNegative && <TrendingDown className="w-3 h-3" />}
            {delta === 0 && <Minus className="w-3 h-3" />}
            <span>{isPositive ? `+${delta}%` : `${delta}%`}</span>
          </div>
        )}
        <span className="text-zinc-400 text-[11px]">
          {subtext || deltaPeriod}
        </span>
      </div>
    </div>
  );
}
