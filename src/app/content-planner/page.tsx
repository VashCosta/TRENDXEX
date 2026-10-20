'use client';

import React, { useState, useEffect } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import { DEMO_CALENDAR_ITEMS } from '@/lib/demo-data';
import { ContentCalendarItem, ContentFormat, Platform } from '@/lib/types';
import {
  Calendar,
  Sparkles,
  Plus,
  Copy,
  Check,
  Trash2,
  Edit2,
  Clock,
  Layers,
  Video,
  Image as ImageIcon,
  CheckCircle2,
  Info,
} from 'lucide-react';

export default function ContentPlannerPage() {
  const [items, setItems] = useState<ContentCalendarItem[]>(DEMO_CALENDAR_ITEMS);
  const [copiedField, setCopiedField] = useState<string | null>(null);

  // Form State for Generator / Creator
  const [platform, setPlatform] = useState<Platform>('instagram');
  const [format, setFormat] = useState<ContentFormat>('reel');
  const [topic, setTopic] = useState('Ankle & Hip Mobility Drills for Squat Depth');
  const [targetAudience, setTargetAudience] = useState('Intermediate lifters struggling with squat depth and hip impingement');
  const [objective, setObjective] = useState<'reach' | 'engagement' | 'leads' | 'community' | 'sales'>('reach');
  const [tone, setTone] = useState<'educational' | 'inspirational' | 'casual' | 'provocative' | 'direct'>('educational');

  // AI Output / Editing State
  const [generatedTitle, setGeneratedTitle] = useState('');
  const [generatedHook, setGeneratedHook] = useState('');
  const [generatedCaption, setGeneratedCaption] = useState('');
  const [generatedHashtags, setGeneratedHashtags] = useState<string[]>([]);
  const [generatedCta, setGeneratedCta] = useState('');
  const [isGenerating, setIsGenerating] = useState(false);
  const [aiProviderBadge, setAiProviderBadge] = useState<string | null>(null);

  // Schedule modal / edit
  const [editingItem, setEditingItem] = useState<ContentCalendarItem | null>(null);

  const handleCopy = (key: string, text: string) => {
    navigator.clipboard.writeText(text);
    setCopiedField(key);
    setTimeout(() => setCopiedField(null), 2000);
  };

  const handleGenerateAI = async () => {
    setIsGenerating(true);
    try {
      const res = await fetch('/api/ai/generate-content', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          platform,
          format,
          topic,
          targetAudience,
          objective,
          tone,
        }),
      });

      const json = await res.json();
      if (json.success && json.data) {
        const d = json.data;
        setGeneratedTitle(d.title);
        setGeneratedHook(d.hook);
        setGeneratedCaption(d.caption);
        setGeneratedHashtags(d.hashtags || []);
        setGeneratedCta(d.callToAction);
        setAiProviderBadge(`${d.provider.toUpperCase()} (${d.modelUsed})`);
      }
    } catch {
      // Deterministic client fallback if network interrupts
      setGeneratedTitle(`${topic} - Rapid Guide`);
      setGeneratedHook(`Stop making this mistake when working on ${topic}! ⚠️`);
      setGeneratedCaption(`Here is the exact step-by-step protocol to master ${topic.toLowerCase()}:\n\n1. Stabilize the core\n2. Control the eccentric phase\n3. Progressive overload weekly\n\nSave this for your next session!`);
      setGeneratedHashtags(['#FitnessTips', '#WorkoutStrategy', '#StrengthTraining', '#FormFix']);
      setGeneratedCta('Bookmark this guide and tag your workout partner!');
      setAiProviderBadge('DEMO (Deterministic Fallback)');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleAddToCalendar = () => {
    if (!generatedCaption) return;

    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + (items.length % 5) + 1);

    const newItem: ContentCalendarItem = {
      id: `cal-${Date.now()}`,
      title: generatedTitle || topic,
      platform,
      format,
      topic,
      targetAudience,
      objective,
      tone,
      caption: generatedCaption,
      hashtags: generatedHashtags,
      callToAction: generatedCta,
      scheduledFor: tomorrow.toISOString(),
      status: 'scheduled',
      createdAt: new Date().toISOString(),
    };

    setItems((prev) => [newItem, ...prev]);
    // Reset generated preview
    setGeneratedCaption('');
    setGeneratedTitle('');
  };

  const handleDeleteItem = (id: string) => {
    setItems((prev) => prev.filter((i) => i.id !== id));
  };

  // Build 7-day calendar columns (Deterministic prerender with hydration in useEffect)
  const [next7Days, setNext7Days] = useState([
    { dateStr: 'Day 1', dayName: 'Mon', dayNumber: 1, monthName: 'Upcoming', isToday: true },
    { dateStr: 'Day 2', dayName: 'Tue', dayNumber: 2, monthName: 'Upcoming', isToday: false },
    { dateStr: 'Day 3', dayName: 'Wed', dayNumber: 3, monthName: 'Upcoming', isToday: false },
    { dateStr: 'Day 4', dayName: 'Thu', dayNumber: 4, monthName: 'Upcoming', isToday: false },
    { dateStr: 'Day 5', dayName: 'Fri', dayNumber: 5, monthName: 'Upcoming', isToday: false },
    { dateStr: 'Day 6', dayName: 'Sat', dayNumber: 6, monthName: 'Upcoming', isToday: false },
    { dateStr: 'Day 7', dayName: 'Sun', dayNumber: 7, monthName: 'Upcoming', isToday: false },
  ]);

  useEffect(() => {
    const list = Array.from({ length: 7 }, (_, i) => {
      const d = new Date();
      d.setDate(d.getDate() + i);
      return {
        dateStr: d.toISOString().split('T')[0],
        dayName: d.toLocaleDateString('en-US', { weekday: 'short' }),
        dayNumber: d.getDate(),
        monthName: d.toLocaleDateString('en-US', { month: 'short' }),
        isToday: i === 0,
      };
    });
    setNext7Days(list);
  }, []);

  return (
    <AppLayout
      title="AI Content Planner & Calendar"
      subtitle="Craft algorithm-optimized captions, hooks, and hashtags, then plan your multi-day publishing schedule"
    >
      {/* Publishing Notice Banner */}
      <div className="p-3.5 rounded-xl bg-zinc-900/60 border border-zinc-800 flex items-start gap-2.5 text-xs text-zinc-300">
        <Info className="w-4 h-4 text-amber-400 shrink-0 mt-0.5" />
        <div>
          <span className="font-semibold text-white">Editorial Protocol:</span> Publishing to Instagram requires explicit user approval and platform review tokens. All content generated here is safely staged in your calendar as scheduled drafts.
        </div>
      </div>

      {/* Main Grid: AI Studio on Left, Calendar on Right */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Left Column: AI Studio Controls */}
        <div className="lg:col-span-5 space-y-5">
          <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-4">
            <div className="flex items-center justify-between border-b border-[#22222d] pb-3">
              <div className="flex items-center gap-2">
                <Sparkles className="w-4 h-4 text-red-500" />
                <h2 className="text-sm font-bold text-white uppercase tracking-wider">AI Caption & Hook Studio</h2>
              </div>
              {aiProviderBadge && (
                <span className="text-[10px] px-2 py-0.5 rounded-md font-semibold bg-red-950/60 text-red-300 border border-red-500/30">
                  {aiProviderBadge}
                </span>
              )}
            </div>

            {/* Platform & Format Selectors */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                  Platform
                </label>
                <select
                  value={platform}
                  onChange={(e) => setPlatform(e.target.value as Platform)}
                  className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
                >
                  <option value="instagram">Instagram</option>
                  <option value="tiktok">TikTok</option>
                  <option value="youtube">YouTube</option>
                  <option value="facebook">Facebook</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                  Format
                </label>
                <select
                  value={format}
                  onChange={(e) => setFormat(e.target.value as ContentFormat)}
                  className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
                >
                  <option value="reel">Reel / Short Video</option>
                  <option value="carousel">Multi-Slide Carousel</option>
                  <option value="image">Single Static Image</option>
                </select>
              </div>
            </div>

            {/* Topic Input */}
            <div>
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                Content Topic / Core Message
              </label>
              <input
                type="text"
                value={topic}
                onChange={(e) => setTopic(e.target.value)}
                placeholder="e.g. 5 mobility drills for tight hips before squats"
                className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 placeholder:text-zinc-600 focus:border-red-500 focus:outline-none"
              />
            </div>

            {/* Target Audience */}
            <div>
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                Target Audience
              </label>
              <input
                type="text"
                value={targetAudience}
                onChange={(e) => setTargetAudience(e.target.value)}
                placeholder="e.g. Busy professionals doing strength training"
                className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 placeholder:text-zinc-600 focus:border-red-500 focus:outline-none"
              />
            </div>

            {/* Campaign Objective & Preferred Tone */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                  Objective
                </label>
                <select
                  value={objective}
                  onChange={(e) => setObjective(e.target.value as any)}
                  className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
                >
                  <option value="reach">Maximum Reach & Discovery</option>
                  <option value="engagement">High Engagement & Saves</option>
                  <option value="community">Community Dialogue</option>
                  <option value="sales">Coaching / Program Leads</option>
                </select>
              </div>

              <div>
                <label className="block text-[11px] font-semibold uppercase tracking-wider text-zinc-400 mb-1">
                  Tone
                </label>
                <select
                  value={tone}
                  onChange={(e) => setTone(e.target.value as any)}
                  className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-xs text-zinc-200 focus:border-red-500 focus:outline-none"
                >
                  <option value="educational">Educational & Scientific</option>
                  <option value="inspirational">Inspirational & Direct</option>
                  <option value="casual">Casual & Relatable</option>
                  <option value="provocative">Myth-Busting / Provocative</option>
                </select>
              </div>
            </div>

            {/* Generate Trigger Button */}
            <button
              type="button"
              onClick={handleGenerateAI}
              disabled={isGenerating || !topic.trim()}
              className="w-full py-2.5 px-4 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-500 hover:to-rose-500 text-white font-semibold text-xs shadow-lg shadow-red-950/40 flex items-center justify-center gap-2 disabled:opacity-50 transition-all active:scale-98"
            >
              <Sparkles className={`w-4 h-4 ${isGenerating ? 'animate-spin' : ''}`} />
              <span>{isGenerating ? 'Generating Structured Copy...' : 'Generate with Dual AI'}</span>
            </button>
          </div>

          {/* AI Result Staging Card */}
          {generatedCaption && (
            <div className="p-5 rounded-2xl bg-[#121217] border border-red-500/30 shadow-xl shadow-red-950/20 space-y-4 animate-in fade-in">
              <div className="flex items-center justify-between border-b border-[#22222d] pb-2">
                <span className="text-xs font-bold text-white uppercase tracking-wider">Generated Copy Preview</span>
                <button
                  type="button"
                  onClick={() => handleCopy('all', `${generatedCaption}\n\n${generatedHashtags.join(' ')}`)}
                  className="flex items-center gap-1 text-[11px] text-zinc-400 hover:text-white"
                >
                  {copiedField === 'all' ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                  <span>{copiedField === 'all' ? 'Copied' : 'Copy All'}</span>
                </button>
              </div>

              {generatedHook && (
                <div className="p-2.5 rounded-xl bg-red-950/30 border border-red-500/20 text-xs">
                  <span className="text-[10px] uppercase font-bold text-red-400 block mb-0.5">Viral Opening Hook</span>
                  <p className="text-white font-medium">{generatedHook}</p>
                </div>
              )}

              <div>
                <span className="text-[10px] uppercase font-bold text-zinc-400 block mb-1">Full Caption</span>
                <textarea
                  rows={6}
                  value={generatedCaption}
                  onChange={(e) => setGeneratedCaption(e.target.value)}
                  className="w-full bg-zinc-900 border border-zinc-800 rounded-xl p-3 text-xs text-zinc-200 leading-relaxed focus:border-red-500 focus:outline-none"
                />
              </div>

              {generatedHashtags.length > 0 && (
                <div>
                  <span className="text-[10px] uppercase font-bold text-zinc-400 block mb-1">Recommended Hashtags</span>
                  <div className="flex flex-wrap gap-1.5">
                    {generatedHashtags.map((tag, i) => (
                      <span key={i} className="px-2 py-0.5 rounded-md bg-zinc-800 text-[11px] text-rose-300 font-medium">
                        {tag}
                      </span>
                    ))}
                  </div>
                </div>
              )}

              <div className="pt-2 border-t border-[#22222d] flex justify-end gap-2">
                <button
                  type="button"
                  onClick={handleAddToCalendar}
                  className="px-4 py-2 rounded-xl bg-red-600 hover:bg-red-500 text-white text-xs font-semibold shadow-md shadow-red-950/40 inline-flex items-center gap-1.5"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Stage on Content Calendar</span>
                </button>
              </div>
            </div>
          )}
        </div>

        {/* Right Column: Weekly Interactive Calendar (7 Days) */}
        <div className="lg:col-span-7 space-y-4">
          <div className="p-5 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40">
            <div className="flex items-center justify-between mb-4 border-b border-[#22222d] pb-3">
              <div>
                <h2 className="text-base font-bold text-white tracking-tight flex items-center gap-2">
                  <Calendar className="w-4 h-4 text-red-500" />
                  <span>7-Day Rolling Content Calendar</span>
                </h2>
                <p className="text-xs text-zinc-400">Scheduled publications across all content pillars</p>
              </div>
              <span className="text-xs px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-300 font-semibold">
                {items.length} Entries Staged
              </span>
            </div>

            {/* 7 Day Headers */}
            <div className="grid grid-cols-7 gap-1.5 mb-4 text-center">
              {next7Days.map((d) => (
                <div
                  key={d.dateStr}
                  className={`p-2 rounded-xl border text-xs transition-colors ${
                    d.isToday
                      ? 'bg-red-950/40 border-red-500/40 text-red-300 font-bold'
                      : 'bg-zinc-900/60 border-zinc-800 text-zinc-400'
                  }`}
                >
                  <span className="block text-[10px] uppercase font-semibold">{d.dayName}</span>
                  <span className="block text-sm font-extrabold text-white mt-0.5">{d.dayNumber}</span>
                </div>
              ))}
            </div>

            {/* Calendar Item Cards */}
            <div className="space-y-3">
              {items.length === 0 ? (
                <div className="py-12 text-center text-zinc-500 text-xs">
                  No staged calendar items. Generate copy on the left to schedule your first post.
                </div>
              ) : (
                items.map((item) => (
                  <div
                    key={item.id}
                    className="p-4 rounded-xl bg-zinc-900/70 border border-zinc-800 hover:border-zinc-700 transition-all space-y-2.5 group"
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="flex items-center gap-2 flex-wrap">
                        <span className="px-2 py-0.5 rounded-md bg-zinc-800 text-zinc-300 text-[10px] font-bold uppercase tracking-wider border border-zinc-700">
                          {item.platform}
                        </span>
                        <span className="px-2 py-0.5 rounded-md bg-red-950/60 text-red-300 text-[10px] font-bold uppercase tracking-wider border border-red-500/30 inline-flex items-center gap-1">
                          {item.format === 'reel' ? <Video className="w-3 h-3" /> : item.format === 'carousel' ? <Layers className="w-3 h-3" /> : <ImageIcon className="w-3 h-3" />}
                          <span>{item.format}</span>
                        </span>
                        <span className="text-xs text-zinc-400 flex items-center gap-1">
                          <Clock className="w-3 h-3 text-zinc-400" />
                          <span>{item.scheduledFor.split('T')[0]}</span>
                        </span>
                      </div>

                      <div className="flex items-center gap-1.5 opacity-90 group-hover:opacity-100">
                        <button
                          type="button"
                          onClick={() => handleCopy(item.id, item.caption)}
                          className="p-1.5 rounded-lg bg-zinc-800 hover:bg-zinc-700 text-zinc-300 text-xs"
                          title="Copy caption"
                        >
                          {copiedField === item.id ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDeleteItem(item.id)}
                          className="p-1.5 rounded-lg bg-zinc-800 hover:bg-rose-950/60 hover:text-rose-400 text-zinc-400 text-xs"
                          title="Delete entry"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    </div>

                    <h4 className="text-xs font-bold text-white tracking-tight">{item.title}</h4>
                    <p className="text-xs text-zinc-300 line-clamp-2 leading-relaxed">{item.caption}</p>

                    {item.callToAction && (
                      <div className="text-[11px] text-red-400 font-medium">
                        <strong>CTA:</strong> {item.callToAction}
                      </div>
                    )}
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
