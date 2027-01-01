'use client';

import React, { useState, useEffect, useMemo } from 'react';
import Link from 'next/link';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { EditorialScanStrip } from '@/components/trendvex/EditorialTelemetryPanel';
import { DEMO_CALENDAR_ITEMS } from '@/lib/demo-data';
import { ContentCalendarItem, ContentFormat, Platform } from '@/lib/types';
import { Plus, Trash2, PenTool, Info, CalendarDays, CheckCircle2 } from 'lucide-react';

const STORAGE_KEY = 'trendvex_planner_items';

export default function ContentPlannerPage() {
  const { notify } = useWorkspace();
  const [items, setItems] = useState<ContentCalendarItem[]>(DEMO_CALENDAR_ITEMS);
  const [isUsingDemo, setIsUsingDemo] = useState(true);
  const [title, setTitle] = useState('');
  const [platform, setPlatform] = useState<Platform>('youtube');
  const [format, setFormat] = useState<ContentFormat>('video');
  const [scheduledDate, setScheduledDate] = useState('');
  const [selectedDay, setSelectedDay] = useState<string | null>(null);

  useEffect(() => {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    setScheduledDate(tomorrow.toISOString().slice(0, 10));

    try {
      const saved = localStorage.getItem(STORAGE_KEY);
      if (saved) {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed) && parsed.length > 0) {
          setItems(parsed);
          setIsUsingDemo(false);
        }
      }
    } catch {
      // Fallback to demo items
    }
  }, []);

  const persist = (next: ContentCalendarItem[], demoFlag = false) => {
    setItems(next);
    setIsUsingDemo(demoFlag);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage errors
    }
  };

  const handleAddDraft = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !scheduledDate) return;

    const newItem: ContentCalendarItem = {
      id: `plan-${Date.now()}`,
      title: title.trim(),
      platform,
      format,
      topic: title.trim(),
      targetAudience: 'General audience',
      objective: 'engagement',
      tone: 'educational',
      caption: '',
      hashtags: [],
      callToAction: '',
      scheduledFor: new Date(`${scheduledDate}T10:00:00Z`).toISOString(),
      status: 'scheduled',
      createdAt: new Date().toISOString(),
    };

    const base = isUsingDemo ? [] : items;
    persist([newItem, ...base], false);
    setTitle('');
    notify('Added post to your 7-day plan.', 'success');
  };

  const handleToggleStatus = (id: string) => {
    const next = items.map((item) =>
      item.id === id
        ? {
          ...item,
          status: (item.status === 'scheduled' ? 'draft' : 'scheduled') as ContentCalendarItem['status'],
        }
        : item
    );
    persist(next, isUsingDemo);
    notify('Updated post status.', 'info');
  };

  const handleDelete = (id: string) => {
    const next = items.filter((i) => i.id !== id);
    persist(next, isUsingDemo && next.length > 0);
    notify('Removed post from planner.', 'info');
  };

  const handleSelectDay = (dateStr: string) => {
    setSelectedDay((prev) => (prev === dateStr ? null : dateStr));
    setScheduledDate(dateStr);
  };

  const next7Days = useMemo(
    () =>
      Array.from({ length: 7 }, (_, i) => {
        const d = new Date();
        d.setDate(d.getDate() + i);
        return {
          dateStr: d.toISOString().split('T')[0],
          dayName: d.toLocaleDateString('en-US', { weekday: 'short' }),
          dayNum: d.getDate(),
          month: d.toLocaleDateString('en-US', { month: 'short' }),
          isToday: i === 0,
        };
      }),
    []
  );

  const scheduledCount = items.filter((i) => i.status === 'scheduled').length;
  const draftCount = items.filter((i) => i.status === 'draft').length;
  const visibleItems = selectedDay
    ? items.filter((i) => i.scheduledFor.slice(0, 10) === selectedDay)
    : items;

  return (
    <AppLayout
      title="Content Calendar"
      subtitle="Plan what you're posting over the next 7 days — click any day to add or view posts"
      hideGlobalFilters
      actions={
        <Link
          href="/content-studio"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl ig-gradient-bg text-xs font-semibold text-white transition-opacity hover:opacity-95"
        >
          <PenTool className="w-3.5 h-3.5" />
          <span>Content Writing</span>
        </Link>
      }
    >
      {/* Editorial Hover-Scan Strip */}
      <EditorialScanStrip
        items={[
          {
            eyebrow: 'This Week',
            value: String(items.length),
            unit: items.length === 1 ? 'post' : 'posts',
            label: isUsingDemo ? 'Sample ideas you can replace anytime' : 'Saved right here in your browser',
            scanCode: 'WEEK',
          },
          {
            eyebrow: 'Ready to Post',
            value: String(scheduledCount),
            unit: 'scheduled',
            label: 'Marked ready for your chosen publishing day',
            scanCode: 'READY',
          },
          {
            eyebrow: 'Drafts',
            value: String(draftCount),
            unit: 'in progress',
            label: 'Ideas waiting for your final edit or hook check',
            scanCode: 'DRAFTS',
          },
        ]}
      />

      <div className="px-4 py-3 rounded-2xl bg-white/92 border border-slate-200/90 shadow-sm flex items-start gap-2.5 text-xs text-slate-700">
        <Info className="w-4 h-4 text-indigo-600 shrink-0 mt-0.5" />
        <span>
          Posts staged here are private planning notes saved in this browser and will never auto-publish to your social accounts.
          {isUsingDemo && ' Currently showing sample ideas — add your first post below to start your own calendar.'}
        </span>
      </div>

      {/* Quick Schedule Bar */}
      <form onSubmit={handleAddDraft} className="tvx-tile-card p-5 grid grid-cols-1 sm:grid-cols-12 gap-3 items-end">
        <div className="sm:col-span-5">
          <label htmlFor="plan-title" className="block text-xs text-slate-300 mb-1">
            Post Title or Idea
          </label>
          <input
            id="plan-title"
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="e.g. Quick breakdown of our top video this week"
            required
            className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
          />
        </div>
        <div className="sm:col-span-2">
          <label htmlFor="plan-platform" className="block text-xs text-slate-300 mb-1">
            Platform
          </label>
          <select
            id="plan-platform"
            value={platform}
            onChange={(e) => setPlatform(e.target.value as Platform)}
            className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
          >
            <option value="youtube">YouTube</option>
            <option value="x">X</option>
          </select>
        </div>
        <div className="sm:col-span-2">
          <label htmlFor="plan-format" className="block text-xs text-slate-300 mb-1">
            Format
          </label>
          <select
            id="plan-format"
            value={format}
            onChange={(e) => setFormat(e.target.value as ContentFormat)}
            className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
          >
            <option value="video">Video</option>
            <option value="reel">Short / Clip</option>
            <option value="carousel">Carousel / Thread</option>
            <option value="image">Image Post</option>
          </select>
        </div>
        <div className="sm:col-span-2">
          <label htmlFor="plan-date" className="block text-xs text-slate-300 mb-1">
            Target Date
          </label>
          <input
            id="plan-date"
            type="date"
            value={scheduledDate}
            onChange={(e) => setScheduledDate(e.target.value)}
            required
            className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
          />
        </div>
        <div className="sm:col-span-1">
          <button
            type="submit"
            className="w-full py-2 rounded-xl ig-gradient-bg text-white text-xs font-semibold inline-flex items-center justify-center gap-1 cursor-pointer transition-opacity hover:opacity-95"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>Add</span>
          </button>
        </div>
      </form>

      {/* 7-Day Interactive Calendar Strip */}
      <div className="grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-3">
        {next7Days.map((day) => {
          const dayItems = items.filter((i) => i.scheduledFor.slice(0, 10) === day.dateStr);
          const isSelected = selectedDay === day.dateStr;
          return (
            <button
              key={day.dateStr}
              type="button"
              onClick={() => handleSelectDay(day.dateStr)}
              className={`tvx-tile-card p-3.5 space-y-2.5 min-h-[142px] text-left cursor-pointer ${isSelected
                ? '!border-pink-400/70 shadow-[0_0_28px_rgba(214,41,118,0.28)]'
                : day.isToday
                  ? '!border-cyan-400/55 shadow-[0_0_22px_rgba(56,189,248,0.16)]'
                  : ''
                }`}
            >
              <div className="flex items-center justify-between text-xs pb-2 border-b border-white/12">
                <span className="font-semibold text-white">{day.dayName}</span>
                <span className="tvx-tabular text-slate-300">
                  {day.month} {day.dayNum}
                </span>
              </div>
              {dayItems.length > 0 ? (
                <div className="space-y-1.5">
                  {dayItems.map((it) => (
                    <div key={it.id} className="p-2 rounded-lg bg-white/6 border border-white/10 text-[11px]">
                      <div className="font-medium text-white line-clamp-2">{it.title}</div>
                      <span className="text-[10px] text-cyan-300 capitalize">
                        {it.platform === 'x' || it.platform === 'facebook' ? 'X' : it.platform} &middot; {it.status}
                      </span>
                    </div>
                  ))}
                </div>
              ) : (
                <div className="text-[11px] text-slate-400 pt-2">Open day — click to plan</div>
              )}
            </button>
          );
        })}
      </div>

      {/* Planned Queue */}
      <div className="tvx-tile-card p-6 space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-white/12">
          <div className="flex items-center gap-2">
            <CalendarDays className="w-4 h-4 text-pink-300" />
            <h2 className="tvx-editorial-heading text-2xl text-white">
              {selectedDay ? `Posts for ${selectedDay}` : `Your Upcoming Posts (${items.length})`}
            </h2>
          </div>
          <div className="flex items-center gap-2">
            {selectedDay && (
              <button
                type="button"
                onClick={() => setSelectedDay(null)}
                className="px-2.5 py-1 rounded-full bg-white/8 border border-white/15 text-[11px] text-white cursor-pointer"
              >
                Show All Days
              </button>
            )}
            {isUsingDemo && (
              <span className="px-2.5 py-1 rounded-full bg-amber-500/15 border border-amber-400/30 text-amber-200 text-[10px]">
                Sample Ideas
              </span>
            )}
          </div>
        </div>

        {visibleItems.length > 0 ? (
          <div className="divide-y divide-white/10">
            {visibleItems.map((item) => (
              <div key={item.id} className="py-3.5 flex flex-wrap items-center justify-between gap-3 text-xs">
                <div className="space-y-1 min-w-0 flex-1">
                  <div className="font-semibold text-white truncate">{item.title}</div>
                  <div className="text-[11px] text-slate-400 capitalize">
                    {item.platform === 'x' ? 'X' : item.platform} &middot; {item.format} &middot;{' '}
                    {item.scheduledFor.slice(0, 10)}
                  </div>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleToggleStatus(item.id)}
                    className={`inline-flex items-center gap-1 px-3 py-1.5 rounded-xl text-[11px] font-semibold capitalize border cursor-pointer transition-colors ${item.status === 'scheduled'
                      ? 'bg-cyan-500/15 border-cyan-400/35 text-cyan-200'
                      : 'bg-white/6 border-white/15 text-slate-300 hover:text-white'
                      }`}
                  >
                    {item.status === 'scheduled' && <CheckCircle2 className="w-3 h-3" />}
                    <span>{item.status === 'scheduled' ? 'Ready' : 'Draft'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => handleDelete(item.id)}
                    className="p-1.5 rounded-lg bg-white/6 border border-white/12 text-slate-400 hover:text-rose-300 cursor-pointer transition-colors"
                    aria-label={`Delete ${item.title}`}
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="py-10 text-center space-y-2 text-xs text-slate-400">
            <p className="text-white font-medium">
              {selectedDay ? `Nothing planned for ${selectedDay} yet.` : 'Your planner queue is empty.'}
            </p>
            <p>Add a title above or send a finished draft from Content Studio.</p>
          </div>
        )}
      </div>
    </AppLayout>
  );
}
