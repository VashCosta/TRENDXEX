'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import {
  Sparkles,
  Copy,
  Check,
  CalendarPlus,
  ArrowRight,
  RotateCw,
  AlertTriangle,
  Clock,
  Film,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { EditorialTelemetryPanel } from '@/components/trendvex/EditorialTelemetryPanel';
import { ContentCalendarItem, ContentFormat, Platform } from '@/lib/types';

const STORAGE_KEY = 'trendvex_planner_items';

const QUICK_IDEAS = [
  '3 simple mistakes that stop videos from keeping viewers past 5 seconds',
  'Behind-the-scenes breakdown of our best performing post this month',
  'Honest lesson we learned trying a new posting rhythm for 14 days',
];

export default function ContentStudioPage() {
  const { notify } = useWorkspace();
  const [platform, setPlatform] = useState<Platform>('youtube');
  const [format, setFormat] = useState<ContentFormat>('video');
  const [topic, setTopic] = useState('How to understand what actually makes people reply to your posts');
  const [targetAudience, setTargetAudience] = useState('Creators, founders, and small marketing teams');
  const [objective, setObjective] = useState<'reach' | 'engagement' | 'leads' | 'community' | 'sales'>('engagement');
  const [tone, setTone] = useState<'educational' | 'inspirational' | 'casual' | 'provocative' | 'direct'>('educational');

  const [generatedTitle, setGeneratedTitle] = useState('');
  const [generatedHook, setGeneratedHook] = useState('');
  const [generatedCaption, setGeneratedCaption] = useState('');
  const [generatedHashtags, setGeneratedHashtags] = useState<string[]>([]);
  const [generatedCta, setGeneratedCta] = useState('');
  const [recommendedTime, setRecommendedTime] = useState('');
  const [visualDirection, setVisualDirection] = useState('');
  const [qualityLabel, setQualityLabel] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [copiedField, setCopiedField] = useState<string | null>(null);
  const [sentToPlanner, setSentToPlanner] = useState(false);

  const handleCopy = (key: string, text: string) => {
    if (!text) return;
    navigator.clipboard.writeText(text);
    setCopiedField(key);
    notify('Copied to clipboard.', 'success');
    setTimeout(() => setCopiedField(null), 1800);
  };

  const handleCopyAll = () => {
    const full = [
      generatedTitle,
      '',
      generatedHook,
      '',
      generatedCaption,
      '',
      generatedCta,
      '',
      generatedHashtags.join(' '),
    ]
      .filter((line) => line !== undefined)
      .join('\n')
      .trim();
    handleCopy('all', full);
  };

  const runGenerate = async () => {
    if (!topic.trim() || isGenerating) return;
    setIsGenerating(true);
    setSentToPlanner(false);
    setError(null);

    try {
      const res = await fetch('/api/ai/generate-content', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ platform, format, topic, targetAudience, objective, tone }),
      });
      const json = await res.json();
      if (!res.ok || !json?.success || !json?.data) {
        throw new Error(json?.message || 'We could not craft this draft right now. Please try again.');
      }
      const d = json.data;
      setGeneratedTitle(d.title || topic);
      setGeneratedHook(d.hook || '');
      setGeneratedCaption(d.caption || '');
      setGeneratedHashtags(Array.isArray(d.hashtags) ? d.hashtags : []);
      setGeneratedCta(d.callToAction || '');
      setRecommendedTime(d.recommendedTime || '');
      setVisualDirection(d.audioOrVisualDirection || '');
      setQualityLabel(typeof d.qualityLabel === 'string' ? d.qualityLabel : 'Smart Draft Ready');
      notify('Your ready-to-post draft is complete.', 'success');
    } catch (err: unknown) {
      const msg =
        err instanceof Error ? err.message : 'Something interrupted the draft builder. Please try again.';
      setError(msg);
      notify(msg, 'error');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    await runGenerate();
  };

  const handleSendToPlanner = () => {
    if (!generatedCaption) return;
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);

    const newItem: ContentCalendarItem = {
      id: `draft-${Date.now()}`,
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
      status: 'draft',
      createdAt: new Date().toISOString(),
    };

    try {
      const existingRaw = localStorage.getItem(STORAGE_KEY);
      const existing: ContentCalendarItem[] = existingRaw ? JSON.parse(existingRaw) : [];
      localStorage.setItem(STORAGE_KEY, JSON.stringify([newItem, ...existing]));
      setSentToPlanner(true);
      notify('Saved right to your Content Planner.', 'success');
    } catch {
      setSentToPlanner(false);
      notify('Could not save draft in this browser.', 'error');
    }
  };

  const wordCount = generatedCaption.trim() ? generatedCaption.trim().split(/\s+/).length : 0;

  return (
    <AppLayout
      title="Content Writing"
      subtitle="Turn any rough idea into a ready-to-post caption, hook, and hashtags"
      hideGlobalFilters
      actions={
        <Link
          href="/content-planner"
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white border border-indigo-200 hover:border-pink-400 text-xs font-semibold text-indigo-700 shadow-sm transition-colors"
        >
          <span>Content Calendar</span>
          <ArrowRight className="w-3.5 h-3.5 text-pink-500" />
        </Link>
      }
    >
      {/* Editorial Glass Live Studio Telemetry */}
      <EditorialTelemetryPanel
        title="Content Writing"
        subtitle="Write in plain English, tweak the voice, and save it straight to your content calendar."
        badge={isGenerating ? 'Writing...' : qualityLabel || 'Ready'}
        active={isGenerating}
        metrics={[
          {
            label: 'Channel',
            value: platform === 'youtube' ? 'YouTube' : 'X',
            hint: `Format: ${format}`,
          },
          {
            label: 'Voice',
            value: tone.charAt(0).toUpperCase() + tone.slice(1),
            hint: `Goal: ${objective}`,
          },
          {
            label: 'Draft Length',
            value: wordCount > 0 ? String(wordCount) : '—',
            unit: wordCount > 0 ? 'words' : undefined,
            hint: 'Readable, conversational pacing',
          },
          {
            label: 'Hashtags',
            value: generatedHashtags.length > 0 ? String(generatedHashtags.length) : '—',
            unit: generatedHashtags.length > 0 ? 'tags' : undefined,
            hint: 'Focused, topic-matched tags',
          },
        ]}
      />

      {error && (
        <div className="p-4 rounded-2xl bg-rose-50 border border-rose-200 flex items-center justify-between gap-3 text-xs text-rose-800">
          <div className="flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 text-rose-600 shrink-0" />
            <span>{error}</span>
          </div>
          <button
            type="button"
            onClick={runGenerate}
            className="px-3 py-1 rounded-lg bg-white hover:bg-rose-100 border border-rose-200 text-rose-700 font-semibold cursor-pointer"
          >
            Try Again
          </button>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Brief Form */}
        <form onSubmit={handleGenerate} className="lg:col-span-5 tvx-tile-card p-6 space-y-4">
          <div className="pb-3 border-b border-white/12">
            <h2 className="tvx-editorial-heading text-2xl text-white">Your Brief</h2>
            <p className="text-xs text-slate-400">Tell us what you want to share and who it is for.</p>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="studio-platform" className="block text-xs text-slate-300 mb-1">
                Platform
              </label>
              <select
                id="studio-platform"
                value={platform}
                onChange={(e) => setPlatform(e.target.value as Platform)}
                className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
              >
                <option value="youtube">YouTube</option>
                <option value="x">X (Posts &amp; Threads)</option>
              </select>
            </div>
            <div>
              <label htmlFor="studio-format" className="block text-xs text-slate-300 mb-1">
                Format
              </label>
              <select
                id="studio-format"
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
          </div>

          <div>
            <label htmlFor="studio-topic" className="block text-xs text-slate-300 mb-1">
              What is your post about?
            </label>
            <textarea
              id="studio-topic"
              rows={2}
              value={topic}
              onChange={(e) => setTopic(e.target.value)}
              required
              placeholder="Write your main idea in one clear sentence..."
              className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
            />
            <div className="flex flex-wrap gap-1.5 mt-2">
              {QUICK_IDEAS.map((idea) => (
                <button
                  key={idea}
                  type="button"
                  onClick={() => setTopic(idea)}
                  className="text-[10px] px-2 py-1 rounded-full bg-white/6 hover:bg-white/14 border border-white/12 text-slate-300 hover:text-white transition-colors cursor-pointer text-left"
                >
                  {idea.slice(0, 38)}&hellip;
                </button>
              ))}
            </div>
          </div>

          <div>
            <label htmlFor="studio-audience" className="block text-xs text-slate-300 mb-1">
              Who are you speaking to?
            </label>
            <input
              id="studio-audience"
              type="text"
              value={targetAudience}
              onChange={(e) => setTargetAudience(e.target.value)}
              className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
            />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="studio-objective" className="block text-xs text-slate-300 mb-1">
                Main Goal
              </label>
              <select
                id="studio-objective"
                value={objective}
                onChange={(e) => setObjective(e.target.value as typeof objective)}
                className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
              >
                <option value="reach">Reach new people</option>
                <option value="engagement">Start conversations</option>
                <option value="leads">Attract inquiries</option>
                <option value="community">Build loyalty</option>
                <option value="sales">Promote an offer</option>
              </select>
            </div>
            <div>
              <label htmlFor="studio-tone" className="block text-xs text-slate-300 mb-1">
                Tone
              </label>
              <select
                id="studio-tone"
                value={tone}
                onChange={(e) => setTone(e.target.value as typeof tone)}
                className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
              >
                <option value="educational">Helpful &amp; Clear</option>
                <option value="direct">Short &amp; Direct</option>
                <option value="casual">Friendly &amp; Casual</option>
                <option value="inspirational">Encouraging</option>
                <option value="provocative">Bold &amp; Curious</option>
              </select>
            </div>
          </div>

          <button
            type="submit"
            disabled={isGenerating || !topic.trim()}
            className="w-full py-2.5 rounded-xl ig-gradient-bg text-white text-xs font-semibold inline-flex items-center justify-center gap-2 transition-opacity hover:opacity-95 cursor-pointer disabled:opacity-50 shadow-lg shadow-pink-500/20"
          >
            <Sparkles className={`w-3.5 h-3.5 ${isGenerating ? 'animate-spin' : ''}`} />
            <span>{isGenerating ? 'Writing Your Draft...' : 'Write Ready-to-Post Draft'}</span>
          </button>
        </form>

        {/* Output Editor */}
        <div className="lg:col-span-7 tvx-tile-card p-6 flex flex-col justify-between space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-white/12">
            <div>
              <h2 className="tvx-editorial-heading text-2xl text-white">Your Draft</h2>
              <p className="text-xs text-slate-400">Edit freely, copy in one tap, or send to your planner.</p>
            </div>
            <div className="flex items-center gap-2">
              {qualityLabel && (
                <span className="px-2.5 py-1 rounded-full bg-cyan-500/15 border border-cyan-400/30 text-[11px] font-medium text-cyan-200">
                  {qualityLabel}
                </span>
              )}
              {generatedCaption && (
                <button
                  type="button"
                  onClick={runGenerate}
                  disabled={isGenerating}
                  className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-white/8 hover:bg-white/14 border border-white/15 text-[11px] text-white cursor-pointer disabled:opacity-50"
                >
                  <RotateCw className={`w-3 h-3 ${isGenerating ? 'animate-spin' : ''}`} />
                  <span>Rewrite</span>
                </button>
              )}
            </div>
          </div>

          {generatedCaption ? (
            <div className="space-y-4 flex-1">
              <div>
                <div className="flex items-center justify-between mb-1">
                  <span className="text-xs text-slate-300">Working Title</span>
                  <button
                    type="button"
                    onClick={() => handleCopy('title', generatedTitle)}
                    className="text-[11px] text-slate-300 hover:text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    {copiedField === 'title' ? <Check className="w-3 h-3 text-cyan-300" /> : <Copy className="w-3 h-3" />}
                    <span>{copiedField === 'title' ? 'Copied' : 'Copy'}</span>
                  </button>
                </div>
                <input
                  type="text"
                  value={generatedTitle}
                  onChange={(e) => setGeneratedTitle(e.target.value)}
                  className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
                />
              </div>

              <div>
                <div className="flex items-center justify-between mb-1">
                  <span className="text-xs text-slate-300">Opening Line</span>
                  <button
                    type="button"
                    onClick={() => handleCopy('hook', generatedHook)}
                    className="text-[11px] text-slate-300 hover:text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    {copiedField === 'hook' ? <Check className="w-3 h-3 text-cyan-300" /> : <Copy className="w-3 h-3" />}
                    <span>{copiedField === 'hook' ? 'Copied' : 'Copy'}</span>
                  </button>
                </div>
                <input
                  type="text"
                  value={generatedHook}
                  onChange={(e) => setGeneratedHook(e.target.value)}
                  className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
                />
              </div>

              <div>
                <div className="flex items-center justify-between mb-1">
                  <span className="text-xs text-slate-300">Caption / Script</span>
                  <button
                    type="button"
                    onClick={() => handleCopy('caption', generatedCaption)}
                    className="text-[11px] text-slate-300 hover:text-white inline-flex items-center gap-1 cursor-pointer"
                  >
                    {copiedField === 'caption' ? <Check className="w-3 h-3 text-cyan-300" /> : <Copy className="w-3 h-3" />}
                    <span>{copiedField === 'caption' ? 'Copied' : 'Copy'}</span>
                  </button>
                </div>
                <textarea
                  rows={6}
                  value={generatedCaption}
                  onChange={(e) => setGeneratedCaption(e.target.value)}
                  className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs leading-relaxed"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <span className="text-xs text-slate-300 block mb-1">Closing Question / Action</span>
                  <input
                    type="text"
                    value={generatedCta}
                    onChange={(e) => setGeneratedCta(e.target.value)}
                    className="w-full liquid-glass-input rounded-xl px-3 py-2 text-xs"
                  />
                </div>
                <div>
                  <span className="text-xs text-slate-300 block mb-1">Suggested Hashtags</span>
                  <div className="p-2 rounded-xl bg-white/5 border border-white/12 text-xs min-h-[38px] flex flex-wrap gap-1.5">
                    {generatedHashtags.map((tag) => (
                      <span key={tag} className="text-pink-200 font-medium">
                        {tag}
                      </span>
                    ))}
                  </div>
                </div>
              </div>

              {(recommendedTime || visualDirection) && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
                  {recommendedTime && (
                    <div className="p-3 rounded-xl bg-white/5 border border-white/10 text-[11px] text-slate-300 flex items-start gap-2">
                      <Clock className="w-3.5 h-3.5 text-cyan-300 shrink-0 mt-0.5" />
                      <span><strong className="text-white">Best window:</strong> {recommendedTime}</span>
                    </div>
                  )}
                  {visualDirection && (
                    <div className="p-3 rounded-xl bg-white/5 border border-white/10 text-[11px] text-slate-300 flex items-start gap-2">
                      <Film className="w-3.5 h-3.5 text-pink-300 shrink-0 mt-0.5" />
                      <span><strong className="text-white">Filming tip:</strong> {visualDirection}</span>
                    </div>
                  )}
                </div>
              )}

              <div className="pt-3 border-t border-white/12 flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={handleCopyAll}
                    className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-white/8 hover:bg-white/14 border border-white/15 text-xs font-medium text-white cursor-pointer transition-colors"
                  >
                    {copiedField === 'all' ? <Check className="w-3.5 h-3.5 text-cyan-300" /> : <Copy className="w-3.5 h-3.5" />}
                    <span>{copiedField === 'all' ? 'Copied All' : 'Copy Full Post'}</span>
                  </button>
                  {sentToPlanner && (
                    <span className="text-xs text-cyan-300">Saved in Planner.</span>
                  )}
                </div>
                <button
                  type="button"
                  onClick={handleSendToPlanner}
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl ig-gradient-bg text-xs font-semibold text-white cursor-pointer transition-opacity hover:opacity-95"
                >
                  <CalendarPlus className="w-3.5 h-3.5" />
                  <span>Save to Content Calendar</span>
                </button>
              </div>
            </div>
          ) : (
            <div className="py-20 text-center space-y-2">
              <Sparkles className="w-7 h-7 text-pink-300/80 mx-auto" />
              <p className="tvx-editorial-heading text-2xl text-white">Your next post starts here</p>
              <p className="text-xs text-slate-400 max-w-sm mx-auto">
                Fill in the short brief on the left and click &ldquo;Write Ready-to-Post Draft&rdquo; to get a clear, natural draft with a hook, caption, and hashtags.
              </p>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
