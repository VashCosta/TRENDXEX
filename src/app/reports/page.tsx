'use client';

import React, { useMemo, useState } from 'react';
import Link from 'next/link';
import {
  Search,
  Trash2,
  RefreshCw,
  AlertTriangle,
  RotateCcw,
} from 'lucide-react';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { useAuth } from '@/components/auth/AuthContext';
import { EditorialScanStrip } from '@/components/trendvex/EditorialTelemetryPanel';
import { filterAnalyses } from '@/lib/useTrendvexData';

export default function ReportsPage() {
  const {
    analyses,
    setAnalyses,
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
    notify,
  } = useWorkspace();
  const { user, openAuthModal } = useAuth();
  const [search, setSearch] = useState('');
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return filterAnalyses(analyses, dateRange, platformFilter).filter((item) => {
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

  const ytCount = filtered.filter((f) => f.platform === 'youtube').length;
  const xCount = filtered.filter((f) => f.platform === 'x').length;
  const hasFilters =
    Boolean(search.trim()) ||
    dateRange !== 'all' ||
    platformFilter !== 'all' ||
    accountFilter !== 'all';

  const resetFilters = () => {
    setSearch('');
    setDateRange('all');
    setPlatformFilter('all');
    setAccountFilter('all');
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Delete this report permanently?')) return;
    setDeletingId(id);
    setDeleteError(null);
    try {
      const res = await fetch(`/api/analyses/${id}`, { method: 'DELETE' });
      if (!res.ok) {
        setDeleteError('Failed to delete report.');
        notify('Failed to delete report.', 'error');
      } else {
        setAnalyses((prev) => prev.filter((a) => a.id !== id));
        notify('Report deleted from your archive.', 'success');
      }
    } catch {
      setDeleteError('Network error while deleting report.');
      notify('Network error while deleting report.', 'error');
    } finally {
      setDeletingId(null);
    }
  };

  const getPlatformIcon = (p: string) => {
    if (p === 'youtube') return <YouTubeIcon className="w-4 h-4 text-rose-400" />;
    if (p === 'x') return <XIcon className="w-4 h-4 text-cyan-300" />;
    return null;
  };

  return (
    <AppLayout
      title="Reports"
      subtitle="Browse, search, and open every saved YouTube and X result"
      actions={
        <button
          type="button"
          onClick={() => refresh(false)}
          disabled={loading || syncing}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white border border-indigo-200 hover:border-pink-400 text-xs font-semibold text-indigo-700 shadow-sm cursor-pointer disabled:opacity-50 transition-colors"
        >
          <RefreshCw className={`w-3.5 h-3.5 text-indigo-600 ${loading || syncing ? 'animate-spin' : ''}`} />
          <span className="hidden sm:inline">{syncing ? 'Syncing' : 'Refresh'}</span>
        </button>
      }
    >
      {/* Editorial Hover-Scan Archive Strip */}
      <EditorialScanStrip
        items={[
          {
            eyebrow: 'Saved Reports',
            value: String(filtered.length),
            unit: 'saved',
            label: 'Clean summaries ready to review anytime',
            scanCode: 'FILES',
          },
          {
            eyebrow: 'YouTube Files',
            value: String(ytCount),
            unit: 'posts',
            label: 'YouTube videos and channels you checked',
            scanCode: 'YOUTUBE',
          },
          {
            eyebrow: 'X Files',
            value: String(xCount),
            unit: 'posts',
            label: 'X profiles and posts you checked',
            scanCode: 'X POSTS',
          },
        ]}
      />

      {/* Search Bar */}
      <div className="dash-card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="relative w-full sm:w-96">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search reports by title, creator, or URL..."
            className="w-full liquid-glass-input rounded-xl pl-9 pr-3 py-2 text-xs"
          />
        </div>

        <div className="flex items-center gap-2.5">
          {hasFilters && (
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center gap-1 px-3 py-1.5 rounded-xl bg-white/8 border border-white/15 text-xs text-white cursor-pointer"
            >
              <RotateCcw className="w-3 h-3" />
              <span>Reset</span>
            </button>
          )}
          <span className="text-xs font-mono text-slate-300 tvx-tabular">
            {filtered.length} report(s)
          </span>
        </div>
      </div>

      {(error || deleteError) && (
        <div className="p-4 rounded-2xl bg-rose-50 border border-rose-200 flex items-center gap-2 text-xs text-rose-800">
          <AlertTriangle className="w-4 h-4 text-rose-600 shrink-0" />
          <span>{error || deleteError}</span>
        </div>
      )}

      {/* Reports Table */}
      <div className="tvx-tile-card p-5 sm:p-6">
        {loading ? (
          <div className="space-y-2.5 py-4">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-12 rounded-xl bg-white/6 animate-pulse" />
            ))}
          </div>
        ) : filtered.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-white/12 text-slate-400 uppercase text-[10px] tracking-[0.12em]">
                <tr>
                  <th className="py-3 pr-4 font-medium">Report</th>
                  <th className="py-3 px-3 font-medium">Platform</th>
                  <th className="py-3 px-3 font-medium">Source</th>
                  <th className="py-3 px-3 font-medium">Eng. Rate</th>
                  <th className="py-3 px-3 font-medium">Created</th>
                  <th className="py-3 pl-3 font-medium text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-white/8">
                {filtered.map((item) => (
                  <tr key={item.id} className="hover:bg-white/5 transition-colors">
                    <td className="py-3.5 pr-4 max-w-sm">
                      <Link
                        href={`/analysis/${item.id}`}
                        className="font-semibold text-white hover:text-pink-200 line-clamp-1"
                      >
                        {item.title || item.normalized_url}
                      </Link>
                      <span className="text-[11px] text-slate-400 block truncate">
                        {item.creator || 'Unknown'} &middot;{' '}
                        <span className="capitalize">{item.content_type}</span>
                      </span>
                    </td>
                    <td className="py-3.5 px-3">
                      <span className="inline-flex items-center gap-1.5 text-slate-200 capitalize">
                        {getPlatformIcon(item.platform)}
                        <span>{item.platform === 'x' ? 'X' : item.platform}</span>
                      </span>
                    </td>
                    <td className="py-3.5 px-3">
                      {item.is_demo ? (
                        <span className="px-2 py-0.5 rounded-full bg-amber-500/15 border border-amber-400/30 text-amber-200 text-[10px]">
                          Sample
                        </span>
                      ) : item.retrieval_status === 'live_success' ? (
                        <span className="px-2 py-0.5 rounded-full bg-cyan-500/15 border border-cyan-400/30 text-cyan-200 text-[10px]">
                          Live
                        </span>
                      ) : (
                        <span className="px-2 py-0.5 rounded-full bg-white/8 text-slate-200 text-[10px]">
                          Post Details
                        </span>
                      )}
                    </td>
                    <td className="py-3.5 px-3 tvx-tabular">
                      {item.metrics?.engagement_rate !== null && item.metrics?.engagement_rate !== undefined ? (
                        <span className="text-cyan-300 font-semibold">{item.metrics.engagement_rate}%</span>
                      ) : (
                        <span className="text-slate-400">—</span>
                      )}
                    </td>
                    <td className="py-3.5 px-3 tvx-tabular text-[11px] text-slate-400">
                      {new Date(item.created_at).toLocaleDateString()}
                    </td>
                    <td className="py-3.5 pl-3 text-right">
                      <div className="inline-flex items-center gap-2">
                        <Link
                          href={`/analysis/${item.id}`}
                          className="px-3 py-1.5 rounded-xl bg-white/8 border border-white/15 hover:border-cyan-400/45 text-[11px] font-medium text-white transition-colors"
                        >
                          Open
                        </Link>
                        <button
                          type="button"
                          onClick={() => handleDelete(item.id)}
                          disabled={deletingId === item.id}
                          className="p-1.5 rounded-xl bg-white/6 border border-white/12 text-slate-400 hover:text-rose-300 cursor-pointer disabled:opacity-50 transition-colors"
                          aria-label={`Delete report ${item.title || item.id}`}
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="py-12 text-center space-y-3">
            <h3 className="tvx-editorial-heading text-2xl text-white">No reports found</h3>
            <p className="text-xs text-slate-300 max-w-md mx-auto">
              {!user
                ? 'Reason: Sign in to view the reports saved under your account.'
                : hasFilters
                  ? 'Reason: Your search or active filters did not match any saved reports.'
                  : 'Reason: No YouTube or X link has been analysed yet.'}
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
                  onClick={resetFilters}
                  className="px-4 py-2 rounded-xl bg-white/10 border border-white/20 text-white text-xs font-semibold cursor-pointer"
                >
                  Reset Filters
                </button>
              )}
              <Link
                href="/content-performance#analyze"
                className="px-4 py-2 rounded-xl bg-white/8 border border-white/15 text-xs text-cyan-300 hover:text-white font-semibold"
              >
                Analyse a Link &rarr;
              </Link>
            </div>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
