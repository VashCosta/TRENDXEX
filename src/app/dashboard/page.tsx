'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import {
  Compass,
  ArrowRight,
  Sparkles,
  BarChart2,
  Clock,
  Layers,
  CheckCircle2,
  AlertCircle,
  ExternalLink,
  ChevronRight,
  TrendingUp,
  Percent,
  RefreshCw,
  Plus
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AppLayout } from '@/components/layout/AppLayout';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';
import { AnalysisRecord, PlatformStatus } from '@/types/trendvex';

export default function DashboardPage() {
  const [analyses, setAnalyses] = useState<AnalysisRecord[]>([]);
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    setLoading(true);
    try {
      const [analysesRes, platformsRes] = await Promise.all([
        fetch('/api/analyses?limit=10'),
        fetch('/api/platforms')
      ]);

      if (analysesRes.ok) {
        const data = await analysesRes.json();
        setAnalyses(data);
      }
      if (platformsRes.ok) {
        const pData = await platformsRes.json();
        setPlatforms(pData);
      }
    } catch (err) {
      console.error('Error fetching dashboard data:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const getPlatformIcon = (platform: string) => {
    switch (platform) {
      case 'youtube':
        return <YouTubeIcon className="w-4 h-4 text-red-500" />;
      case 'instagram':
        return <InstagramIcon className="w-4 h-4 text-pink-500" />;
      case 'x':
        return <XIcon className="w-4 h-4 text-sky-400" />;
      default:
        return <Compass className="w-4 h-4 text-zinc-400" />;
    }
  };

  const getStatusBadge = (status: string, isDemo: boolean) => {
    if (isDemo) {
      return (
        <span className="px-2 py-0.5 rounded-md bg-amber-950/60 border border-amber-500/30 text-[10px] font-bold text-amber-300 font-mono">
          DEMO DATA
        </span>
      );
    }
    switch (status) {
      case 'live_success':
        return (
          <span className="px-2 py-0.5 rounded-md bg-emerald-950/60 border border-emerald-500/30 text-[10px] font-semibold text-emerald-300">
            LIVE VERIFIED
          </span>
        );
      case 'permission_required':
        return (
          <span className="px-2 py-0.5 rounded-md bg-amber-950/60 border border-amber-500/30 text-[10px] font-semibold text-amber-300">
            AUTH REQUIRED
          </span>
        );
      case 'missing_credentials':
        return (
          <span className="px-2 py-0.5 rounded-md bg-red-950/60 border border-red-500/30 text-[10px] font-semibold text-red-300">
            MISSING KEY
          </span>
        );
      default:
        return (
          <span className="px-2 py-0.5 rounded-md bg-zinc-800 text-[10px] text-zinc-400 capitalize">
            {status.replace(/_/g, ' ')}
          </span>
        );
    }
  };

  return (
    <AppLayout
      title="Analysis Workspace"
      subtitle="Paste any social media URL or inspect previously evaluated content"
      actions={
        <button
          onClick={fetchData}
          className="p-2 rounded-xl bg-zinc-900 border border-zinc-800 hover:text-white text-zinc-400 transition-colors"
          title="Refresh Workspace"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
        </button>
      }
    >
      {/* Quick Input Bar */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] shadow-xl space-y-4">
        <div>
          <h2 className="text-base font-bold text-white flex items-center gap-2">
            <Compass className="w-4 h-4 text-red-500" />
            <span>Analyze New Social URL</span>
          </h2>
          <p className="text-xs text-zinc-400 mt-0.5">
            Automatic detection of YouTube videos/shorts/channels, Instagram posts/reels/profiles, and X posts/profiles.
          </p>
        </div>
        <UrlInputBox size="compact" />
      </div>

      {/* Platform Status Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {platforms.map((p) => {
          const isYt = p.platform === 'youtube';
          const isIg = p.platform === 'instagram';

          return (
            <div
              key={p.platform}
              className="p-4 rounded-xl bg-[#12121a] border border-[#20202e] flex flex-col justify-between space-y-3"
            >
              <div className="flex items-center justify-between">
                <div className="flex items-center gap-2">
                  {getPlatformIcon(p.platform)}
                  <span className="text-xs font-bold text-white uppercase">{p.display_name}</span>
                </div>
                {p.configured ? (
                  <span className="w-2 h-2 rounded-full bg-emerald-400" title="Configured" />
                ) : (
                  <span className="w-2 h-2 rounded-full bg-amber-400" title="Missing configuration" />
                )}
              </div>
              <p className="text-[11px] text-zinc-400 leading-tight">
                {p.status_message}
              </p>
              <Link
                href="/settings"
                className="text-[10px] font-semibold text-red-400 hover:text-red-300 flex items-center gap-1 transition-colors"
              >
                <span>View Integration Config</span>
                <ChevronRight className="w-3 h-3" />
              </Link>
            </div>
          );
        })}
      </div>

      {/* Recent Analyses Table */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-base font-bold text-white flex items-center gap-2">
              <Clock className="w-4 h-4 text-violet-400" />
              <span>Recent Content Intelligence Reports</span>
            </h3>
            <p className="text-xs text-zinc-400 mt-0.5">
              Saved URL analyses with verified metrics, audience reaction distributions, and recommendations.
            </p>
          </div>
          <Link
            href="/history"
            className="text-xs text-zinc-400 hover:text-white font-medium flex items-center gap-1 transition-colors"
          >
            <span>View All History</span>
            <ChevronRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {analyses.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-zinc-800 text-zinc-500 font-semibold uppercase tracking-wider text-[10px]">
                <tr>
                  <th className="py-3 px-4">Content</th>
                  <th className="py-3 px-3">Platform</th>
                  <th className="py-3 px-3">Status</th>
                  <th className="py-3 px-3">Engagement</th>
                  <th className="py-3 px-3">Sentiment</th>
                  <th className="py-3 px-4 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-800/60">
                {analyses.map((item) => (
                  <tr key={item.id} className="hover:bg-zinc-900/40 transition-colors group">
                    <td className="py-3 px-4 max-w-xs sm:max-w-md">
                      <div className="flex items-center gap-3">
                        {item.thumbnail_url ? (
                          /* eslint-disable-next-line @next/next/no-img-element */
                          <img
                            src={item.thumbnail_url}
                            alt=""
                            className="w-10 h-10 rounded-lg object-cover bg-zinc-800 shrink-0 border border-zinc-700/60"
                          />
                        ) : (
                          <div className="w-10 h-10 rounded-lg bg-zinc-800 flex items-center justify-center shrink-0 border border-zinc-700/60 text-zinc-500">
                            {getPlatformIcon(item.platform)}
                          </div>
                        )}
                        <div className="min-w-0">
                          <Link
                            href={`/analysis/${item.id}`}
                            className="font-bold text-white hover:text-red-400 transition-colors truncate block text-xs sm:text-sm"
                          >
                            {item.title || item.normalized_url}
                          </Link>
                          <span className="text-[11px] text-zinc-400 block truncate">
                            {item.creator || 'Unknown creator'} &bull; <span className="capitalize">{item.content_type}</span>
                          </span>
                        </div>
                      </div>
                    </td>
                    <td className="py-3 px-3">
                      <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded bg-zinc-800/80 border border-zinc-700/60 text-zinc-300 capitalize text-[11px] font-medium">
                        {getPlatformIcon(item.platform)}
                        {item.platform}
                      </span>
                    </td>
                    <td className="py-3 px-3">
                      {getStatusBadge(item.retrieval_status, item.is_demo)}
                    </td>
                    <td className="py-3 px-3 font-mono font-semibold text-zinc-200">
                      {item.metrics?.engagement_rate !== null && item.metrics?.engagement_rate !== undefined ? (
                        <span className="text-emerald-400">{item.metrics.engagement_rate}%</span>
                      ) : (
                        <span className="text-zinc-500 italic">N/A</span>
                      )}
                    </td>
                    <td className="py-3 px-3">
                      {item.sentiment?.sample_size > 0 ? (
                        <span className="text-[11px] text-zinc-300 font-medium capitalize">
                          {item.sentiment.comments_sentiment?.replace(/_/g, ' ')}
                        </span>
                      ) : (
                        <span className="text-zinc-500 text-[11px] italic">No comments</span>
                      )}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <Link
                        href={`/analysis/${item.id}`}
                        className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg bg-zinc-900 border border-zinc-700/80 hover:border-red-500/40 text-xs font-semibold text-white transition-all group-hover:bg-red-950/40"
                      >
                        <span>View</span>
                        <ChevronRight className="w-3.5 h-3.5 text-red-400" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="py-12 text-center text-zinc-500 space-y-3">
            <p className="text-sm">No analysis reports created yet.</p>
            <p className="text-xs text-zinc-400">
              Paste any YouTube, Instagram, or X link above to generate your first intelligence report.
            </p>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
