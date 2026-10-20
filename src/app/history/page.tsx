'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import {
  History,
  Search,
  Filter,
  Trash2,
  FileSpreadsheet,
  FileText,
  ExternalLink,
  ChevronRight,
  Loader2,
  RefreshCw,
  Plus
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AppLayout } from '@/components/layout/AppLayout';
import { AnalysisRecord, Platform } from '@/types/trendvex';

export default function HistoryPage() {
  const [analyses, setAnalyses] = useState<AnalysisRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [selectedPlatform, setSelectedPlatform] = useState<string>('all');
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const fetchAnalyses = async () => {
    setLoading(true);
    try {
      const res = await fetch('/api/analyses?limit=100');
      if (res.ok) {
        const data = await res.json();
        setAnalyses(data);
      }
    } catch (err) {
      console.error('Error fetching history:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAnalyses();
  }, []);

  const handleDelete = async (id: string) => {
    if (!window.confirm('Are you sure you want to delete this analysis record?')) {
      return;
    }
    setDeletingId(id);
    try {
      const res = await fetch(`/api/analyses/${id}`, { method: 'DELETE' });
      if (res.ok) {
        setAnalyses(prev => prev.filter(a => a.id !== id));
      } else {
        alert('Failed to delete analysis record.');
      }
    } catch (err) {
      alert('Error deleting analysis record.');
    } finally {
      setDeletingId(null);
    }
  };

  const filteredAnalyses = analyses.filter(item => {
    const matchesSearch =
      search === '' ||
      item.title?.toLowerCase().includes(search.toLowerCase()) ||
      item.creator?.toLowerCase().includes(search.toLowerCase()) ||
      item.normalized_url.toLowerCase().includes(search.toLowerCase());

    const matchesPlatform =
      selectedPlatform === 'all' || item.platform === selectedPlatform;

    return matchesSearch && matchesPlatform;
  });

  const getPlatformIcon = (platform: string) => {
    switch (platform) {
      case 'youtube':
        return <YouTubeIcon className="w-4 h-4 text-red-500" />;
      case 'instagram':
        return <InstagramIcon className="w-4 h-4 text-pink-500" />;
      case 'x':
        return <XIcon className="w-4 h-4 text-sky-400" />;
      default:
        return null;
    }
  };

  return (
    <AppLayout
      title="Analysis History"
      subtitle="Complete archive of all evaluated social media URLs, metrics, and generated reports"
      actions={
        <div className="flex items-center gap-2">
          <button
            onClick={fetchAnalyses}
            className="p-2 rounded-xl bg-zinc-900 border border-zinc-800 text-zinc-400 hover:text-white transition-colors"
            title="Refresh History"
          >
            <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          </button>
          <Link
            href="/"
            className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>New Analysis</span>
          </Link>
        </div>
      }
    >
      {/* Search & Filter Bar */}
      <div className="p-4 rounded-2xl bg-[#12121a] border border-[#20202e] flex flex-col sm:flex-row gap-3 items-center justify-between">
        <div className="relative w-full sm:w-80">
          <Search className="w-4 h-4 text-zinc-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by title, creator, or URL..."
            className="w-full bg-zinc-900 border border-zinc-800 rounded-xl pl-9 pr-3 py-2 text-xs text-white placeholder-zinc-400 focus:outline-none focus:border-red-500/50"
          />
        </div>

        {/* Platform Tabs */}
        <div className="flex items-center gap-1.5 self-start sm:self-center">
          {['all', 'youtube', 'instagram', 'x'].map((p) => (
            <button
              key={p}
              onClick={() => setSelectedPlatform(p)}
              className={`px-3 py-1.5 rounded-lg text-xs font-semibold capitalize transition-all ${
                selectedPlatform === p
                  ? 'bg-red-600 text-white shadow-md shadow-red-950/40'
                  : 'bg-zinc-900/80 text-zinc-400 hover:text-white hover:bg-zinc-800'
              }`}
            >
              {p === 'x' ? 'X (Twitter)' : p}
            </button>
          ))}
        </div>
      </div>

      {/* History Records Table */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-4">
        {loading ? (
          <div className="py-16 flex flex-col items-center justify-center space-y-3">
            <Loader2 className="w-6 h-6 text-red-500 animate-spin" />
            <span className="text-xs text-zinc-400">Loading analysis archive...</span>
          </div>
        ) : filteredAnalyses.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="border-b border-zinc-800 text-zinc-400 font-semibold uppercase tracking-wider text-[10px]">
                <tr>
                  <th className="py-3 px-4">Content</th>
                  <th className="py-3 px-3">Platform</th>
                  <th className="py-3 px-3">Type</th>
                  <th className="py-3 px-3">Engagement</th>
                  <th className="py-3 px-3">Created</th>
                  <th className="py-3 px-4 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-800/60">
                {filteredAnalyses.map((item) => (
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
                            {item.creator || 'Unknown'} &bull; {item.is_demo ? (
                              <span className="text-amber-400 font-mono">DEMO DATA</span>
                            ) : (
                              <span className="text-emerald-400">Live</span>
                            )}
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
                    <td className="py-3 px-3 font-medium capitalize text-zinc-300">
                      {item.content_type}
                    </td>
                    <td className="py-3 px-3 font-mono font-semibold">
                      {item.metrics?.engagement_rate !== null && item.metrics?.engagement_rate !== undefined ? (
                        <span className="text-emerald-400">{item.metrics.engagement_rate}%</span>
                      ) : (
                        <span className="text-zinc-500 italic">N/A</span>
                      )}
                    </td>
                    <td className="py-3 px-3 font-mono text-[11px] text-zinc-400">
                      {new Date(item.created_at).toLocaleDateString()}
                    </td>
                    <td className="py-3 px-4 text-right">
                      <div className="flex items-center justify-end gap-1.5">
                        <Link
                          href={`/analysis/${item.id}`}
                          className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-700/80 hover:border-red-500/40 text-xs font-semibold text-white transition-colors"
                          title="View Details"
                        >
                          View
                        </Link>
                        <a
                          href={`/api/analyses/${item.id}/report?format=csv`}
                          download
                          className="p-1.5 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-400 hover:text-emerald-400 transition-colors"
                          title="Export CSV"
                        >
                          <FileSpreadsheet className="w-3.5 h-3.5" />
                        </a>
                        <button
                          onClick={() => handleDelete(item.id)}
                          disabled={deletingId === item.id}
                          className="p-1.5 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-400 hover:text-red-400 transition-colors"
                          title="Delete Record"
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
          <div className="py-16 text-center text-zinc-400 space-y-2">
            <p className="text-sm">No matching analysis records found.</p>
            <p className="text-xs text-zinc-400">Try adjusting your search query or platform filter.</p>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
