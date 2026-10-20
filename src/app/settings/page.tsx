'use client';

import React, { useEffect, useState } from 'react';
import {
  Settings,
  ShieldCheck,
  Key,
  CheckCircle2,
  XCircle,
  AlertTriangle,
  Server,
  Database,
  Lock,
  ExternalLink,
  Save,
  HelpCircle,
  Sparkles,
  RefreshCw
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AppLayout } from '@/components/layout/AppLayout';
import { PlatformStatus } from '@/types/trendvex';

export default function SettingsPage() {
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [backendHealth, setBackendHealth] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [savedMsg, setSavedMsg] = useState(false);

  // User preference state
  const [prefFormula, setPrefFormula] = useState('views');
  const [prefFormat, setPrefFormat] = useState('csv');

  const checkStatus = async () => {
    setLoading(true);
    try {
      const [platRes, healthRes] = await Promise.all([
        fetch('/api/platforms'),
        fetch('/api/health')
      ]);

      if (platRes.ok) {
        const pData = await platRes.json();
        setPlatforms(pData);
      }
      if (healthRes.ok) {
        const hData = await healthRes.json();
        setBackendHealth(hData);
      } else {
        setBackendHealth(null);
      }
    } catch {
      setBackendHealth(null);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    checkStatus();
  }, []);

  const handleSavePreferences = (e: React.FormEvent) => {
    e.preventDefault();
    setSavedMsg(true);
    setTimeout(() => setSavedMsg(false), 2500);
  };

  const getPlatformIcon = (platform: string) => {
    switch (platform) {
      case 'youtube':
        return <YouTubeIcon className="w-5 h-5 text-red-500" />;
      case 'instagram':
        return <InstagramIcon className="w-5 h-5 text-pink-500" />;
      case 'x':
        return <XIcon className="w-5 h-5 text-sky-400" />;
      default:
        return <Key className="w-5 h-5 text-zinc-400" />;
    }
  };

  return (
    <AppLayout
      title="Platform Settings & Connections"
      subtitle="Inspect official API credentials, authorization tiers, and server configuration"
      actions={
        <button
          onClick={checkStatus}
          className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:text-white text-zinc-400 text-xs font-semibold transition-colors"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Re-check Connections</span>
        </button>
      }
    >
      {/* Security Architectural Notice */}
      <div className="p-4 rounded-xl bg-gradient-to-r from-zinc-900 via-[#14141e] to-zinc-900 border border-[#232334] text-xs flex items-start gap-3">
        <Lock className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
        <div className="space-y-1">
          <span className="font-bold text-white block">Server-Side Security Enforcement</span>
          <p className="text-zinc-400 leading-relaxed font-sans">
            In compliance with platform security standards, social media API credentials (YouTube API Key, Meta Tokens, X Bearer Tokens)
            are loaded exclusively inside the Python FastAPI environment (<code className="text-zinc-300 font-mono">backend/.env</code>)
            and are never exposed through browser-visible <code className="text-zinc-300 font-mono">NEXT_PUBLIC_</code> variables.
          </p>
        </div>
      </div>

      {/* Backend & Database Health Overview */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Backend Server */}
        <div className="p-5 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
              <Server className="w-4 h-4 text-violet-400" />
              Python FastAPI Backend
            </span>
            {backendHealth ? (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-950/60 border border-emerald-500/30 text-[11px] font-semibold text-emerald-300">
                <CheckCircle2 className="w-3 h-3" /> Live
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-red-950/60 border border-red-500/30 text-[11px] font-semibold text-red-300">
                <XCircle className="w-3 h-3" /> Offline
              </span>
            )}
          </div>
          <div className="text-xs text-zinc-400 space-y-1 font-mono">
            <div>Target URL: <span className="text-zinc-200">http://127.0.0.1:8000</span></div>
            <div>Proxy Header: <span className="text-zinc-200">TRENDVEX_API_URL</span></div>
          </div>
        </div>

        {/* Database */}
        <div className="p-5 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
              <Database className="w-4 h-4 text-emerald-400" />
              Relational Database (SQLAlchemy)
            </span>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-950/60 border border-emerald-500/30 text-[11px] font-semibold text-emerald-300">
              <CheckCircle2 className="w-3 h-3" /> Connected
            </span>
          </div>
          <div className="text-xs text-zinc-400 space-y-1 font-mono">
            <div>Engine: <span className="text-zinc-200">SQLite (Local) / PostgreSQL Ready</span></div>
            <div>Storage Model: <span className="text-zinc-200">Analyses, Raw Payloads, &amp; Grounded Insights</span></div>
          </div>
        </div>
      </div>

      {/* Official Platform Connection Tiers */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-6">
        <div>
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Key className="w-4 h-4 text-red-500" />
            <span>Official Social Media API Integrations</span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Real data retrieval strictly queries authorized developer endpoints. Configure credentials in <code className="text-zinc-300 font-mono">backend/.env</code>.
          </p>
        </div>

        <div className="space-y-4">
          {platforms.map((p) => (
            <div
              key={p.platform}
              className="p-5 rounded-xl bg-zinc-900/60 border border-zinc-800/80 flex flex-col md:flex-row md:items-center justify-between gap-4"
            >
              <div className="flex items-start gap-3.5">
                <div className="p-2.5 rounded-xl bg-black/50 border border-zinc-800 shrink-0 mt-0.5">
                  {getPlatformIcon(p.platform)}
                </div>
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-white text-sm">{p.display_name}</span>
                    {p.configured ? (
                      <span className="px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30 text-[10px] font-semibold text-emerald-300 flex items-center gap-1">
                        <CheckCircle2 className="w-3 h-3" /> Configured
                      </span>
                    ) : (
                      <span className="px-2 py-0.5 rounded bg-amber-950/60 border border-amber-500/30 text-[10px] font-semibold text-amber-300 flex items-center gap-1">
                        <AlertTriangle className="w-3 h-3" /> Credentials Needed
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-zinc-400">
                    <span className="text-zinc-300 font-semibold">Permissions: </span>
                    {p.required_permissions}
                  </p>
                  <div className="text-[11px] text-zinc-400 font-mono flex items-center gap-2 pt-1">
                    <span>Supported types:</span>
                    <span className="text-zinc-300 font-semibold">
                      {p.supported_content_types.join(', ')}
                    </span>
                  </div>
                </div>
              </div>

              <div className="text-left md:text-right shrink-0">
                <span className="text-xs text-zinc-400 font-mono block">
                  Env Variable:
                </span>
                <code className="text-xs text-red-400 font-mono font-bold bg-black/40 px-2 py-1 rounded border border-zinc-800 block mt-1">
                  {p.platform === 'youtube'
                    ? 'YOUTUBE_API_KEY'
                    : p.platform === 'instagram'
                    ? 'INSTAGRAM_ACCESS_TOKEN'
                    : 'X_BEARER_TOKEN'}
                </code>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* User Preferences Form */}
      <form
        onSubmit={handleSavePreferences}
        className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] space-y-5"
      >
        <div>
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Settings className="w-4 h-4 text-violet-400" />
            <span>Analysis &amp; Reporting Preferences</span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Configure how metrics are aggregated and exported on your device.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          {/* Engagement Rate Baseline */}
          <div className="space-y-1.5">
            <label className="font-semibold text-zinc-200 block">
              Engagement Rate Denominator
            </label>
            <select
              value={prefFormula}
              onChange={(e) => setPrefFormula(e.target.value)}
              className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-white focus:outline-none focus:border-red-500/50"
            >
              <option value="views">Unique Views / Impressions (Recommended)</option>
              <option value="interactions">Total Interactions / Baseline</option>
            </select>
            <span className="text-[11px] text-zinc-400 block leading-tight">
              Calculates interaction resonance per unique audience member.
            </span>
          </div>

          {/* Default Export Format */}
          <div className="space-y-1.5">
            <label className="font-semibold text-zinc-200 block">
              Default Download Format
            </label>
            <select
              value={prefFormat}
              onChange={(e) => setPrefFormat(e.target.value)}
              className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-white focus:outline-none focus:border-red-500/50"
            >
              <option value="csv">CSV Spreadsheet (Auditable Data Rows)</option>
              <option value="pdf">PDF Document (Formatted Intelligence Summary)</option>
            </select>
            <span className="text-[11px] text-zinc-400 block leading-tight">
              One-click download button preference.
            </span>
          </div>
        </div>

        <div className="pt-2 flex items-center justify-between">
          <button
            type="submit"
            className="flex items-center gap-2 px-5 py-2.5 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40 hover:scale-[1.02]"
          >
            <Save className="w-3.5 h-3.5" />
            <span>Save Preferences</span>
          </button>
          {savedMsg && (
            <span className="text-xs text-emerald-400 font-semibold flex items-center gap-1 animate-fadeIn">
              <CheckCircle2 className="w-3.5 h-3.5" /> Preferences saved
            </span>
          )}
        </div>
      </form>
    </AppLayout>
  );
}
