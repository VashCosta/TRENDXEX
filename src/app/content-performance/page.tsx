'use client';

import React, { useMemo, useState } from 'react';
import Link from 'next/link';
import {
  Search,
  ExternalLink,
  RefreshCw,
  AlertTriangle,
  RotateCcw,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { useAuth } from '@/components/auth/AuthContext';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { EditorialScanStrip } from '@/components/trendvex/EditorialTelemetryPanel';
import { filterAnalyses } from '@/lib/useTrendvexData';

type SortOption = 'latest' | 'views' | 'engagement' | 'likes';

export default function ContentPerformancePage() {
  const {
    analyses,
    loading,
    syncing,
    error,
    dateRange,
    setDateRange,
    platformFilter,
    setPlatformFilter,
    accountFilter,
    setAccountFilter,
    refresh,
  } = useWorkspace();
  const { user, openAuthModal } = useAuth();
  const [search, setSearch] = useState('');
  const [sortBy, setSortBy] = useState<SortOption>('latest');

  const items = useMemo(() => {
    const q = search.trim().toLowerCase();
    const scoped = filterAnalyses(analyses, dateRange, platformFilter).filter((item) => {
      if (accountFilter !== 'all' && (item.creator || 'Unknown creator') !== accountFilter) {
        return false;
      }
      if (!q) return true;
      return (
        (item.title || '').toLowerCase().includes(q) ||
        (item.creator || '').toLowerCase().includes(q) ||
        item.normalized_url.toLowerCase().includes(q)
      );
    });

    return [...scoped].sort((a, b) => {
      if (sortBy === 'views') return (b.metrics?.views ?? -1) - (a.metrics?.views ?? -1);
      if (sortBy === 'engagement') return (b.metrics?.engagement_rate ?? -1) - (a.metrics?.engagement_rate ?? -1);
      if (sortBy === 'likes') return (b.metrics?.likes ?? -1) - (a.metrics?.likes ?? -1);
      return new Date(b.created_at).getTime() - new Date(a.created_at).getTime();
    });
  }, [analyses, dateRange, platformFilter, accountFilter, search, sortBy]);

  const stats = useMemo(() => {
    const viewVals = items
      .map((i) => i.metrics?.views)
      .filter((v): v is number => typeof v === 'number' && Number.isFinite(v));
    const engVals = items
      .map((i) => i.metrics?.engagement_rate)
      .filter((v): v is number => typeof v === 'number' && Number.isFinite(v));
    const avgViews = viewVals.length
      ? Math.round(viewVals.reduce((a, b) => a + b, 0) / viewVals.length)
      : null;
    const avgEng = engVals.length
      ? Math.round((engVals.reduce((a, b) => a + b, 0) / engVals.length) * 100) / 100
      : null;
    return { total: items.length, avgViews, avgEng, viewCount: viewVals.length };
  }, [items]);

  const hasFilters =
    Boolean(search.trim()) ||
    dateRange !== 'all' ||
    platformFilter !== 'all' ||
    accountFilter !== 'all';

  const resetAllFilters = () => {
    setSearch('');
    setDateRange('all');
    setPlatformFilter('all');
    setAccountFilter('all');
    setSortBy('latest');
  };

  const getPlatformIcon = (p: string) => {
    if (p === 'youtube') return <YouTubeIcon className="w-4 h-4 text-rose-400" />;
    if (p === 'x') return <XIcon className="w-4 h-4 text-cyan-300" />;
    return null;
  };

  return (
    <AppLayout
      title="Check a Post"
      subtitle="Paste any YouTube or X link and see how well your posts are doing"
      actions={
        <button
          type="button"
          onClick={() => refresh(false)}
          disabled={loading || syncing}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white/8 border border-white/15 hover:border-pink-400/45 text-xs font-medium text-white cursor-pointer disabled:opacity-50 transition-colors"
        >
          <RefreshCw className={`w-3.5 h-3.5 text-cyan-300 ${loading || syncing ? 'animate-spin' : ''}`} />
          <span className="hidden sm:inline">{syncing ? 'Syncing' : 'Refresh'}</span>
        </button>
      }
    >
      {/* Editorial Hover-Scan Summary Strip */}
      <EditorialScanStrip
        items={[
          {
            eyebrow: 'Posts Saved',
            value: String(stats.total),
            unit: stats.total === 1 ? 'post' : 'posts',
            label: 'Your YouTube and X links in this view',
            scanCode: 'SAVED',
          },
          {
            eyebrow: stats.avgViews !== null ? 'Average Views' : 'YouTube Posts',
            value:
              stats.avgViews !== null
                ? stats.avgViews.toLocaleString()
                : String(items.filter((i) => i.platform === 'youtube').length),
            unit: stats.avgViews !== null ? 'views' : 'saved',
            label:
              stats.viewCount > 0
                ? `Across ${stats.viewCount} post(s) with public views`
                : 'YouTube channels & videos checked',
            scanCode: stats.avgViews !== null ? 'VIEWS' : 'YOUTUBE',
          },
          {
            eyebrow: stats.avgEng !== null ? 'Reactions' : 'X Posts',
            value:
              stats.avgEng !== null
                ? String(stats.avgEng)
                : String(items.filter((i) => i.platform === 'x').length),
            unit: stats.avgEng !== null ? '%' : 'saved',
            label:
              stats.avgEng !== null
                ? 'How often viewers liked, replied, or shared'
                : 'X profiles & posts checked',
            scanCode: stats.avgEng !== null ? 'LIKES' : 'X POSTS',
          },
        ]}
      />

      {/* New Content URL Analyzer */}
      <section id="analyze" className="tvx-telemetry-panel p-6 space-y-3">
        <div className="tvx-telemetry-sheen" aria-hidden="true" />
        <div className="relative z-10 space-y-3">
          <div>
            <h2 className="tvx-editorial-heading text-2xl text-white">Check a New Link</h2>
            <p className="tvx-editorial-sans text-xs text-slate-300">
              Paste a YouTube or X link to see views, likes, and simple tips to do better.
            </p>
          </div>
          <UrlInputBox size="compact" />
        </div>
      </section>

      {/* Search & Sort Bar */}
      <div className="dash-card p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by title, creator, or link..."
            className="w-full liquid-glass-input rounded-xl pl-9 pr-3 py-2 text-xs"
          />
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {hasFilters && (
            <button
              type="button"
              onClick={resetAllFilters}
              className="inline-flex items-center gap-1 px-3 py-2 rounded-xl bg-white/6 border border-white/15 hover:border-pink-400/40 text-xs text-slate-200 cursor-pointer transition-colors"
            >
              <RotateCcw className="w-3 h-3" />
              <span>Reset</span>
            </button>
          )}
          <span className="text-[11px] font-mono text-slate-300 tvx-tabular">
            {items.length} item(s)
          </span>
          <select
            value={sortBy}
            onChange={(e) => setSortBy(e.target.value as SortOption)}
            aria-label="Sort content"
            className="liquid-glass-input rounded-xl px-3 py-2 text-xs"
          >
            <option value="latest">Sort: Latest</option>
            <option value="views">Sort: Views</option>
            <option value="engagement">Sort: Engagement Rate</option>
            <option value="likes">Sort: Likes</option>
          </select>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-2xl bg-rose-500/12 border border-rose-400/30 flex items-center justify-between gap-3 text-xs text-rose-200">
          <div className="flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-rose-400 shrink-0" />
            <span>{error}</span>
          </div>
          <button
            type="button"
            onClick={() => refresh(false)}
            className="px-3 py-1 rounded-lg bg-white/10 hover:bg-white/20 text-white font-semibold cursor-pointer"
          >
            Retry
          </button>
        </div>
      )}

      {/* Content Cards */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="tvx-tile-card p-5 h-44 animate-pulse" />
          ))}
        </div>
      ) : items.length > 0 ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {items.map((item) => {
            const m = item.metrics || {};
            const hook = item.content_intelligence?.hook_clarity?.clarity_rating;
            return (
              <div
                key={item.id}
                className="tvx-tile-card p-5 flex flex-col justify-between space-y-4"
              >
                <div className="flex items-start gap-3.5">
                  {item.thumbnail_url ? (
                    /* eslint-disable-next-line @next/next/no-img-element */
                    <img
                      src={item.thumbnail_url}
                      alt=""
                      className="w-16 h-16 rounded-xl object-cover bg-black/40 border border-white/15 shrink-0"
                    />
                  ) : (
                    <div className="tvx-tile-icon !w-16 !h-16 shrink-0">
                      {getPlatformIcon(item.platform)}
                    </div>
                  )}

                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                      <span className="inline-flex items-center gap-1 text-white font-medium capitalize">
                        {getPlatformIcon(item.platform)}
                        {item.platform === 'x' ? 'X' : item.platform} &middot; {item.content_type}
                      </span>
                      {item.is_demo ? (
                        <span className="px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-400/30 text-amber-200 text-[10px]">
                          Sample Data
                        </span>
                      ) : item.retrieval_status === 'live_success' ? (
                        <span className="px-2 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-400/30 text-cyan-200 text-[10px]">
                          Live Data
                        </span>
                      ) : (
                        <span className="px-2 py-0.5 rounded-full bg-white/8 text-slate-200 text-[10px]">
                          Post Details
                        </span>
                      )}
                    </div>

                    <Link
                      href={`/analysis/${item.id}`}
                      className="text-sm font-semibold text-white hover:text-pink-200 transition-colors line-clamp-2 block"
                    >
                      {item.title || item.normalized_url}
                    </Link>

                    <div className="text-xs text-slate-400 truncate">
                      {item.creator || 'Unknown creator'}
                    </div>
                  </div>
                </div>

                {m.views != null || m.likes != null || m.engagement_rate != null ? (
                  <div className="grid grid-cols-3 gap-2 pt-3 border-t border-white/10 text-xs">
                    {m.views != null && (
                      <div>
                        <span className="text-[11px] text-slate-400 block">Views</span>
                        <span className="tvx-tabular font-semibold text-white">
                          {m.views.toLocaleString()}
                        </span>
                      </div>
                    )}
                    {m.likes != null && (
                      <div>
                        <span className="text-[11px] text-slate-400 block">Likes</span>
                        <span className="tvx-tabular font-semibold text-white">
                          {m.likes.toLocaleString()}
                        </span>
                      </div>
                    )}
                    {m.engagement_rate != null && (
                      <div>
                        <span className="text-[11px] text-slate-400 block">Reactions</span>
                        <span className="tvx-tabular font-semibold text-cyan-300">
                          {m.engagement_rate}%
                        </span>
                      </div>
                    )}
                  </div>
                ) : (
                  <div className="grid grid-cols-3 gap-2 pt-3 border-t border-white/10 text-xs">
                    <div>
                      <span className="text-[11px] text-slate-400 block">Opening</span>
                      <span className="font-semibold text-white truncate block">
                        {hook || 'Checked'}
                      </span>
                    </div>
                    <div>
                      <span className="text-[11px] text-slate-400 block">Easy to Read</span>
                      <span className="font-semibold text-violet-200 truncate block">
                        {item.content_intelligence?.caption_readability?.reading_ease_score
                          ? `${item.content_intelligence.caption_readability.reading_ease_score}/100`
                          : 'Good'}
                      </span>
                    </div>
                    <div>
                      <span className="text-[11px] text-slate-400 block">Tags</span>
                      <span className="font-semibold text-cyan-300 truncate block">
                        {item.content_intelligence?.hashtags?.length ?? 0} found
                      </span>
                    </div>
                  </div>
                )}

                <div className="flex flex-wrap items-center justify-between gap-2 pt-2.5 border-t border-white/10 text-xs">
                  <span className="text-[11px] text-slate-400 truncate">
                    {hook ? `Opening clarity: ${hook}` : 'Full copy notes inside report'}
                  </span>
                  <div className="flex items-center gap-2 shrink-0">
                    <Link
                      href={`/analysis/${item.id}`}
                      className="inline-flex items-center gap-1 text-cyan-300 hover:text-pink-200 font-semibold transition-colors"
                    >
                      <span>Open</span>
                      <ExternalLink className="w-3 h-3" />
                    </Link>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      ) : (
        <div className="tvx-tile-card p-12 text-center space-y-3">
          <h3 className="tvx-editorial-heading text-2xl text-white">No content found here yet</h3>
          <p className="text-xs text-slate-300 max-w-md mx-auto">
            {!user
              ? 'Reason: Sign in so we can load the YouTube and X links saved under your account.'
              : hasFilters
                ? 'Reason: Your current search or filter settings do not match any saved posts.'
                : 'Reason: No YouTube or X link has been analysed under your account yet. Paste one above to start.'}
          </p>
          <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
            {!user && (
              <button
                type="button"
                onClick={() => openAuthModal('login')}
                className="px-4 py-2 rounded-xl ig-gradient-bg text-white text-xs font-semibold cursor-pointer"
              >
                Sign In
              </button>
            )}
            {hasFilters && (
              <button
                type="button"
                onClick={resetAllFilters}
                className="px-4 py-2 rounded-xl bg-white/10 border border-white/20 text-white text-xs font-semibold cursor-pointer"
              >
                Reset Filters
              </button>
            )}
          </div>
        </div>
      )}
    </AppLayout>
  );
}
