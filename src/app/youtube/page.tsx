'use client';

import React, { useMemo, useState } from 'react';
import Link from 'next/link';
import {
  Users,
  Eye,
  ThumbsUp,
  Percent,
  ExternalLink,
  Info,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';
import { YouTubeIcon } from '@/components/trendvex/PlatformIcons';
import { filterAnalyses, computeDashboardSummary } from '@/lib/useTrendvexData';

export default function YouTubeAnalyticsPage() {
  const { analyses, platforms, loading, dateRange, accountFilter, refresh } = useWorkspace();
  const [typeFilter, setTypeFilter] = useState<'all' | 'video' | 'short' | 'channel'>('all');

  const ytStatus = platforms.find((p) => p.platform === 'youtube');

  const ytRecords = useMemo(() => {
    const base = filterAnalyses(analyses, dateRange, 'youtube');
    return base.filter((r) => {
      if (accountFilter !== 'all' && r.creator !== accountFilter) return false;
      if (typeFilter !== 'all' && r.content_type !== typeFilter) return false;
      return true;
    });
  }, [analyses, dateRange, accountFilter, typeFilter]);

  const summary = useMemo(() => computeDashboardSummary(ytRecords), [ytRecords]);

  const comparisonData = useMemo(() => {
    return ytRecords
      .filter((r) => r.metrics?.views != null)
      .slice(0, 8)
      .map((r) => ({
        name: (r.title || r.content_id || 'Video').slice(0, 18),
        views: r.metrics?.views ?? 0,
        likes: r.metrics?.likes ?? 0,
        comments: r.metrics?.comments ?? 0,
      }));
  }, [ytRecords]);

  return (
    <AppLayout
      title="YouTube"
      subtitle="See how your YouTube videos, Shorts, and channels are performing"
    >
      {/* Connection Status */}
      <div className="saas-card p-4 flex flex-wrap items-center justify-between gap-4 text-xs">
        <div className="flex items-center gap-3">
          <div className="p-2 rounded-lg bg-[#0D1422] border border-slate-800">
            <YouTubeIcon className="w-5 h-5 text-red-500" />
          </div>
          <div>
            <div className="font-semibold text-[#F8FAFC]">
              YouTube:{' '}
              <span className={ytStatus?.configured ? 'text-[#36D6D0]' : 'text-amber-300'}>
                {ytStatus?.configured ? 'Ready' : 'Not Connected'}
              </span>
            </div>
            <div className="text-[#94A3B8]">
              Shows public views, likes, comments, and subscriber counts for any public YouTube video or channel.
            </div>
          </div>
        </div>
      </div>

      {/* KPIs */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="saas-card p-5 space-y-1.5">
          <div className="flex items-center justify-between text-xs text-[#94A3B8]">
            <span>Channel Subscribers</span>
            <Users className="w-4 h-4 text-[#5B8CFF]" />
          </div>
          <div className={`text-2xl font-bold ${summary.totalFollowers === null ? 'text-slate-500 text-lg' : 'text-[#F8FAFC]'}`}>
            {summary.totalFollowers !== null ? summary.totalFollowers.toLocaleString() : 'Unavailable'}
          </div>
          <p className="text-[11px] text-[#94A3B8]">Analyze a `@handle` or channel URL to retrieve subscribers</p>
        </div>

        <div className="saas-card p-5 space-y-1.5">
          <div className="flex items-center justify-between text-xs text-[#94A3B8]">
            <span>Video Views</span>
            <Eye className="w-4 h-4 text-[#8B5CF6]" />
          </div>
          <div className={`text-2xl font-bold ${summary.totalViews === null ? 'text-slate-500 text-lg' : 'text-[#F8FAFC]'}`}>
            {summary.totalViews !== null ? summary.totalViews.toLocaleString() : 'Unavailable'}
          </div>
          <p className="text-[11px] text-[#94A3B8]">Verified across analyzed YouTube records</p>
        </div>

        <div className="saas-card p-5 space-y-1.5">
          <div className="flex items-center justify-between text-xs text-[#94A3B8]">
            <span>Likes &amp; Comments</span>
            <ThumbsUp className="w-4 h-4 text-[#36D6D0]" />
          </div>
          <div className={`text-2xl font-bold ${summary.totalEngagements === null ? 'text-slate-500 text-lg' : 'text-[#F8FAFC]'}`}>
            {summary.totalEngagements !== null ? summary.totalEngagements.toLocaleString() : 'Unavailable'}
          </div>
          <p className="text-[11px] text-[#94A3B8]">Public interactions (shares not disclosed by v3 API)</p>
        </div>

        <div className="saas-card p-5 space-y-1.5">
          <div className="flex items-center justify-between text-xs text-[#94A3B8]">
            <span>Engagement Rate</span>
            <Percent className="w-4 h-4 text-[#36D6D0]" />
          </div>
          <div className={`text-2xl font-bold ${summary.engagementRate === null ? 'text-slate-500 text-lg' : 'text-[#36D6D0]'}`}>
            {summary.engagementRate !== null ? `${summary.engagementRate}%` : 'Unavailable'}
          </div>
          <p className="text-[11px] text-[#94A3B8]">(Likes + Comments) &divide; Views &times; 100</p>
        </div>
      </div>

      {/* Analyze YouTube URL */}
      <div className="saas-card p-5 space-y-3">
        <div>
          <h2 className="text-sm font-semibold text-[#F8FAFC]">Analyze YouTube Video, Short, or Channel</h2>
          <p className="text-xs text-[#94A3B8]">Supports `youtube.com/watch?v=...`, `youtube.com/shorts/...`, `youtu.be/...`, and `@channel`.</p>
        </div>
        <UrlInputBox size="compact" onSuccess={() => refresh(false)} />
      </div>

      {/* Comparison Chart */}
      {comparisonData.length > 0 && (
        <div className="saas-card p-5 space-y-4">
          <div>
            <h2 className="text-sm font-semibold text-[#F8FAFC]">Public Video &amp; Channel View Comparison</h2>
            <p className="text-xs text-[#94A3B8]">Comparing verified view counts across recent analyses</p>
          </div>
          <div className="h-60 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={comparisonData} margin={{ top: 10, right: 10, left: -15, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="rgba(148,163,184,0.12)" vertical={false} />
                <XAxis dataKey="name" stroke="#94A3B8" fontSize={11} tickLine={false} />
                <YAxis
                  stroke="#94A3B8"
                  fontSize={11}
                  tickLine={false}
                  axisLine={false}
                  tickFormatter={(v) => (v >= 1000 ? `${Math.round(v / 1000)}k` : String(v))}
                />
                <Tooltip
                  content={({ active, payload }) => {
                    if (!active || !payload?.length) return null;
                    const d = payload[0].payload;
                    return (
                      <div className="bg-[#0D1422] border border-slate-700 rounded-lg p-3 text-xs space-y-1">
                        <div className="font-semibold text-[#F8FAFC]">{d.name}</div>
                        <div className="text-[#5B8CFF]">Views: {d.views.toLocaleString()}</div>
                        <div className="text-[#36D6D0]">Likes: {d.likes.toLocaleString()}</div>
                        <div className="text-[#94A3B8]">Comments: {d.comments.toLocaleString()}</div>
                      </div>
                    );
                  }}
                />
                <Bar dataKey="views" fill="#5B8CFF" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      {/* Video & Channel Table */}
      <div className="saas-card p-5 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-sm font-semibold text-[#F8FAFC]">Recent YouTube Analyses</h2>
            <p className="text-xs text-[#94A3B8]">{ytRecords.length} record(s)</p>
          </div>
          <div className="inline-flex rounded-lg bg-[#080B14] border border-slate-800 p-0.5 text-xs">
            {(['all', 'video', 'short', 'channel'] as const).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setTypeFilter(t)}
                className={`px-2.5 py-1 rounded-md capitalize cursor-pointer ${
                  typeFilter === t ? 'bg-[#111B2E] text-white' : 'text-[#94A3B8] hover:text-white'
                }`}
              >
                {t}
              </button>
            ))}
          </div>
        </div>

        {loading ? (
          <div className="py-10 text-center text-xs text-[#94A3B8]">Loading YouTube data...</div>
        ) : ytRecords.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-slate-800 text-[#94A3B8] uppercase text-[11px]">
                <tr>
                  <th className="py-2.5 pr-4 font-medium">Title</th>
                  <th className="py-2.5 px-3 font-medium">Format</th>
                  <th className="py-2.5 px-3 font-medium">Source</th>
                  <th className="py-2.5 px-3 font-medium text-right">Views</th>
                  <th className="py-2.5 px-3 font-medium text-right">Likes</th>
                  <th className="py-2.5 px-3 font-medium text-right">Comments</th>
                  <th className="py-2.5 pl-3 font-medium text-right">Audit</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/80">
                {ytRecords.map((rec) => {
                  const m = rec.metrics || {};
                  return (
                    <tr key={rec.id} className="hover:bg-[#0D1422]/60">
                      <td className="py-3 pr-4 max-w-xs">
                        <Link href={`/analysis/${rec.id}`} className="font-medium text-[#F8FAFC] hover:text-[#5B8CFF] line-clamp-1">
                          {rec.title || rec.normalized_url}
                        </Link>
                        <span className="text-[11px] text-[#94A3B8]">{rec.creator}</span>
                      </td>
                      <td className="py-3 px-3 capitalize text-[#94A3B8]">{rec.content_type}</td>
                      <td className="py-3 px-3">
                        {rec.is_demo ? (
                          <span className="px-2 py-0.5 rounded bg-amber-500/10 text-amber-300 text-[10px]">Demo</span>
                        ) : rec.retrieval_status === 'live_success' ? (
                          <span className="px-2 py-0.5 rounded bg-[#36D6D0]/10 text-[#36D6D0] text-[10px]">Live</span>
                        ) : (
                          <span className="px-2 py-0.5 rounded bg-slate-800 text-[#94A3B8] text-[10px] capitalize">
                            {rec.retrieval_status.replace(/_/g, ' ')}
                          </span>
                        )}
                      </td>
                      <td className="py-3 px-3 text-right font-mono">{m.views != null ? m.views.toLocaleString() : 'Unavailable'}</td>
                      <td className="py-3 px-3 text-right font-mono">{m.likes != null ? m.likes.toLocaleString() : 'Unavailable'}</td>
                      <td className="py-3 px-3 text-right font-mono">{m.comments != null ? m.comments.toLocaleString() : 'Unavailable'}</td>
                      <td className="py-3 pl-3 text-right">
                        <Link href={`/analysis/${rec.id}`} className="inline-flex items-center gap-1 text-[#5B8CFF] hover:text-white">
                          <span>Open</span>
                          <ExternalLink className="w-3 h-3" />
                        </Link>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="py-10 text-center text-xs text-[#94A3B8] flex flex-col items-center gap-2">
            <Info className="w-5 h-5 text-slate-600" />
            <span>No YouTube records match the current filter.</span>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
