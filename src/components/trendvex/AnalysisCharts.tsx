'use client';

import React from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  Cell,
  PieChart,
  Pie
} from 'recharts';
import { MetricsData, SentimentBreakdown } from '@/types/trendvex';

interface AnalysisChartsProps {
  metrics: MetricsData;
  sentiment: SentimentBreakdown;
}

export function AnalysisCharts({ metrics, sentiment }: AnalysisChartsProps) {
  // Interaction distribution data
  const interactionData = [
    { name: 'Likes', count: metrics.likes || 0, color: '#ef4444' },
    { name: 'Comments', count: metrics.comments || 0, color: '#8b5cf6' },
    { name: 'Shares', count: metrics.shares || metrics.reposts || 0, color: '#3b82f6' }
  ].filter(d => d.count > 0);

  const sentimentData = [
    { name: 'Positive', value: sentiment.positive || 0, color: '#10b981' },
    { name: 'Neutral', value: sentiment.neutral || 0, color: '#64748b' },
    { name: 'Critical', value: sentiment.negative || 0, color: '#ef4444' }
  ].filter(d => d.value > 0);

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
      {/* Interaction Distribution Bar Chart */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-4">
        <div>
          <h4 className="text-sm font-bold text-white flex items-center justify-between">
            <span>Interaction Distribution</span>
            <span className="text-xs font-mono text-zinc-400">Total: {((metrics.likes || 0) + (metrics.comments || 0) + (metrics.shares || metrics.reposts || 0)).toLocaleString()}</span>
          </h4>
          <p className="text-xs text-zinc-400 mt-0.5">
            Breakdown of active viewer engagements across reactions, textual comments, and shares.
          </p>
        </div>

        {interactionData.length > 0 ? (
          <div className="h-56 w-full pt-2">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={interactionData} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <XAxis
                  dataKey="name"
                  stroke="#52525b"
                  fontSize={11}
                  tickLine={false}
                  axisLine={{ stroke: '#272738' }}
                />
                <YAxis
                  stroke="#52525b"
                  fontSize={11}
                  tickLine={false}
                  axisLine={{ stroke: '#272738' }}
                  tickFormatter={(val) => val >= 1000 ? `${(val / 1000).toFixed(0)}k` : val}
                />
                <Tooltip
                  cursor={{ fill: 'rgba(255, 255, 255, 0.03)' }}
                  contentStyle={{
                    backgroundColor: '#181822',
                    borderColor: '#2e2e42',
                    borderRadius: '12px',
                    color: '#fff',
                    fontSize: '12px'
                  }}
                  formatter={(val: any) => [Number(val).toLocaleString(), 'Count']}
                />
                <Bar dataKey="count" radius={[6, 6, 0, 0]}>
                  {interactionData.map((entry, index) => (
                    <Cell key={`cell-${index}`} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        ) : (
          <div className="h-56 flex items-center justify-center text-xs text-zinc-400 italic">
            Interaction breakdown unavailable or values not disclosed.
          </div>
        )}
      </div>

      {/* Sentiment Distribution Pie/Donut Chart */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-4">
        <div>
          <h4 className="text-sm font-bold text-white flex items-center justify-between">
            <span>Sentiment Polarities</span>
            <span className="text-xs font-mono text-zinc-400">{sentiment.sample_size} Sampled</span>
          </h4>
          <p className="text-xs text-zinc-400 mt-0.5">
            Polarity segmentation calculated from caption semantics and accessible audience comments.
          </p>
        </div>

        {sentimentData.length > 0 ? (
          <div className="h-56 w-full flex items-center justify-center">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={sentimentData}
                  cx="50%"
                  cy="50%"
                  innerRadius={50}
                  outerRadius={75}
                  paddingAngle={5}
                  dataKey="value"
                >
                  {sentimentData.map((entry, index) => (
                    <Cell key={`cell-pie-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip
                  contentStyle={{
                    backgroundColor: '#181822',
                    borderColor: '#2e2e42',
                    borderRadius: '12px',
                    color: '#fff',
                    fontSize: '12px'
                  }}
                  formatter={(val: any) => [`${val}%`, 'Share']}
                />
              </PieChart>
            </ResponsiveContainer>
            <div className="flex flex-col gap-2 pl-2 text-xs font-medium shrink-0">
              {sentimentData.map((entry, idx) => (
                <div key={idx} className="flex items-center gap-2">
                  <span className="w-2.5 h-2.5 rounded-full shrink-0" style={{ backgroundColor: entry.color }} />
                  <span className="text-zinc-300">{entry.name}:</span>
                  <span className="font-bold text-white">{entry.value}%</span>
                </div>
              ))}
            </div>
          </div>
        ) : (
          <div className="h-56 flex items-center justify-center text-xs text-zinc-400 italic">
            Audience comments were not accessible via the authorized API.
          </div>
        )}
      </div>
    </div>
  );
}
