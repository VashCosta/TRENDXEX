'use client';

import React, { useState } from 'react';
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from 'recharts';
import { DailyAggregatedMetric } from '@/lib/types';

interface EngagementChartProps {
  data: DailyAggregatedMetric[];
}

export function EngagementChart({ data }: EngagementChartProps) {
  const [metricMode, setMetricMode] = useState<'reach' | 'engagement'>('reach');

  if (data.length === 0) {
    return (
      <div className="h-72 rounded-2xl bg-[#121217] border border-[#22222d] flex flex-col items-center justify-center p-6 text-center">
        <p className="text-zinc-400 text-sm font-medium">No activity in selected timeframe</p>
        <p className="text-zinc-500 text-xs mt-1">Try expanding the date range filter</p>
      </div>
    );
  }

  // Format date labels e.g. "Oct 12"
  const formattedData = data.map((d) => {
    const parts = d.date.split('-');
    const label = parts.length === 3 ? `${parts[1]}/${parts[2]}` : d.date;
    return {
      ...d,
      displayDate: label,
    };
  });

  return (
    <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40">
      {/* Header with Title and Mode Switcher */}
      <div className="flex flex-wrap items-center justify-between gap-3 mb-6">
        <div>
          <h2 className="text-base font-bold text-white tracking-tight">Performance Trajectory</h2>
          <p className="text-xs text-zinc-400">
            {metricMode === 'reach'
              ? 'Daily organic reach across all published media'
              : 'Configured engagement rate: (likes + comments + shares + saves) / reach * 100'}
          </p>
        </div>

        <div className="flex items-center gap-1 p-1 bg-zinc-900 border border-zinc-800 rounded-xl text-xs">
          <button
            type="button"
            onClick={() => setMetricMode('reach')}
            className={`px-3 py-1 rounded-lg font-medium transition-colors ${
              metricMode === 'reach'
                ? 'bg-red-600 text-white shadow-sm'
                : 'text-zinc-400 hover:text-zinc-200'
            }`}
          >
            Organic Reach
          </button>
          <button
            type="button"
            onClick={() => setMetricMode('engagement')}
            className={`px-3 py-1 rounded-lg font-medium transition-colors ${
              metricMode === 'engagement'
                ? 'bg-rose-600 text-white shadow-sm'
                : 'text-zinc-400 hover:text-zinc-200'
            }`}
          >
            Engagement Rate (%)
          </button>
        </div>
      </div>

      {/* Chart Canvas */}
      <div className="h-68 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={formattedData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
            <defs>
              <linearGradient id="reachGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#ef4444" stopOpacity={0.35} />
                <stop offset="95%" stopColor="#ef4444" stopOpacity={0} />
              </linearGradient>
              <linearGradient id="engGradient" x1="0" y1="0" x2="0" y2="1">
                <stop offset="5%" stopColor="#f43f5e" stopOpacity={0.35} />
                <stop offset="95%" stopColor="#f43f5e" stopOpacity={0} />
              </linearGradient>
            </defs>

            <CartesianGrid strokeDasharray="3 3" stroke="#22222d" vertical={false} />
            <XAxis
              dataKey="displayDate"
              stroke="#52525b"
              fontSize={11}
              tickLine={false}
              axisLine={{ stroke: '#272732' }}
            />
            <YAxis
              stroke="#52525b"
              fontSize={11}
              tickLine={false}
              axisLine={false}
              tickFormatter={(val) => (metricMode === 'reach' ? `${(val / 1000).toFixed(0)}k` : `${val}%`)}
            />
            <Tooltip
              content={({ active, payload }) => {
                if (active && payload && payload.length) {
                  const dataPoint = payload[0].payload as DailyAggregatedMetric;
                  return (
                    <div className="bg-[#181822] border border-zinc-700 p-3 rounded-xl shadow-2xl text-xs space-y-1">
                      <p className="font-semibold text-zinc-300">{dataPoint.date}</p>
                      <p className="text-red-400 font-bold">
                        Reach: {dataPoint.reach.toLocaleString()}
                      </p>
                      <p className="text-rose-400 font-bold">
                        Engagement Rate: {dataPoint.avgEngagementRate}%
                      </p>
                      <div className="pt-1 border-t border-zinc-800 text-[11px] text-zinc-400 space-y-0.5">
                        <p>Likes: {dataPoint.likes.toLocaleString()} | Comments: {dataPoint.comments}</p>
                        <p>Shares: {dataPoint.shares} | Saves: {dataPoint.saves}</p>
                      </div>
                    </div>
                  );
                }
                return null;
              }}
            />
            <Area
              type="monotone"
              dataKey={metricMode === 'reach' ? 'reach' : 'avgEngagementRate'}
              stroke={metricMode === 'reach' ? '#ef4444' : '#f43f5e'}
              strokeWidth={2.5}
              fillOpacity={1}
              fill={`url(#${metricMode === 'reach' ? 'reachGradient' : 'engGradient'})`}
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
