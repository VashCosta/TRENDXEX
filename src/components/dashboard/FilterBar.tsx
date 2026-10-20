'use client';

import React from 'react';
import { FilterState, DateRangePreset, Platform, ContentFormat } from '@/lib/types';
import { Download, Search, SlidersHorizontal, RotateCcw } from 'lucide-react';

interface FilterBarProps {
  filters: FilterState;
  onChange: (newFilters: FilterState) => void;
  onExportCsv: () => void;
  postCount: number;
}

export function FilterBar({ filters, onChange, onExportCsv, postCount }: FilterBarProps) {
  const datePresets: { label: string; value: DateRangePreset }[] = [
    { label: 'Last 7 Days', value: '7d' },
    { label: 'Last 14 Days', value: '14d' },
    { label: 'Last 30 Days', value: '30d' },
    { label: 'Last 90 Days', value: '90d' },
    { label: 'All History', value: 'all' },
  ];

  const platforms: { label: string; value: Platform | 'all' }[] = [
    { label: 'All Platforms', value: 'all' },
    { label: 'Instagram', value: 'instagram' },
    { label: 'TikTok', value: 'tiktok' },
    { label: 'YouTube', value: 'youtube' },
  ];

  const formats: { label: string; value: ContentFormat | 'all' }[] = [
    { label: 'All Formats', value: 'all' },
    { label: 'Reels', value: 'reel' },
    { label: 'Carousels', value: 'carousel' },
    { label: 'Images', value: 'image' },
  ];

  const handleReset = () => {
    onChange({
      dateRange: '30d',
      platform: 'all',
      format: 'all',
      searchQuery: '',
      sortBy: 'date',
      sortOrder: 'desc',
    });
  };

  const isFiltered = filters.dateRange !== '30d' || filters.platform !== 'all' || filters.format !== 'all' || filters.searchQuery !== '';

  return (
    <div className="p-4 rounded-2xl bg-[#121217] border border-[#22222d] space-y-4">
      {/* Top Filter Controls */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        {/* Date Presets */}
        <div className="flex items-center gap-1 p-1 bg-zinc-900 rounded-xl border border-zinc-800 text-xs overflow-x-auto max-w-full">
          {datePresets.map((preset) => {
            const active = filters.dateRange === preset.value;
            return (
              <button
                key={preset.value}
                type="button"
                onClick={() => onChange({ ...filters, dateRange: preset.value })}
                className={`px-3 py-1.5 rounded-lg font-medium whitespace-nowrap transition-colors ${
                  active
                    ? 'bg-red-600 text-white shadow-sm'
                    : 'text-zinc-400 hover:text-zinc-200 hover:bg-zinc-800/60'
                }`}
              >
                {preset.label}
              </button>
            );
          })}
        </div>

        {/* Right Action: CSV Export */}
        <div className="flex items-center gap-2">
          {isFiltered && (
            <button
              type="button"
              onClick={handleReset}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 text-xs text-zinc-400 hover:text-zinc-200 hover:bg-zinc-800 transition-colors"
              title="Reset to default filters"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>Reset</span>
            </button>
          )}

          <button
            type="button"
            onClick={onExportCsv}
            className="flex items-center gap-2 px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-500 hover:to-rose-500 text-white text-xs font-semibold shadow-md shadow-red-950/40 transition-all active:scale-95"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Export CSV</span>
          </button>
        </div>
      </div>

      {/* Bottom Filter Controls: Platform, Format, Search */}
      <div className="grid grid-cols-1 sm:grid-cols-12 gap-3 pt-1 border-t border-zinc-800/80">
        {/* Platform Selector */}
        <div className="sm:col-span-4 md:col-span-3">
          <label className="block text-[11px] font-semibold text-zinc-400 uppercase tracking-wider mb-1">
            Platform
          </label>
          <select
            value={filters.platform}
            onChange={(e) => onChange({ ...filters, platform: e.target.value as Platform | 'all' })}
            className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
          >
            {platforms.map((p) => (
              <option key={p.value} value={p.value}>
                {p.label}
              </option>
            ))}
          </select>
        </div>

        {/* Format Selector */}
        <div className="sm:col-span-4 md:col-span-3">
          <label className="block text-[11px] font-semibold text-zinc-400 uppercase tracking-wider mb-1">
            Format
          </label>
          <select
            value={filters.format}
            onChange={(e) => onChange({ ...filters, format: e.target.value as ContentFormat | 'all' })}
            className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
          >
            {formats.map((f) => (
              <option key={f.value} value={f.value}>
                {f.label}
              </option>
            ))}
          </select>
        </div>

        {/* Search Input */}
        <div className="sm:col-span-4 md:col-span-6">
          <label className="block text-[11px] font-semibold text-zinc-400 uppercase tracking-wider mb-1">
            Search Caption ({postCount} posts match)
          </label>
          <div className="relative">
            <Search className="w-3.5 h-3.5 absolute left-3 top-2.5 text-zinc-400" />
            <input
              type="text"
              placeholder="Filter by keyword (e.g. mobility, creatine, bench)..."
              value={filters.searchQuery}
              onChange={(e) => onChange({ ...filters, searchQuery: e.target.value })}
              className="w-full bg-zinc-900 border border-zinc-800 rounded-xl pl-9 pr-3 py-2 text-xs text-zinc-200 placeholder:text-zinc-500 focus:border-red-500 focus:outline-none"
            />
          </div>
        </div>
      </div>
    </div>
  );
}
