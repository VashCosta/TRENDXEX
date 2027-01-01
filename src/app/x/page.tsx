'use client';

import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Cell,
  PieChart,
  Pie,
} from 'recharts';
import {
  RefreshCw,
  Download,
  ExternalLink,
  Search,
  Sparkles,
  FileText,
  Hash,
  BarChart3,
  ShieldCheck,
  Users,
  MessageSquare,
  Calendar,
  Upload,
  Settings,
  Plus,
  Trash2,
  Send,
  AlertCircle,
  CheckCircle2,
  Layers,
  Info,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { UrlInputBox } from '@/components/trendvex/UrlInputBox';
import { XIcon } from '@/components/trendvex/PlatformIcons';

type TabKey =
  | 'overview'
  | 'posts'
  | 'hashtags'
  | 'sentiment'
  | 'competitors'
  | 'advisor'
  | 'strategy'
  | 'import'
  | 'providers';

interface IntelPost {
  post_id: string;
  handle: string;
  author: string;
  text: string;
  url: string;
  published_at: string | null;
  likes: number | null;
  replies: number | null;
  reposts: number | null;
  quotes: number | null;
  impressions: number | null;
  followers: number | null;
  hashtags: string[];
  sentiment: string;
  category: string;
  provenance: string;
  source_provider: string;
  retrieved_at: string;
}

interface CompetitorRow {
  handle: string;
  display_name: string;
  notes: string;
  posts_retrieved: number;
  top_hashtags: string[];
  categories: Record<string, number>;
  avg_likes: number | null;
  follower_growth: string;
  added_at: string;
}

interface ManualResearchRow {
  id: string;
  source_label: string;
  topic: string;
  summary: string;
  source_urls: string[];
  provenance: string;
  imported_at: string;
}

interface UsageRow {
  id: string;
  provider: string;
  model: string;
  operation: string;
  status: string;
  billable_attempt: boolean;
  estimated_cost_usd: number;
  cache_hit: boolean;
  created_at: string;
}

interface ProviderStatusPayload {
  free_only_mode: boolean;
  x_data_provider: {
    x_api_enabled?: boolean;
    x_api_access_mode?: string;
    x_api_allow_billable_reads?: boolean;
    x_api_monthly_budget_usd?: number;
    billable_reads_permitted?: boolean;
    x_retrieval_mode?: string;
    active_provider?: string;
    paid_api_enabled?: boolean;
    data_source_label?: string;
    bearer_configured?: boolean;
    credit_cooldown_active?: boolean;
    last_credit_error?: string | null;
  };
  gemini_ai_provider: {
    provider: string;
    enabled: boolean;
    configured: boolean;
    free_only: boolean;
    search_grounding: boolean;
    model: string;
    cache_entries: number;
    status: string;
  };
  grok_ai_provider: {
    provider: string;
    enabled: boolean;
    allow_billable_api: boolean;
    key_type: string;
    model: string;
    manual_import_supported: boolean;
    status: string;
    note: string;
  };
  groq_compat_ready: boolean;
  estimated_total_spend_usd: number;
  recent_usage: UsageRow[];
}

interface IntelOverviewPayload {
  generated_at: string;
  providers: ProviderStatusPayload;
  total_posts: number;
  sample_warning: string | null;
  performance: {
    followers: number | string;
    avg_likes: number | string;
    avg_replies: number | string;
    avg_reposts: number | string;
    avg_impressions: number | string;
    engagement_rate: string;
    engagement_formula: string;
  };
  posts: IntelPost[];
  observed_hashtags: Array<{ hashtag: string; count: number; pct: number }>;
  co_occurring_hashtags: Array<{ pair: string; count: number; pct: number }>;
  ai_suggested_hashtags: string[];
  keywords: Array<{ keyword: string; count: number; pct: number }>;
  sentiment_chart: Array<{ sentiment: string; count: number; pct: number }>;
  sentiment_label: string;
  category_chart: Array<{ category: string; count: number; pct: number }>;
  posting_frequency: Array<{ date: string; posts: number }>;
  competitors: CompetitorRow[];
  manual_research: ManualResearchRow[];
}

interface AdvisorMessage {
  role: 'user' | 'assistant';
  text: string;
  provider?: string;
  model?: string;
  provenance?: string;
  highlights?: string[];
  limitations?: string;
}

interface StrategyResponse {
  provider?: string;
  provenance?: string;
  topic_clusters?: string[];
  calendar?: Array<{
    day: string;
    format: string;
    hook: string;
    outline: string;
    hashtags?: string[];
  }>;
  general_note?: string;
}

const CHART_PALETTE = ['#38BDF8', '#6366F1', '#A855F7', '#EC4899', '#F59E0B', '#10B981', '#F43F5E', '#64748B'];

const PROVENANCE_STYLE: Record<string, string> = {
  LIVE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  LOCALLY_CALCULATED: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
  POST_DETAILS: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
  AI_CLASSIFIED: 'bg-fuchsia-500/15 text-fuchsia-300 border-fuchsia-500/30',
  USER_IMPORTED: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
};

const QUICK_PROMPTS = [
  'Summarize my stored X posts in plain English.',
  'Which hashtags and keywords show up most often?',
  'What content opportunities am I missing right now?',
  'Suggest 3 hooks to test this week without clickbait.',
];

function displayMetric(val: number | string | null | undefined): string {
  if (val === null || val === undefined || val === '' || val === 'N/A') return 'N/A';
  if (typeof val === 'number') return val.toLocaleString();
  return String(val);
}

function ProvenanceBadge({ value }: { value: string }) {
  const cls = PROVENANCE_STYLE[value] ?? 'bg-slate-700/50 text-slate-300 border-slate-600/40';
  return (
    <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-medium border tracking-wide ${cls}`}>
      {value.replace(/_/g, ' ')}
    </span>
  );
}

const SAMPLE_JSON_TEMPLATE = JSON.stringify(
  {
    competitor: false,
    posts: [
      {
        post_id: 'sample-1001',
        handle: 'trendvex_demo',
        author: 'Trendvex Sample',
        text: 'Testing concise hooks for #AIAnalytics — what metric do you track first every Monday?',
        published_at: '2026-12-29',
        likes: 42,
        replies: 11,
        reposts: 7,
        impressions: 1280,
      },
    ],
  },
  null,
  2
);

const SAMPLE_CSV_TEMPLATE = `post_id,handle,author,text,date,likes,replies,reposts,impressions
csv-1001,creator_a,Creator A,"Quick guide to hooks on X #ContentStrategy #Growth",2026-12-28,28,6,4,950
csv-1002,creator_a,Creator A,"Which format drives better replies for you: polls or threads?",2026-12-29,34,15,5,1120`;

export default function XIntelligenceDashboardPage() {
  const [data, setData] = useState<IntelOverviewPayload | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<TabKey>('overview');
  const [banner, setBanner] = useState<{ type: 'ok' | 'err'; msg: string } | null>(null);

  // Post explorer state
  const [searchQuery, setSearchQuery] = useState('');
  const [hashtagFilter, setHashtagFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState<'date' | 'likes' | 'impressions'>('date');

  // Competitor form
  const [compHandle, setCompHandle] = useState('');
  const [compDisplay, setCompDisplay] = useState('');
  const [compNotes, setCompNotes] = useState('');
  const [compSaving, setCompSaving] = useState(false);

  // AI Growth Advisor
  const [advisorInput, setAdvisorInput] = useState('');
  const [advisorLoading, setAdvisorLoading] = useState(false);
  const [messages, setMessages] = useState<AdvisorMessage[]>([]);

  // Strategy generator
  const [strategyNiche, setStrategyNiche] = useState('');
  const [strategyLoading, setStrategyLoading] = useState(false);
  const [strategyResult, setStrategyResult] = useState<StrategyResponse | null>(null);

  // Import forms
  const [csvText, setCsvText] = useState('');
  const [csvAsComp, setCsvAsComp] = useState(false);
  const [jsonText, setJsonText] = useState(SAMPLE_JSON_TEMPLATE);
  const [jsonAsComp, setJsonAsComp] = useState(false);
  const [grokTopic, setGrokTopic] = useState('');
  const [grokSummary, setGrokSummary] = useState('');
  const [grokUrls, setGrokUrls] = useState('');
  const [importing, setImporting] = useState(false);

  const loadOverview = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await fetch('/api/x/intel/overview', { cache: 'no-store' });
      if (!res.ok) {
        const body = await res.json().catch(() => ({}));
        throw new Error(body?.detail || `HTTP ${res.status}`);
      }
      const payload: IntelOverviewPayload = await res.json();
      setData(payload);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load X Intelligence Engine.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadOverview();
  }, [loadOverview]);

  const notify = (type: 'ok' | 'err', msg: string) => {
    setBanner({ type, msg });
    window.setTimeout(() => {
      setBanner((prev) => (prev?.msg === msg ? null : prev));
    }, 5000);
  };

  const filteredPosts = useMemo(() => {
    if (!data?.posts) return [];
    const q = searchQuery.trim().toLowerCase();
    return [...data.posts]
      .filter((p) => {
        if (q) {
          const hay = `${p.text} ${p.handle} ${p.author} ${(p.hashtags || []).join(' ')}`.toLowerCase();
          if (!hay.includes(q)) return false;
        }
        if (hashtagFilter !== 'ALL') {
          const hasTag = (p.hashtags || []).some((t) => t.toLowerCase() === hashtagFilter.toLowerCase());
          if (!hasTag) return false;
        }
        return true;
      })
      .sort((a, b) => {
        if (sortBy === 'likes') return (b.likes ?? -1) - (a.likes ?? -1);
        if (sortBy === 'impressions') return (b.impressions ?? -1) - (a.impressions ?? -1);
        return (b.published_at || b.retrieved_at || '').localeCompare(a.published_at || a.retrieved_at || '');
      });
  }, [data?.posts, searchQuery, hashtagFilter, sortBy]);

  const handleCsvFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    setCsvText(text);
    notify('ok', `Loaded "${file.name}". Click Import CSV to save and analyse.`);
  };

  const handleImportCsv = async () => {
    if (!csvText.trim()) return notify('err', 'Paste CSV content or upload a CSV file first.');
    setImporting(true);
    try {
      const res = await fetch('/api/x/intel/import/csv', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ csv: csvText, competitor: csvAsComp }),
      });
      const out = await res.json();
      if (!res.ok || out.error) throw new Error(out.error || out.detail || 'CSV import failed.');
      notify('ok', `Imported ${out.imported ?? 0} post(s), skipped ${out.duplicates_skipped ?? 0} duplicate(s).`);
      await loadOverview();
    } catch (err) {
      notify('err', err instanceof Error ? err.message : 'CSV import failed.');
    } finally {
      setImporting(false);
    }
  };

  const handleImportJson = async () => {
    setImporting(true);
    try {
      const parsed = JSON.parse(jsonText);
      const posts = Array.isArray(parsed) ? parsed : parsed?.posts;
      if (!Array.isArray(posts)) throw new Error('JSON must be an array of posts or { "posts": [...] }.');
      const res = await fetch('/api/x/intel/import/json', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ posts, competitor: jsonAsComp }),
      });
      const out = await res.json();
      if (!res.ok) throw new Error(out.detail || 'JSON import failed.');
      notify('ok', `Imported ${out.imported ?? 0} post(s), skipped ${out.duplicates_skipped ?? 0} duplicate(s).`);
      await loadOverview();
    } catch (err) {
      notify('err', err instanceof Error ? err.message : 'Invalid JSON format.');
    } finally {
      setImporting(false);
    }
  };

  const handleImportGrokResearch = async () => {
    if (!grokSummary.trim()) return notify('err', 'Enter the research summary before saving.');
    setImporting(true);
    try {
      const urls = grokUrls
        .split('\n')
        .map((u) => u.trim())
        .filter((u) => /^https?:\/\//i.test(u));
      const res = await fetch('/api/x/intel/import/grok-research', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          topic: grokTopic.trim() || 'X Topic Research',
          summary: grokSummary.trim(),
          source_urls: urls,
          source_label: 'GROK_MANUAL_IMPORT',
        }),
      });
      if (!res.ok) throw new Error('Failed to save manual research.');
      setGrokTopic('');
      setGrokSummary('');
      setGrokUrls('');
      notify('ok', 'Manual Grok research saved with USER_IMPORTED provenance.');
      await loadOverview();
    } catch (err) {
      notify('err', err instanceof Error ? err.message : 'Research import failed.');
    } finally {
      setImporting(false);
    }
  };

  const handleAddCompetitor = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!compHandle.trim()) return;
    setCompSaving(true);
    try {
      const res = await fetch('/api/x/intel/competitors', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          handle: compHandle.trim(),
          display_name: compDisplay.trim(),
          notes: compNotes.trim(),
        }),
      });
      if (!res.ok) throw new Error('Could not save competitor.');
      setCompHandle('');
      setCompDisplay('');
      setCompNotes('');
      notify('ok', 'Competitor handle added for comparison across stored/imported posts.');
      await loadOverview();
    } catch (err) {
      notify('err', err instanceof Error ? err.message : 'Competitor save failed.');
    } finally {
      setCompSaving(false);
    }
  };

  const handleDeleteCompetitor = async (handle: string) => {
    try {
      const res = await fetch(`/api/x/intel/competitors/${encodeURIComponent(handle)}`, { method: 'DELETE' });
      if (!res.ok) throw new Error('Delete failed.');
      notify('ok', `Removed @${handle}.`);
      await loadOverview();
    } catch {
      notify('err', `Could not remove @${handle}.`);
    }
  };

  const handleAskAdvisor = async (customQ?: string) => {
    const q = (customQ ?? advisorInput).trim();
    if (!q) return;
    setAdvisorInput('');
    setMessages((prev) => [...prev, { role: 'user', text: q }]);
    setAdvisorLoading(true);
    try {
      const res = await fetch('/api/x/intel/advisor', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ question: q }),
      });
      const out = await res.json();
      if (!res.ok) throw new Error(out.detail || 'Advisor error.');
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: String(out.answer || 'No answer returned.'),
          provider: out.provider,
          model: out.model,
          provenance: out.provenance,
          highlights: Array.isArray(out.highlights) ? out.highlights.map(String) : undefined,
          limitations: out.data_limitations ? String(out.data_limitations) : undefined,
        },
      ]);
      await loadOverview();
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: err instanceof Error ? err.message : 'Unable to reach AI Growth Advisor.',
          provider: 'ERROR',
        },
      ]);
    } finally {
      setAdvisorLoading(false);
    }
  };

  const handleGenerateStrategy = async () => {
    setStrategyLoading(true);
    try {
      const res = await fetch('/api/x/intel/strategy', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ niche: strategyNiche.trim() }),
      });
      const out: StrategyResponse = await res.json();
      if (!res.ok) throw new Error('Strategy generation failed.');
      setStrategyResult(out);
      notify('ok', `7-day strategy generated via ${out.provider || 'local engine'}.`);
      await loadOverview();
    } catch (err) {
      notify('err', err instanceof Error ? err.message : 'Strategy generation failed.');
    } finally {
      setStrategyLoading(false);
    }
  };

  const tabs: Array<{ id: TabKey; label: string; icon: React.ComponentType<{ className?: string }> }> = [
    { id: 'overview', label: 'Overview', icon: BarChart3 },
    { id: 'posts', label: 'Post Explorer', icon: FileText },
    { id: 'hashtags', label: 'Hashtags & Trends', icon: Hash },
    { id: 'sentiment', label: 'Sentiment', icon: MessageSquare },
    { id: 'competitors', label: 'Competitors', icon: Users },
    { id: 'advisor', label: 'AI Advisor', icon: Sparkles },
    { id: 'strategy', label: '7-Day Strategy', icon: Calendar },
    { id: 'import', label: 'Import & Grok', icon: Upload },
    { id: 'providers', label: 'Reports & Guards', icon: Settings },
  ];

  const xStatus = data?.providers?.x_data_provider;
  const gemStatus = data?.providers?.gemini_ai_provider;
  const grokStatus = data?.providers?.grok_ai_provider;
  const freeOnly = data?.providers?.free_only_mode ?? true;

  return (
    <AppLayout
      title="X Intelligence Engine"
      subtitle="X content analytics, smart insights, research notes & strategy plans"
      hideGlobalFilters
      actions={
        <div className="flex items-center gap-2">
          <a
            href="/api/x/intel/export/csv"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 transition"
          >
            <Download className="h-3.5 w-3.5" />
            CSV
          </a>
          <button
            onClick={() => void loadOverview()}
            disabled={loading}
            className="inline-flex items-center gap-1.5 rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white hover:bg-slate-800 transition disabled:opacity-60"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>
      }
    >
      {/* Sleek Dark Charcoal / Obsidian Intelligence Workspace */}
      <div className="rounded-2xl bg-[#0B0E14] text-slate-100 border border-slate-800/90 shadow-2xl overflow-hidden">
        {/* Top Hero Strip */}
        <div className="px-5 py-5 sm:px-7 border-b border-slate-800/80 bg-gradient-to-r from-[#0B0E14] via-[#111827] to-[#0B0E14]">
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div className="space-y-1.5">
              <div className="flex flex-wrap items-center gap-2">
                <div className="inline-flex items-center gap-2 rounded-lg bg-slate-800/80 border border-slate-700/70 px-2.5 py-1">
                  <XIcon className="h-3.5 w-3.5 text-white" />
                  <span className="text-xs font-semibold tracking-wide text-slate-100">X INTELLIGENCE</span>
                </div>
                <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 border border-emerald-500/30 px-2.5 py-0.5 text-[11px] font-medium text-emerald-300">
                  <ShieldCheck className="h-3 w-3" />
                  {freeOnly ? 'FREE-ONLY GUARD ACTIVE ($0.00)' : 'CUSTOM BUDGET MODE'}
                </span>
                <span className="inline-flex items-center gap-1 rounded-full bg-sky-500/15 border border-sky-500/30 px-2.5 py-0.5 text-[11px] font-medium text-sky-300">
                  X Mode: {xStatus?.x_api_access_mode || 'UNKNOWN'}
                </span>
                <span className="inline-flex items-center gap-1 rounded-full bg-fuchsia-500/15 border border-fuchsia-500/30 px-2.5 py-0.5 text-[11px] font-medium text-fuchsia-300">
                  AI Intelligence: Active
                </span>
              </div>
              <p className="text-xs sm:text-sm text-slate-400">
                Public post metadata and saved records — unavailable metrics are marked <span className="text-slate-200 font-medium">N/A</span>, never fake zeroes.
              </p>
            </div>
            <div className="w-full lg:w-[390px]">
              <UrlInputBox />
            </div>
          </div>

          {banner && (
            <div
              className={`mt-4 flex items-center gap-2 rounded-xl px-3.5 py-2.5 text-xs border ${
                banner.type === 'ok'
                  ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-200'
                  : 'bg-rose-500/10 border-rose-500/30 text-rose-200'
              }`}
            >
              {banner.type === 'ok' ? <CheckCircle2 className="h-4 w-4 shrink-0" /> : <AlertCircle className="h-4 w-4 shrink-0" />}
              <span>{banner.msg}</span>
            </div>
          )}

          {error && (
            <div className="mt-4 flex items-center gap-2 rounded-xl px-3.5 py-2.5 text-xs border bg-rose-500/10 border-rose-500/30 text-rose-200">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}
        </div>

        {/* Navigation Tabs */}
        <div className="px-3 sm:px-5 border-b border-slate-800/80 bg-[#0E131D] overflow-x-auto">
          <div className="flex items-center gap-1 min-w-max py-2">
            {tabs.map((tab) => {
              const Icon = tab.icon;
              const active = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  onClick={() => setActiveTab(tab.id)}
                  className={`inline-flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-medium transition ${
                    active
                      ? 'bg-slate-800 text-white border border-slate-600/70 shadow-sm'
                      : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/40 border border-transparent'
                  }`}
                >
                  <Icon className={`h-3.5 w-3.5 ${active ? 'text-sky-400' : 'text-slate-500'}`} />
                  {tab.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Main Workspace Body */}
        <div className="p-5 sm:p-7 space-y-6">
          {loading && !data ? (
            <div className="py-16 text-center text-sm text-slate-400">
              Loading X Intelligence Engine...
            </div>
          ) : null}

          {data?.sample_warning && activeTab !== 'providers' && (
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-amber-500/30 bg-amber-500/10 px-4 py-2.5 text-xs text-amber-200">
              <div className="flex items-center gap-2">
                <Info className="h-4 w-4 shrink-0" />
                <span>{data.sample_warning}</span>
              </div>
              <button
                onClick={() => setActiveTab('import')}
                className="underline font-medium hover:text-white"
              >
                Import CSV / JSON →
              </button>
            </div>
          )}

          {/* TAB 1: OVERVIEW */}
          {data && activeTab === 'overview' && (
            <div className="space-y-6">
              {/* KPI Grid */}
              <div className="grid grid-cols-2 lg:grid-cols-5 gap-3 sm:gap-4">
                {[
                  { label: 'Saved Posts', value: displayMetric(data.total_posts), prov: 'LOCALLY_CALCULATED' },
                  { label: 'Followers', value: displayMetric(data.performance.followers), prov: data.performance.followers === 'N/A' ? 'POST_DETAILS' : 'LIVE' },
                  { label: 'Avg Likes', value: displayMetric(data.performance.avg_likes), prov: data.performance.avg_likes === 'N/A' ? 'POST_DETAILS' : 'LOCALLY_CALCULATED' },
                  { label: 'Avg Views', value: displayMetric(data.performance.avg_impressions), prov: data.performance.avg_impressions === 'N/A' ? 'POST_DETAILS' : 'LOCALLY_CALCULATED' },
                  { label: 'Reaction Rate', value: displayMetric(data.performance.engagement_rate), prov: data.performance.engagement_rate === 'N/A' ? 'POST_DETAILS' : 'LOCALLY_CALCULATED' },
                ].filter((kpi) => kpi.value !== 'N/A' && kpi.value !== 'Unavailable').map((kpi) => (
                  <div key={kpi.label} className="rounded-xl bg-[#111621] border border-slate-800/80 p-4 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-[11px] font-medium uppercase tracking-wider text-slate-400">{kpi.label}</span>
                    </div>
                    <div className="text-xl sm:text-2xl font-semibold text-white tracking-tight">{kpi.value}</div>
                    <ProvenanceBadge value={kpi.prov} />
                  </div>
                ))}
              </div>

              <div className="text-[11px] text-slate-400 flex flex-wrap items-center gap-2">
                <span>Engagement formula:</span>
                <span className="text-slate-300 font-mono">{data.performance.engagement_formula}</span>
                <span className="ml-auto">Synced: {new Date(data.generated_at).toLocaleString()}</span>
              </div>

              {/* Charts */}
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5">
                  <div className="flex items-center justify-between mb-4">
                    <div>
                      <h3 className="text-sm font-semibold text-white">Posting Frequency</h3>
                      <p className="text-xs text-slate-400">Grouped by published date from stored posts</p>
                    </div>
                    <ProvenanceBadge value="LOCALLY_CALCULATED" />
                  </div>
                  {data.posting_frequency.length > 0 ? (
                    <div className="h-56">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.posting_frequency}>
                          <CartesianGrid strokeDasharray="3 3" stroke="#1E293B" />
                          <XAxis dataKey="date" tick={{ fill: '#94A3B8', fontSize: 11 }} />
                          <YAxis allowDecimals={false} tick={{ fill: '#94A3B8', fontSize: 11 }} />
                          <Tooltip contentStyle={{ backgroundColor: '#0F172A', borderColor: '#334155', color: '#F8FAFC', borderRadius: 8 }} />
                          <Bar dataKey="posts" fill="#38BDF8" radius={[6, 6, 0, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  ) : (
                    <div className="h-56 flex items-center justify-center text-xs text-slate-500">
                      No dated posts available yet. Import CSV/JSON or analyze a post URL.
                    </div>
                  )}
                </div>

                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5">
                  <div className="flex items-center justify-between mb-4">
                    <div>
                      <h3 className="text-sm font-semibold text-white">Content Categories</h3>
                      <p className="text-xs text-slate-400">Rule-based grouping from actual wording</p>
                    </div>
                    <ProvenanceBadge value="LOCALLY_CALCULATED" />
                  </div>
                  {data.category_chart.length > 0 ? (
                    <div className="h-56">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.category_chart} layout="vertical" margin={{ left: 20 }}>
                          <CartesianGrid strokeDasharray="3 3" stroke="#1E293B" />
                          <XAxis type="number" allowDecimals={false} tick={{ fill: '#94A3B8', fontSize: 11 }} />
                          <YAxis type="category" dataKey="category" width={110} tick={{ fill: '#CBD5E1', fontSize: 11 }} />
                          <Tooltip contentStyle={{ backgroundColor: '#0F172A', borderColor: '#334155', color: '#F8FAFC', borderRadius: 8 }} />
                          <Bar dataKey="count" radius={[0, 6, 6, 0]}>
                            {data.category_chart.map((_, i) => (
                              <Cell key={i} fill={CHART_PALETTE[i % CHART_PALETTE.length]} />
                            ))}
                          </Bar>
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  ) : (
                    <div className="h-56 flex items-center justify-center text-xs text-slate-500">
                      No categorized posts stored yet.
                    </div>
                  )}
                </div>
              </div>

              {/* Provenance Legend */}
              <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-4 flex flex-wrap items-center gap-3 text-xs text-slate-400">
                <Layers className="h-4 w-4 text-sky-400 shrink-0" />
                <span className="font-medium text-slate-200">Where These Numbers Come From:</span>
                <ProvenanceBadge value="LIVE" />
                <ProvenanceBadge value="POST_DETAILS" />
                <ProvenanceBadge value="LOCALLY_CALCULATED" />
                <ProvenanceBadge value="AI_CLASSIFIED" />
                <ProvenanceBadge value="USER_IMPORTED" />
              </div>
            </div>
          )}

          {/* TAB 2: POST EXPLORER */}
          {data && activeTab === 'posts' && (
            <div className="space-y-4">
              <div className="flex flex-col sm:flex-row gap-3">
                <div className="relative flex-1">
                  <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-500" />
                  <input
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                    placeholder="Search post wording, @handle, or hashtag..."
                    className="w-full rounded-xl bg-[#111621] border border-slate-700/80 pl-9 pr-3 py-2 text-xs text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-sky-500"
                  />
                </div>
                <select
                  value={hashtagFilter}
                  onChange={(e) => setHashtagFilter(e.target.value)}
                  className="rounded-xl bg-[#111621] border border-slate-700/80 px-3 py-2 text-xs text-slate-200"
                >
                  <option value="ALL">All Hashtags</option>
                  {data.observed_hashtags.map((h) => (
                    <option key={h.hashtag} value={h.hashtag}>{h.hashtag} ({h.count})</option>
                  ))}
                </select>
                <select
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value as 'date' | 'likes' | 'impressions')}
                  className="rounded-xl bg-[#111621] border border-slate-700/80 px-3 py-2 text-xs text-slate-200"
                >
                  <option value="date">Sort: Date</option>
                  <option value="likes">Sort: Likes</option>
                  <option value="impressions">Sort: Impressions</option>
                </select>
              </div>

              <div className="overflow-x-auto rounded-xl border border-slate-800/80 bg-[#111621]">
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-900/80 text-slate-400 uppercase tracking-wider text-[10px] border-b border-slate-800">
                    <tr>
                      <th className="px-4 py-3">Post & Author</th>
                      <th className="px-3 py-3">Source</th>
                      <th className="px-3 py-3">Sentiment (AI)</th>
                      <th className="px-3 py-3 text-right">Likes</th>
                      <th className="px-3 py-3 text-right">Replies</th>
                      <th className="px-3 py-3 text-right">Reposts</th>
                      <th className="px-3 py-3 text-right">Impressions</th>
                      <th className="px-3 py-3 text-right">Link</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/70">
                    {filteredPosts.map((p) => (
                      <tr key={p.post_id} className="hover:bg-slate-800/30 transition">
                        <td className="px-4 py-3 max-w-md">
                          <div className="flex items-center gap-2 mb-1">
                            <span className="font-semibold text-white">{p.author}</span>
                            <span className="text-slate-500">@{p.handle}</span>
                            <span className="text-[10px] text-slate-500">{p.published_at || 'Date N/A'}</span>
                          </div>
                          <p className="text-slate-300 leading-relaxed line-clamp-3">{p.text}</p>
                        </td>
                        <td className="px-3 py-3 align-top">
                          <ProvenanceBadge value={p.provenance} />
                        </td>
                        <td className="px-3 py-3 align-top text-slate-300">{p.sentiment}</td>
                        <td className="px-3 py-3 align-top text-right font-mono text-slate-200">{displayMetric(p.likes)}</td>
                        <td className="px-3 py-3 align-top text-right font-mono text-slate-200">{displayMetric(p.replies)}</td>
                        <td className="px-3 py-3 align-top text-right font-mono text-slate-200">{displayMetric(p.reposts)}</td>
                        <td className="px-3 py-3 align-top text-right font-mono text-slate-200">{displayMetric(p.impressions)}</td>
                        <td className="px-3 py-3 align-top text-right">
                          {p.url && (
                            <a href={p.url} target="_blank" rel="noreferrer" className="inline-flex items-center text-sky-400 hover:text-sky-300">
                              <ExternalLink className="h-3.5 w-3.5" />
                            </a>
                          )}
                        </td>
                      </tr>
                    ))}
                    {filteredPosts.length === 0 && (
                      <tr>
                        <td colSpan={8} className="px-4 py-10 text-center text-slate-500">
                          No posts match your filter. Try clearing the search or importing a CSV/JSON file.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* TAB 3: HASHTAGS & TRENDS */}
          {data && activeTab === 'hashtags' && (
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
              <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-semibold text-white">Observed Hashtags</h3>
                    <p className="text-xs text-slate-400">Extracted directly from stored posts — not claimed as global trends</p>
                  </div>
                  <ProvenanceBadge value="LOCALLY_CALCULATED" />
                </div>
                {data.observed_hashtags.length > 0 ? (
                  <div className="space-y-2.5">
                    {data.observed_hashtags.map((h) => (
                      <div key={h.hashtag} className="space-y-1">
                        <div className="flex justify-between text-xs">
                          <span className="text-sky-300 font-medium">{h.hashtag}</span>
                          <span className="text-slate-400">{h.count} posts ({h.pct}%)</span>
                        </div>
                        <div className="h-1.5 rounded-full bg-slate-800 overflow-hidden">
                          <div className="h-full bg-gradient-to-r from-sky-400 to-indigo-500 rounded-full" style={{ width: `${Math.min(100, h.pct)}%` }} />
                        </div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <p className="text-xs text-slate-500 py-6 text-center">No hashtags observed in stored posts yet.</p>
                )}

                <div className="pt-4 border-t border-slate-800 space-y-2">
                  <div className="flex items-center justify-between">
                    <h4 className="text-xs font-semibold text-slate-200">Co-occurring Hashtag Pairs</h4>
                    <span className="text-[10px] text-slate-500">{data.co_occurring_hashtags.length} pairs</span>
                  </div>
                  {data.co_occurring_hashtags.length > 0 ? (
                    <div className="flex flex-wrap gap-2">
                      {data.co_occurring_hashtags.map((pair) => (
                        <span key={pair.pair} className="rounded-lg bg-slate-800/80 border border-slate-700 px-2.5 py-1 text-[11px] text-slate-300">
                          {pair.pair} <span className="text-slate-500">({pair.count})</span>
                        </span>
                      ))}
                    </div>
                  ) : (
                    <p className="text-xs text-slate-500">No multi-hashtag pairs detected in the current sample.</p>
                  )}
                </div>
              </div>

              <div className="space-y-5">
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-3">
                  <div className="flex items-center justify-between">
                    <div>
                      <h3 className="text-sm font-semibold text-white">AI-Suggested Hashtags to Test</h3>
                      <p className="text-xs text-slate-400">Separated from observed data — derived from frequent wording</p>
                    </div>
                    <ProvenanceBadge value="AI_CLASSIFIED" />
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {data.ai_suggested_hashtags.map((tag) => (
                      <span key={tag} className="rounded-full bg-fuchsia-500/15 border border-fuchsia-500/30 px-3 py-1 text-xs font-medium text-fuchsia-200">
                        {tag}
                      </span>
                    ))}
                    {data.ai_suggested_hashtags.length === 0 && (
                      <span className="text-xs text-slate-500">Add more posts to derive hashtag suggestions.</span>
                    )}
                  </div>
                </div>

                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5">
                  <div className="flex items-center justify-between mb-3">
                    <h3 className="text-sm font-semibold text-white">Top Keywords</h3>
                    <ProvenanceBadge value="LOCALLY_CALCULATED" />
                  </div>
                  {data.keywords.length > 0 ? (
                    <div className="h-56">
                      <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={data.keywords.slice(0, 10)}>
                          <CartesianGrid strokeDasharray="3 3" stroke="#1E293B" />
                          <XAxis dataKey="keyword" tick={{ fill: '#94A3B8', fontSize: 10 }} angle={-20} textAnchor="end" height={45} />
                          <YAxis allowDecimals={false} tick={{ fill: '#94A3B8', fontSize: 11 }} />
                          <Tooltip contentStyle={{ backgroundColor: '#0F172A', borderColor: '#334155', color: '#F8FAFC', borderRadius: 8 }} />
                          <Bar dataKey="count" fill="#818CF8" radius={[5, 5, 0, 0]} />
                        </BarChart>
                      </ResponsiveContainer>
                    </div>
                  ) : (
                    <p className="text-xs text-slate-500 py-8 text-center">No keywords extracted yet.</p>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* TAB 4: SENTIMENT */}
          {data && activeTab === 'sentiment' && (
            <div className="space-y-5">
              <div className="rounded-xl border border-fuchsia-500/30 bg-fuchsia-500/10 px-4 py-3 flex items-center justify-between gap-3 text-xs text-fuchsia-200">
                <div className="flex items-center gap-2">
                  <Sparkles className="h-4 w-4 shrink-0" />
                  <span><strong>Disclosure:</strong> {data.sentiment_label}. Always inspect the original wording in Post Explorer.</span>
                </div>
                <ProvenanceBadge value="AI_CLASSIFIED" />
              </div>

              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5">
                  <h3 className="text-sm font-semibold text-white mb-4">Sentiment Distribution (8 Categories)</h3>
                  {data.sentiment_chart.length > 0 ? (
                    <div className="h-64">
                      <ResponsiveContainer width="100%" height="100%">
                        <PieChart>
                          <Pie data={data.sentiment_chart} dataKey="count" nameKey="sentiment" cx="50%" cy="50%" innerRadius={55} outerRadius={90} paddingAngle={3}>
                            {data.sentiment_chart.map((_, i) => (
                              <Cell key={i} fill={CHART_PALETTE[i % CHART_PALETTE.length]} />
                            ))}
                          </Pie>
                          <Tooltip contentStyle={{ backgroundColor: '#0F172A', borderColor: '#334155', color: '#F8FAFC', borderRadius: 8 }} />
                        </PieChart>
                      </ResponsiveContainer>
                    </div>
                  ) : (
                    <p className="text-xs text-slate-500 py-12 text-center">No posts available to classify.</p>
                  )}
                </div>

                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-3">
                  <h3 className="text-sm font-semibold text-white">Breakdown by Category</h3>
                  {data.sentiment_chart.map((s, i) => (
                    <div key={s.sentiment} className="flex items-center justify-between text-xs border-b border-slate-800/60 pb-2 last:border-b-0">
                      <div className="flex items-center gap-2">
                        <span className="h-2.5 w-2.5 rounded-full" style={{ backgroundColor: CHART_PALETTE[i % CHART_PALETTE.length] }} />
                        <span className="text-slate-200">{s.sentiment}</span>
                      </div>
                      <span className="text-slate-400 font-mono">{s.count} ({s.pct}%)</span>
                    </div>
                  ))}
                  {data.sentiment_chart.length === 0 && (
                    <p className="text-xs text-slate-500">Import posts or analyse an X link to populate sentiment.</p>
                  )}
                </div>
              </div>
            </div>
          )}

          {/* TAB 5: COMPETITORS */}
          {data && activeTab === 'competitors' && (
            <div className="space-y-5">
              <form onSubmit={handleAddCompetitor} className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 grid grid-cols-1 md:grid-cols-4 gap-3">
                <input
                  value={compHandle}
                  onChange={(e) => setCompHandle(e.target.value)}
                  placeholder="@handle (e.g. WWE)"
                  required
                  className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-slate-100 placeholder:text-slate-500"
                />
                <input
                  value={compDisplay}
                  onChange={(e) => setCompDisplay(e.target.value)}
                  placeholder="Display name (optional)"
                  className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-slate-100 placeholder:text-slate-500"
                />
                <input
                  value={compNotes}
                  onChange={(e) => setCompNotes(e.target.value)}
                  placeholder="Comparison focus (optional)"
                  className="rounded-lg bg-slate-900 border border-slate-700 px-3 py-2 text-xs text-slate-100 placeholder:text-slate-500"
                />
                <button
                  type="submit"
                  disabled={compSaving}
                  className="inline-flex items-center justify-center gap-1.5 rounded-lg bg-sky-500 hover:bg-sky-400 text-slate-950 font-semibold text-xs px-4 py-2 transition disabled:opacity-60"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Track Handle
                </button>
              </form>

              {data.competitors.length > 0 ? (
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
                  {data.competitors.map((c) => (
                    <div key={c.handle} className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-3">
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="text-sm font-semibold text-white">{c.display_name}</div>
                          <div className="text-xs text-sky-400">@{c.handle}</div>
                        </div>
                        <button
                          onClick={() => void handleDeleteCompetitor(c.handle)}
                          className="text-slate-500 hover:text-rose-400 transition p-1"
                          title="Remove competitor"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                      <div className="grid grid-cols-2 gap-3 text-xs">
                        <div className="rounded-lg bg-slate-900/70 p-2.5">
                          <div className="text-slate-500 text-[10px] uppercase">Stored Posts</div>
                          <div className="text-base font-semibold text-white">{c.posts_retrieved}</div>
                        </div>
                        <div className="rounded-lg bg-slate-900/70 p-2.5">
                          <div className="text-slate-500 text-[10px] uppercase">Avg Likes</div>
                          <div className="text-base font-semibold text-white">{displayMetric(c.avg_likes)}</div>
                        </div>
                      </div>
                      <div className="text-[11px] text-slate-400">Follower growth: <span className="text-slate-300">{c.follower_growth}</span></div>
                      {c.top_hashtags.length > 0 && (
                        <div className="flex flex-wrap gap-1.5">
                          {c.top_hashtags.map((t) => (
                            <span key={t} className="rounded-md bg-slate-800 px-2 py-0.5 text-[10px] text-sky-300">{t}</span>
                          ))}
                        </div>
                      )}
                      {c.notes && <p className="text-xs text-slate-400">{c.notes}</p>}
                    </div>
                  ))}
                </div>
              ) : (
                <div className="rounded-xl bg-[#111621] border border-dashed border-slate-700 p-10 text-center text-xs text-slate-500">
                  No competitors tracked yet. Add a public @handle above and import posts tagged with that handle to compare.
                </div>
              )}
            </div>
          )}

          {/* TAB 6: AI GROWTH ADVISOR */}
          {data && activeTab === 'advisor' && (
            <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h3 className="text-sm font-semibold text-white flex items-center gap-2">
                    <Sparkles className="h-4 w-4 text-fuchsia-400" />
                    AI Growth Advisor
                  </h3>
                  <p className="text-xs text-slate-400">
                    Grounded in your saved content dataset and transparent public insights.
                  </p>
                </div>
                <ProvenanceBadge value="AI_CLASSIFIED" />
              </div>

              <div className="flex flex-wrap gap-2">
                {QUICK_PROMPTS.map((q) => (
                  <button
                    key={q}
                    onClick={() => void handleAskAdvisor(q)}
                    disabled={advisorLoading}
                    className="rounded-full border border-slate-700 bg-slate-900/70 hover:border-sky-500/60 hover:text-sky-200 px-3 py-1.5 text-[11px] text-slate-300 transition disabled:opacity-50"
                  >
                    {q}
                  </button>
                ))}
              </div>

              <div className="min-h-[220px] max-h-[420px] overflow-y-auto space-y-3 rounded-xl bg-slate-950/60 border border-slate-800 p-4">
                {messages.length === 0 && (
                  <div className="text-center text-xs text-slate-500 py-14">
                    Ask a question about your {data.total_posts} stored X post(s) or pick a prompt chip above.
                  </div>
                )}
                {messages.map((m, idx) => (
                  <div key={idx} className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                    <div
                      className={`max-w-[85%] rounded-xl px-4 py-3 text-xs space-y-2 ${
                        m.role === 'user'
                          ? 'bg-sky-600/20 border border-sky-500/30 text-sky-100'
                          : 'bg-[#161D2B] border border-slate-700/80 text-slate-200'
                      }`}
                    >
                      {m.provider && (
                        <div className="flex flex-wrap items-center gap-2 text-[10px] text-slate-400">
                          <span className="font-semibold text-fuchsia-300">{m.provider}</span>
                          {m.model && <span>• {m.model}</span>}
                          {m.provenance && <ProvenanceBadge value={m.provenance} />}
                        </div>
                      )}
                      <p className="leading-relaxed whitespace-pre-wrap">{m.text}</p>
                      {m.highlights && m.highlights.length > 0 && (
                        <ul className="list-disc pl-4 space-y-1 text-slate-300">
                          {m.highlights.map((h, i) => <li key={i}>{h}</li>)}
                        </ul>
                      )}
                      {m.limitations && (
                        <p className="text-[10px] text-amber-300/90 border-t border-slate-700/70 pt-1.5">{m.limitations}</p>
                      )}
                    </div>
                  </div>
                ))}
                {advisorLoading && (
                  <div className="text-xs text-slate-400 italic">Analysing stored dataset...</div>
                )}
              </div>

              <div className="flex gap-2">
                <input
                  value={advisorInput}
                  onChange={(e) => setAdvisorInput(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); void handleAskAdvisor(); } }}
                  placeholder="Ask about your posts, hashtags, sentiment, or hooks..."
                  className="flex-1 rounded-xl bg-slate-900 border border-slate-700 px-3.5 py-2.5 text-xs text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-sky-500"
                />
                <button
                  onClick={() => void handleAskAdvisor()}
                  disabled={advisorLoading || !advisorInput.trim()}
                  className="inline-flex items-center gap-1.5 rounded-xl bg-sky-500 hover:bg-sky-400 text-slate-950 font-semibold px-4 py-2.5 text-xs transition disabled:opacity-50"
                >
                  <Send className="h-3.5 w-3.5" />
                  Ask
                </button>
              </div>
            </div>
          )}

          {/* TAB 7: 7-DAY STRATEGY */}
          {data && activeTab === 'strategy' && (
            <div className="space-y-5">
              <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center">
                <input
                  value={strategyNiche}
                  onChange={(e) => setStrategyNiche(e.target.value)}
                  placeholder="Your niche or topic focus (e.g. WWE clips, SaaS founders, AI tools)..."
                  className="flex-1 rounded-xl bg-slate-900 border border-slate-700 px-3.5 py-2.5 text-xs text-slate-100 placeholder:text-slate-500"
                />
                <button
                  onClick={() => void handleGenerateStrategy()}
                  disabled={strategyLoading}
                  className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-gradient-to-r from-sky-500 to-indigo-500 hover:opacity-95 text-white font-semibold px-5 py-2.5 text-xs transition disabled:opacity-60"
                >
                  <Calendar className="h-3.5 w-3.5" />
                  {strategyLoading ? 'Generating...' : 'Generate 7-Day Plan'}
                </button>
              </div>

              {strategyResult ? (
                <div className="space-y-4">
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-400">
                    <div className="flex flex-wrap gap-2 items-center">
                      <span className="font-semibold text-white">Topic Clusters:</span>
                      {(strategyResult.topic_clusters || []).map((c) => (
                        <span key={c} className="rounded-full bg-indigo-500/15 border border-indigo-500/30 px-2.5 py-0.5 text-[11px] text-indigo-200">{c}</span>
                      ))}
                    </div>
                    <ProvenanceBadge value="AI_CLASSIFIED" />
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                    {(strategyResult.calendar || []).map((item, i) => (
                      <div key={i} className="rounded-xl bg-[#111621] border border-slate-800/80 p-4 space-y-2">
                        <div className="flex items-center justify-between">
                          <span className="text-xs font-bold text-sky-400">{item.day}</span>
                          <span className="text-[10px] rounded-full bg-slate-800 px-2 py-0.5 text-slate-300">{item.format}</span>
                        </div>
                        <p className="text-xs font-medium text-white leading-relaxed">&ldquo;{item.hook}&rdquo;</p>
                        <p className="text-[11px] text-slate-400 leading-relaxed">{item.outline}</p>
                        {item.hashtags && item.hashtags.length > 0 && (
                          <div className="flex flex-wrap gap-1 pt-1">
                            {item.hashtags.map((h) => (
                              <span key={h} className="text-[10px] text-fuchsia-300">{h}</span>
                            ))}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>

                  {strategyResult.general_note && (
                    <div className="text-[11px] text-amber-300/90 rounded-lg border border-amber-500/20 bg-amber-500/5 px-3.5 py-2">
                      {strategyResult.general_note} (Provider: {strategyResult.provider})
                    </div>
                  )}
                </div>
              ) : (
                <div className="rounded-xl bg-[#111621] border border-dashed border-slate-700 p-10 text-center text-xs text-slate-500">
                  Enter your niche above and click <strong>Generate 7-Day Plan</strong> to create a grounded calendar of hooks and formats.
                </div>
              )}
            </div>
          )}

          {/* TAB 8: IMPORT & GROK RESEARCH */}
          {data && activeTab === 'import' && (
            <div className="space-y-6">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                {/* CSV Importer */}
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold text-white">CSV Post Import</h3>
                    <ProvenanceBadge value="USER_IMPORTED" />
                  </div>
                  <p className="text-xs text-slate-400">
                    Upload or paste a CSV (`post_id,handle,author,text,date,likes,replies,reposts,impressions`). Duplicates are skipped automatically.
                  </p>
                  <div className="flex flex-wrap items-center gap-2">
                    <label className="cursor-pointer rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs text-slate-200 hover:bg-slate-800">
                      Choose CSV File
                      <input type="file" accept=".csv,text/csv" onChange={handleCsvFileUpload} className="hidden" />
                    </label>
                    <button
                      onClick={() => setCsvText(SAMPLE_CSV_TEMPLATE)}
                      className="rounded-lg border border-slate-700 px-3 py-1.5 text-xs text-slate-400 hover:text-slate-200"
                    >
                      Load Sample CSV
                    </button>
                  </div>
                  <textarea
                    value={csvText}
                    onChange={(e) => setCsvText(e.target.value)}
                    rows={6}
                    placeholder="Paste CSV rows here..."
                    className="w-full rounded-xl bg-slate-950 border border-slate-700 p-3 font-mono text-[11px] text-slate-200 placeholder:text-slate-600"
                  />
                  <div className="flex items-center justify-between">
                    <label className="inline-flex items-center gap-2 text-xs text-slate-300">
                      <input type="checkbox" checked={csvAsComp} onChange={(e) => setCsvAsComp(e.target.checked)} />
                      Mark as competitor posts
                    </label>
                    <button
                      onClick={() => void handleImportCsv()}
                      disabled={importing}
                      className="rounded-lg bg-sky-500 hover:bg-sky-400 text-slate-950 font-semibold text-xs px-4 py-2 transition disabled:opacity-60"
                    >
                      Import CSV
                    </button>
                  </div>
                </div>

                {/* JSON Importer */}
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-3">
                  <div className="flex items-center justify-between">
                    <h3 className="text-sm font-semibold text-white">JSON Post Import</h3>
                    <ProvenanceBadge value="USER_IMPORTED" />
                  </div>
                  <p className="text-xs text-slate-400">
                    Paste structured JSON posts directly. Missing fields stay <span className="text-slate-200">N/A</span> and post text is sanitized before AI calls.
                  </p>
                  <textarea
                    value={jsonText}
                    onChange={(e) => setJsonText(e.target.value)}
                    rows={8}
                    className="w-full rounded-xl bg-slate-950 border border-slate-700 p-3 font-mono text-[11px] text-slate-200"
                  />
                  <div className="flex items-center justify-between">
                    <label className="inline-flex items-center gap-2 text-xs text-slate-300">
                      <input type="checkbox" checked={jsonAsComp} onChange={(e) => setJsonAsComp(e.target.checked)} />
                      Mark as competitor posts
                    </label>
                    <button
                      onClick={() => void handleImportJson()}
                      disabled={importing}
                      className="rounded-lg bg-indigo-500 hover:bg-indigo-400 text-white font-semibold text-xs px-4 py-2 transition disabled:opacity-60"
                    >
                      Import JSON
                    </button>
                  </div>
                </div>
              </div>

              {/* Manual Grok Research Importer */}
              <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="text-sm font-semibold text-white">Manual Grok Research Import</h3>
                    <p className="text-xs text-slate-400">
                      Because Grok API is disabled in free-only mode, you can paste summaries from your own research along with source URLs.
                    </p>
                  </div>
                  <ProvenanceBadge value="USER_IMPORTED" />
                </div>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  <input
                    value={grokTopic}
                    onChange={(e) => setGrokTopic(e.target.value)}
                    placeholder="Research topic (e.g. X discussion on SummerSlam)"
                    className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-xs text-slate-100 placeholder:text-slate-500"
                  />
                  <input
                    value={grokUrls}
                    onChange={(e) => setGrokUrls(e.target.value)}
                    placeholder="Source URL(s) — https://..."
                    className="rounded-lg bg-slate-950 border border-slate-700 px-3 py-2 text-xs text-slate-100 placeholder:text-slate-500"
                  />
                </div>
                <textarea
                  value={grokSummary}
                  onChange={(e) => setGrokSummary(e.target.value)}
                  rows={4}
                  placeholder="Paste research notes or findings..."
                  className="w-full rounded-xl bg-slate-950 border border-slate-700 p-3 text-xs text-slate-200 placeholder:text-slate-600"
                />
                <div className="flex justify-end">
                  <button
                    onClick={() => void handleImportGrokResearch()}
                    disabled={importing}
                    className="rounded-lg bg-fuchsia-500 hover:bg-fuchsia-400 text-white font-semibold text-xs px-4 py-2 transition disabled:opacity-60"
                  >
                    Save Research Note
                  </button>
                </div>

                {data.manual_research.length > 0 && (
                  <div className="pt-4 border-t border-slate-800 space-y-2.5">
                    <h4 className="text-xs font-semibold text-slate-200">Saved Manual Research ({data.manual_research.length})</h4>
                    {data.manual_research.map((r) => (
                      <div key={r.id} className="rounded-lg bg-slate-900/70 border border-slate-800 p-3 space-y-1.5 text-xs">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="font-semibold text-white">{r.topic}</span>
                          <ProvenanceBadge value={r.provenance} />
                        </div>
                        <p className="text-slate-300 leading-relaxed">{r.summary}</p>
                        {r.source_urls.length > 0 && (
                          <div className="flex flex-wrap gap-2">
                            {r.source_urls.map((u, i) => (
                              <a key={i} href={u} target="_blank" rel="noreferrer" className="text-sky-400 hover:underline inline-flex items-center gap-1 text-[11px]">
                                Source {i + 1} <ExternalLink className="h-3 w-3" />
                              </a>
                            ))}
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* TAB 9: REPORTS & PROVIDER GUARDS */}
          {data && activeTab === 'providers' && (
            <div className="space-y-6">
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                {/* X Data Provider */}
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-2.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">X Intelligence Connection</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-medium border bg-emerald-500/15 text-emerald-300 border-emerald-500/30">
                      {xStatus?.billable_reads_permitted ? 'CONNECTED' : 'STANDARD'}
                    </span>
                  </div>
                  <div className="space-y-1 text-slate-400">
                    <div>Access level: <span className="text-slate-200">{xStatus?.billable_reads_permitted ? 'Full Public Access' : 'Public Content Mode'}</span></div>
                    <div>Status: <span className="text-slate-200">Active</span></div>
                  </div>
                </div>

                {/* AI Provider */}
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-2.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">AI Content Engine</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-medium border bg-emerald-500/15 text-emerald-300 border-emerald-500/30">
                      ACTIVE
                    </span>
                  </div>
                  <div className="space-y-1 text-slate-400">
                    <div>Mode: <span className="text-slate-200">Content &amp; Sentiment Analysis</span></div>
                    <div>Cache entries: <span className="text-slate-200">{gemStatus?.cache_entries ?? 0}</span></div>
                  </div>
                </div>

                {/* Research Notes */}
                <div className="rounded-xl bg-[#111621] border border-slate-800/80 p-5 space-y-2.5 text-xs">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-white">External Research Import</span>
                    <span className="px-2 py-0.5 rounded-full text-[10px] font-medium border bg-slate-700/50 text-slate-300 border-slate-600/40">
                      ENABLED
                    </span>
                  </div>
                  <div className="space-y-1 text-slate-400">
                    <div>Manual import: <span className="text-slate-200">Enabled</span></div>
                    <div>Provenance tracking: <span className="text-slate-200">Active</span></div>
                  </div>
                </div>
              </div>

              {/* Usage Ledger */}
              <div className="rounded-xl bg-[#111621] border border-slate-800/80 overflow-x-auto">
                <div className="px-5 py-3 border-b border-slate-800 text-xs font-semibold text-white">
                  Recent Provider Usage Ledger ({data.providers.recent_usage.length})
                </div>
                <table className="w-full text-left text-xs">
                  <thead className="bg-slate-900/70 text-[10px] uppercase text-slate-400 border-b border-slate-800">
                    <tr>
                      <th className="px-4 py-2.5">Provider</th>
                      <th className="px-3 py-2.5">Model</th>
                      <th className="px-3 py-2.5">Operation</th>
                      <th className="px-3 py-2.5">Status</th>
                      <th className="px-3 py-2.5">Cache</th>
                      <th className="px-3 py-2.5 text-right">Est. Cost</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-800/60">
                    {data.providers.recent_usage.map((u) => (
                      <tr key={u.id}>
                        <td className="px-4 py-2.5 font-medium text-slate-200">{u.provider}</td>
                        <td className="px-3 py-2.5 text-slate-400">{u.model || '—'}</td>
                        <td className="px-3 py-2.5 text-slate-300">{u.operation}</td>
                        <td className="px-3 py-2.5 text-slate-300">{u.status}</td>
                        <td className="px-3 py-2.5 text-slate-400">{u.cache_hit ? 'HIT' : 'MISS'}</td>
                        <td className="px-3 py-2.5 text-right font-mono text-emerald-300">${u.estimated_cost_usd.toFixed(5)}</td>
                      </tr>
                    ))}
                    {data.providers.recent_usage.length === 0 && (
                      <tr>
                        <td colSpan={6} className="px-4 py-6 text-center text-slate-500">
                          No AI provider calls recorded yet. Zero charges incurred.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      </div>
    </AppLayout>
  );
}
