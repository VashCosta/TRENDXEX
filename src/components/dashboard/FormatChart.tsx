'use client';

import React from 'react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Cell,
} from 'recharts';
import { FormatPerformance } from '@/lib/analytics';

interface FormatChartProps {
  data: FormatPerformance[];
}

export function FormatChart({ data }: FormatChartProps) {
  const colors = ['#ef4444', '#f43f5e', '#fb7185', '#fda4af'];

  if (data.length === 0) {
    return (
      <div className="h-72 rounded-2xl bg-[#121217] border border-[#22222d] flex items-center justify-center p-6 text-center text-xs text-zinc-400">
        No format breakdown data
      </div>
    );
  }

  return (
    <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40">
      <div className="mb-4">
        <h2 className="text-base font-bold text-white tracking-tight">Format Performance</h2>
        <p className="text-xs text-zinc-400">Comparative reach & engagement by media format</p>
      </div>

      <div className="h-68 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={data} margin={{ top: 10, right: 10, left: -15, bottom: 0 }}>
            <CartesianGrid strokeDasharray="3 3" stroke="#22222d" vertical={false} />
            <XAxis
              dataKey="label"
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
              tickFormatter={(v) => `${(v / 1000).toFixed(0)}k`}
            />
            <Tooltip
              content={({ active, payload }) => {
                if (active && payload && payload.length) {
                  const item = payload[0].payload as FormatPerformance;
                  return (
                    <div className="bg-[#181822] border border-zinc-700 p-3 rounded-xl shadow-xl text-xs space-y-1">
                      <p className="font-bold text-white">{item.label}</p>
                      <p className="text-red-400 font-semibold">Total Reach: {item.totalReach.toLocaleString()}</p>
                      <p className="text-rose-400 font-semibold">Avg Engagement: {item.avgEngagementRate}%</p>
                      <p className="text-zinc-300">Avg Saves: {item.avgSaves.toLocaleString()} / post</p>
                      <p className="text-zinc-400 text-[11px] pt-1 border-t border-zinc-800">
                        {item.count} posts published
                      </p>
                    </div>
                  );
                }
                return null;
              }}
            />
            <Bar dataKey="totalReach" radius={[8, 8, 0, 0]}>
              {data.map((_, index) => (
                <Cell key={`cell-${index}`} fill={colors[index % colors.length]} />
              ))}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>
    </div>
  );
}
