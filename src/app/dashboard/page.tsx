'use client';

import React, { useMemo, useRef, useState } from 'react';
import Link from 'next/link';
import {
  FileText,
  ExternalLink,
  Search,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { SameUiAnalysisWorkspace } from '@/components/landing/SameUiAnalysisWorkspace';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { filterAnalyses } from '@/lib/useTrendvexData';

export default function DashboardPage() {
  const {
    analyses,
    loading,
    dateRange,
    platformFilter,
    accountFilter,
  } = useWorkspace();
  const [search, setSearch] = useState('');
  const [selectedRecordId, setSelectedRecordId] = useState<string | null>(null);
  const topRef = useRef<HTMLDivElement | null>(null);

  const results = useMemo(() => {
    const q = search.trim().toLowerCase();
    return filterAnalyses(analyses, dateRange, platformFilter).filter((item) => {
      if (item.platform !== 'youtube' && item.platform !== 'x') return false;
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
  }, [analyses, dateRange, platformFilter, accountFilter, search]);

  const handleOpenSaved = (id: string) => {
    setSelectedRecordId(id);
    topRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  const getPlatformIcon = (platform: string) => {
    if (platform === 'youtube') return <YouTubeIcon className="w-4 h-4 text-rose-400" />;
    return <XIcon className="w-4 h-4 text-cyan-300" />;
  };

  return (
    <AppLayout
      title="Results"
      subtitle="Paste a YouTube or X link and manage your saved results"
      hideGlobalFilters
      actions={
        <Link
          href="/reports"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white border border-indigo-200 hover:border-pink-400 text-xs font-semibold text-indigo-700 shadow-sm transition-all duration-300"
        >
          <FileText className="w-3.5 h-3.5 text-pink-500" />
          <span>Reports</span>
        </Link>
      }
    >
      {/* 100% identical landing-page link analysis & results workspace */}
      <div ref={topRef} className="dash-workspace-glow rounded-3xl">
        <SameUiAnalysisWorkspace
          activationTick={1}
          embedded
          loadRecordId={selectedRecordId}
          onClearLoadedRecord={() => setSelectedRecordId(null)}
        />
      </div>

      {/* Saved Results History — clean spacing & aligned search bar */}
      {results.length > 0 && (
        <section className="space-y-4 pt-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <h2 className="tvx-editorial-heading text-xl text-[#14122b]">
              Saved Results ({results.length})
            </h2>
            <div className="relative w-full sm:w-72">
              <Search className="w-4 h-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search saved results..."
                className="w-full liquid-glass-input rounded-xl pl-9 pr-3 py-2 text-xs"
              />
            </div>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {[1, 2].map((i) => (
                <div key={i} className="tvx-tile-card p-5 h-36 animate-pulse" />
              ))}
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {results.map((item) => {
                const m = item.metrics || {};
                const hook = item.content_intelligence?.hook_clarity?.clarity_rating;
                const readScore = item.content_intelligence?.caption_readability?.reading_ease_score;
                const tagsCount = item.content_intelligence?.hashtags?.length ?? 0;
                const hasNumbers =
                  typeof m.views === 'number' ||
                  typeof m.likes === 'number' ||
                  typeof m.engagement_rate === 'number';
                const isSelected = selectedRecordId === item.id;

                return (
                  <div
                    key={item.id}
                    className={`tvx-tile-card p-5 flex flex-col justify-between space-y-3.5 ${
                      isSelected ? '!border-cyan-300/60 shadow-[0_0_28px_-8px_rgba(34,211,238,0.45)]' : ''
                    }`}
                  >
                    <div className="flex items-start gap-3.5">
                      {item.thumbnail_url ? (
                        /* eslint-disable-next-line @next/next/no-img-element */
                        <img
                          src={item.thumbnail_url}
                          alt=""
                          className="w-14 h-14 rounded-xl object-cover bg-black/40 border border-white/15 shrink-0"
                        />
                      ) : (
                        <div className="tvx-tile-icon !w-14 !h-14 shrink-0">
                          {getPlatformIcon(item.platform)}
                        </div>
                      )}

                      <div className="min-w-0 flex-1 space-y-1">
                        <div className="flex flex-wrap items-center gap-1.5 text-[11px]">
                          <span className="inline-flex items-center gap-1 text-white font-semibold">
                            {getPlatformIcon(item.platform)}
                            {item.platform === 'x' ? 'X' : 'YouTube'} &middot;{' '}
                            <span className="capitalize font-normal text-slate-300">
                              {item.content_type}
                            </span>
                          </span>
                          {item.is_demo && (
                            <span className="px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-400/30 text-amber-200 text-[10px]">
                              Sample
                            </span>
                          )}
                        </div>

                        <button
                          type="button"
                          onClick={() => handleOpenSaved(item.id)}
                          className="text-left text-sm font-semibold text-white hover:text-cyan-200 transition-colors line-clamp-2 block cursor-pointer"
                        >
                          {item.title || item.normalized_url}
                        </button>

                        <div className="text-xs text-slate-400 truncate">
                          {item.creator || 'Saved link'} &middot;{' '}
                          {new Date(item.created_at).toLocaleDateString()}
                        </div>
                      </div>
                    </div>

                    {hasNumbers ? (
                      <div className="grid grid-cols-3 gap-2 pt-3 border-t border-white/10 text-xs">
                        {typeof m.views === 'number' && (
                          <div>
                            <span className="text-[11px] text-slate-400 block">Views</span>
                            <span className="tvx-tabular font-semibold text-white">
                              {m.views.toLocaleString()}
                            </span>
                          </div>
                        )}
                        {typeof m.likes === 'number' && (
                          <div>
                            <span className="text-[11px] text-slate-400 block">Likes</span>
                            <span className="tvx-tabular font-semibold text-white">
                              {m.likes.toLocaleString()}
                            </span>
                          </div>
                        )}
                        {typeof m.engagement_rate === 'number' && (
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
                          <span className="text-[11px] text-slate-400 block">Readability</span>
                          <span className="font-semibold text-violet-200 truncate block">
                            {readScore ? `${readScore}/100` : 'Good'}
                          </span>
                        </div>
                        <div>
                          <span className="text-[11px] text-slate-400 block">Tags</span>
                          <span className="font-semibold text-cyan-300 truncate block">
                            {tagsCount} found
                          </span>
                        </div>
                      </div>
                    )}

                    <div className="flex items-center justify-between gap-2 pt-2.5 border-t border-white/10 text-xs">
                      <button
                        type="button"
                        onClick={() => handleOpenSaved(item.id)}
                        className="inline-flex items-center gap-1.5 text-cyan-300 hover:text-white font-semibold transition-colors cursor-pointer"
                      >
                        <span>{isSelected ? 'Viewing Above' : 'Open Result'}</span>
                        <ExternalLink className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      )}
    </AppLayout>
  );
}
