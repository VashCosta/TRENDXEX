'use client';

import React, { useState, useMemo } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import { FilterBar } from '@/components/dashboard/FilterBar';
import { DEMO_FITNESS_POSTS } from '@/lib/demo-data';
import {
  filterPosts,
  sortPosts,
  calculateKPIs,
  aggregateMetricsByDay,
  aggregateByFormat,
  exportPostsToCSV,
} from '@/lib/analytics';
import { FilterState } from '@/lib/types';
import {
  BarChart,
  Bar,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
} from 'recharts';
import {
  LineChart as LineChartIcon,
  PieChart as PieChartIcon,
  BarChart3,
  Flame,
  ArrowUpRight,
  TrendingUp,
} from 'lucide-react';

export default function AnalyticsPage() {
  const [posts] = useState(DEMO_FITNESS_POSTS);
  const [filters, setFilters] = useState<FilterState>({
    dateRange: '30d',
    platform: 'all',
    format: 'all',
    searchQuery: '',
    sortBy: 'date',
    sortOrder: 'desc',
  });

  const filteredPosts = useMemo(() => filterPosts(posts, filters), [posts, filters]);
  const sortedPosts = useMemo(() => sortPosts(filteredPosts, filters.sortBy, filters.sortOrder), [filteredPosts, filters.sortBy, filters.sortOrder]);
  const kpis = useMemo(() => calculateKPIs(filteredPosts, posts, filters.dateRange), [filteredPosts, posts, filters.dateRange]);
  const dailyMetrics = useMemo(() => aggregateMetricsByDay(filteredPosts), [filteredPosts]);
  const formatMetrics = useMemo(() => aggregateByFormat(filteredPosts), [filteredPosts]);

  // Interaction breakdown for donut chart
  const interactionData = useMemo(() => {
    let likes = 0, comments = 0, shares = 0, saves = 0;
    for (const p of filteredPosts) {
      likes += p.metrics.likes;
      comments += p.metrics.comments;
      shares += p.metrics.shares;
      saves += p.metrics.saves;
    }
    return [
      { name: 'Likes', value: likes, color: '#ef4444' },
      { name: 'Comments', value: comments, color: '#f43f5e' },
      { name: 'Saves (Bookmarks)', value: saves, color: '#fb7185' },
      { name: 'Shares (DMs)', value: shares, color: '#fda4af' },
    ];
  }, [filteredPosts]);

  return (
    <AppLayout
      title="Advanced Analytics Deep Dive"
      subtitle="In-depth multi-dimensional breakdown of engagement, impressions, and format efficacy"
    >
      <FilterBar
        filters={filters}
        onChange={setFilters}
        onExportCsv={() => exportPostsToCSV(sortedPosts)}
        postCount={filteredPosts.length}
      />

      {/* Top Level Summary Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d]">
          <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Total Reach</span>
          <p className="text-2xl font-bold text-white mt-2">{kpis.totalReach.toLocaleString()}</p>
          <p className="text-xs text-zinc-500 mt-1">Unique accounts touched</p>
        </div>
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d]">
          <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Total Impressions</span>
          <p className="text-2xl font-bold text-white mt-2">{kpis.totalImpressions.toLocaleString()}</p>
          <p className="text-xs text-zinc-500 mt-1">
            Avg {kpis.totalReach > 0 ? (kpis.totalImpressions / kpis.totalReach).toFixed(2) : '1'} views per user
          </p>
        </div>
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d]">
          <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Total Interactions</span>
          <p className="text-2xl font-bold text-rose-400 mt-2">{kpis.totalInteractions.toLocaleString()}</p>
          <p className="text-xs text-zinc-500 mt-1">Likes, comments, shares, saves</p>
        </div>
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d]">
          <span className="text-xs font-semibold uppercase tracking-wider text-zinc-400">Avg Engagement Rate</span>
          <p className="text-2xl font-bold text-red-400 mt-2">{kpis.engagementRate}%</p>
          <p className="text-xs text-zinc-500 mt-1">(Interactions / Reach) × 100</p>
        </div>
      </div>

      {/* Charts Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Daily Impressions vs Reach Comparison */}
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40">
          <div className="mb-4">
            <h2 className="text-base font-bold text-white tracking-tight">Reach vs Impressions</h2>
            <p className="text-xs text-zinc-400">Total views against unique user discovery</p>
          </div>
          <div className="h-68 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={dailyMetrics} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#22222d" vertical={false} />
                <XAxis dataKey="date" stroke="#52525b" fontSize={11} tickLine={false} tickFormatter={(d) => d.slice(5)} />
                <YAxis stroke="#52525b" fontSize={11} tickLine={false} axisLine={false} tickFormatter={(v) => `${(v / 1000).toFixed(0)}k`} />
                <Tooltip
                  content={({ active, payload }) => {
                    if (active && payload && payload.length) {
                      const d = payload[0].payload;
                      return (
                        <div className="bg-[#181822] border border-zinc-700 p-3 rounded-xl shadow-xl text-xs space-y-1">
                          <p className="font-bold text-white">{d.date}</p>
                          <p className="text-red-400">Reach: {d.reach.toLocaleString()}</p>
                          <p className="text-rose-400">Impressions: {d.impressions.toLocaleString()}</p>
                        </div>
                      );
                    }
                    return null;
                  }}
                />
                <Line type="monotone" dataKey="impressions" stroke="#f43f5e" strokeWidth={2} dot={false} name="Impressions" />
                <Line type="monotone" dataKey="reach" stroke="#ef4444" strokeWidth={2} dot={false} name="Reach" />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Interaction Breakdown Donut Chart */}
        <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 flex flex-col justify-between">
          <div className="mb-2">
            <h2 className="text-base font-bold text-white tracking-tight">Interaction Distribution</h2>
            <p className="text-xs text-zinc-400">Proportional split across action types</p>
          </div>
          <div className="h-56 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={interactionData}
                  dataKey="value"
                  nameKey="name"
                  cx="50%"
                  cy="50%"
                  innerRadius={55}
                  outerRadius={80}
                  paddingAngle={4}
                >
                  {interactionData.map((entry, index) => (
                    <Cell key={`slice-${index}`} fill={entry.color} />
                  ))}
                </Pie>
                <Tooltip
                  content={({ active, payload }) => {
                    if (active && payload && payload.length) {
                      const item = payload[0].payload;
                      return (
                        <div className="bg-[#181822] border border-zinc-700 p-2.5 rounded-xl shadow-xl text-xs">
                          <span className="font-bold text-white">{item.name}: </span>
                          <span className="text-red-400 font-bold">{item.value.toLocaleString()}</span>
                        </div>
                      );
                    }
                    return null;
                  }}
                />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-2 border-t border-zinc-800/80 text-xs text-center">
            {interactionData.map((item) => (
              <div key={item.name} className="p-2 rounded-xl bg-zinc-900/40 border border-zinc-800">
                <span className="text-[10px] text-zinc-400 block truncate">{item.name}</span>
                <span className="text-xs font-bold text-white mt-0.5 block">{item.value.toLocaleString()}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Comprehensive Raw Snapshot Table */}
      <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-base font-bold text-white tracking-tight">Metrics Ledger</h2>
            <p className="text-xs text-zinc-400">Complete raw record per post for external audit</p>
          </div>
          <button
            type="button"
            onClick={() => exportPostsToCSV(sortedPosts, 'socialpulse-detailed-audit.csv')}
            className="px-3 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:bg-zinc-800 text-xs font-semibold text-zinc-200 transition-colors"
          >
            Download Filtered Audit (.csv)
          </button>
        </div>

        <div className="overflow-x-auto max-h-96">
          <table className="w-full text-left border-collapse text-xs">
            <thead className="sticky top-0 bg-zinc-900 border-b border-zinc-800 text-[10px] font-semibold uppercase tracking-wider text-zinc-400">
              <tr>
                <th className="py-2.5 px-3">Date</th>
                <th className="py-2.5 px-3">Format</th>
                <th className="py-2.5 px-3">Reach</th>
                <th className="py-2.5 px-3">Impressions</th>
                <th className="py-2.5 px-3">Likes</th>
                <th className="py-2.5 px-3">Comments</th>
                <th className="py-2.5 px-3">Shares</th>
                <th className="py-2.5 px-3">Saves</th>
                <th className="py-2.5 px-3">Followers</th>
                <th className="py-2.5 px-3">Eng. Rate</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-zinc-800/60">
              {sortedPosts.map((p) => (
                <tr key={p.id} className="hover:bg-zinc-900/30">
                  <td className="py-2.5 px-3 text-zinc-300 whitespace-nowrap">{p.publishedAt.split('T')[0]}</td>
                  <td className="py-2.5 px-3 uppercase text-[10px] font-bold text-zinc-400">{p.format}</td>
                  <td className="py-2.5 px-3 font-semibold text-white">{p.metrics.reach.toLocaleString()}</td>
                  <td className="py-2.5 px-3 text-zinc-300">{p.metrics.impressions.toLocaleString()}</td>
                  <td className="py-2.5 px-3 text-zinc-300">{p.metrics.likes.toLocaleString()}</td>
                  <td className="py-2.5 px-3 text-zinc-400">{p.metrics.comments}</td>
                  <td className="py-2.5 px-3 text-zinc-400">{p.metrics.shares}</td>
                  <td className="py-2.5 px-3 text-amber-400 font-medium">{p.metrics.saves.toLocaleString()}</td>
                  <td className="py-2.5 px-3 text-emerald-400 font-medium">+{p.metrics.followerGrowth}</td>
                  <td className="py-2.5 px-3 text-rose-400 font-bold">{p.metrics.engagementRate}%</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </AppLayout>
  );
}
