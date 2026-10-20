'use client';

import React, { useState, useEffect } from 'react';
import { AppLayout } from '@/components/layout/AppLayout';
import { SystemStatus } from '@/lib/supabase/status';
import {
  PlugZap,
  CheckCircle2,
  XCircle,
  ExternalLink,
  ShieldCheck,
  RefreshCw,
  Key,
  Database,
  Bot,
  Camera,
  Clock,
  Sparkles,
  Info,
  Sliders,
} from 'lucide-react';

export default function ConnectionsPage() {
  const [status, setStatus] = useState<SystemStatus>({
    supabaseConfigured: false,
    openAiConfigured: false,
    geminiConfigured: false,
    aiConfigured: false,
    primaryAiProvider: 'openai',
    metaConfigured: false,
    cronSecretConfigured: false,
  });

  const [isLoading, setIsLoading] = useState(true);
  const [testResult, setTestResult] = useState<{ id: string; msg: string; success: boolean } | null>(null);

  useEffect(() => {
    fetch('/api/ai/quota')
      .then((r) => r.json())
      .then((data) => {
        if (data.status) setStatus(data.status);
      })
      .catch(() => {})
      .finally(() => setIsLoading(false));
  }, []);

  const handleTestSync = async () => {
    setTestResult({ id: 'meta', msg: 'Testing Instagram API handshake...', success: true });
    try {
      const res = await fetch('/api/sync/instagram', { method: 'POST' });
      const data = await res.json();
      setTestResult({
        id: 'meta',
        msg: data.message || 'Instagram sync test completed successfully.',
        success: data.success,
      });
    } catch (err: unknown) {
      setTestResult({ id: 'meta', msg: String(err), success: false });
    }
  };

  return (
    <AppLayout
      title="Platform & Provider Connections"
      subtitle="Manage live API integrations for Meta Instagram Graph, OpenAI, Google Gemini, and Supabase"
    >
      {/* Overview Status Banner */}
      <div className="p-4 rounded-2xl bg-[#121217] border border-[#22222d] flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-red-950/60 border border-red-500/30 flex items-center justify-center text-red-400">
            <PlugZap className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-sm font-bold text-white">Integration Health Overview</h2>
            <p className="text-xs text-zinc-400">
              {status.aiConfigured && status.metaConfigured && status.supabaseConfigured
                ? 'All primary services connected in live production mode.'
                : 'Running in safe demo mode. Configure your API keys in .env.local to activate live external sync.'}
            </p>
          </div>
        </div>

        <span className="text-xs font-semibold px-3 py-1 rounded-full bg-zinc-900 border border-zinc-800 text-zinc-300">
          Environment: {process.env.NODE_ENV || 'development'}
        </span>
      </div>

      {/* Integration Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* 1. Meta Instagram Graph API */}
        <div className="p-6 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-4">
          <div className="flex items-center justify-between border-b border-[#22222d] pb-3">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-lg bg-gradient-to-tr from-pink-600 to-rose-500 flex items-center justify-center text-white">
                <Camera className="w-4 h-4" />
              </div>
              <div>
                <h3 className="text-sm font-bold text-white">Meta Instagram Graph API</h3>
                <p className="text-[11px] text-zinc-400">Official Creator & Business insights</p>
              </div>
            </div>
            {status.metaConfigured ? (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-400 px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>Configured</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-400 px-2 py-0.5 rounded bg-amber-950/60 border border-amber-500/30">
                <Info className="w-3.5 h-3.5" />
                <span>Demo Fallback</span>
              </span>
            )}
          </div>

          <div className="space-y-2 text-xs text-zinc-300">
            <p>
              Connects directly to your Meta Developer App to discover Instagram Business media, daily reach, saves, and interaction snapshots.
            </p>
            <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800 space-y-1 text-[11px]">
              <span className="font-semibold text-zinc-200">Required OAuth Scopes:</span>
              <p className="text-zinc-400">
                <code>instagram_basic</code>, <code>instagram_manage_insights</code>, <code>pages_show_list</code>, <code>pages_read_engagement</code>
              </p>
            </div>
          </div>

          <div className="pt-2 border-t border-[#22222d] flex items-center justify-between gap-2">
            <button
              type="button"
              onClick={handleTestSync}
              className="px-3 py-1.5 rounded-xl bg-zinc-900 hover:bg-zinc-800 border border-zinc-800 text-xs text-zinc-200 font-medium"
            >
              Test Sync Handshake
            </button>
            <a
              href="/api/auth/instagram"
              className="px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-pink-600 to-rose-600 hover:from-pink-500 hover:to-rose-500 text-white text-xs font-semibold shadow-md shadow-rose-950/40 inline-flex items-center gap-1.5"
            >
              <PlugZap className="w-3.5 h-3.5" />
              <span>Initiate Meta OAuth</span>
            </a>
          </div>

          {testResult && testResult.id === 'meta' && (
            <div className={`p-2.5 rounded-xl text-xs ${testResult.success ? 'bg-emerald-950/40 border border-emerald-500/30 text-emerald-300' : 'bg-rose-950/40 border border-rose-500/30 text-rose-300'}`}>
              {testResult.msg}
            </div>
          )}
        </div>

        {/* 2. Supabase & PostgreSQL */}
        <div className="p-6 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-4">
          <div className="flex items-center justify-between border-b border-[#22222d] pb-3">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-lg bg-emerald-600 flex items-center justify-center text-white">
                <Database className="w-4 h-4" />
              </div>
              <div>
                <h3 className="text-sm font-bold text-white">Supabase PostgreSQL</h3>
                <p className="text-[11px] text-zinc-400">Database & Row Level Security</p>
              </div>
            </div>
            {status.supabaseConfigured ? (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-400 px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>Connected</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-400 px-2 py-0.5 rounded bg-amber-950/60 border border-amber-500/30">
                <Info className="w-3.5 h-3.5" />
                <span>Demo (Local Memory)</span>
              </span>
            )}
          </div>

          <div className="space-y-2 text-xs text-zinc-300">
            <p>
              Stores user profiles, connected account tokens, historical daily metric snapshots, and calendar entries with full tenant isolation via Row Level Security (RLS).
            </p>
            <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800 space-y-1 text-[11px]">
              <span className="font-semibold text-zinc-200">Migration File Available:</span>
              <p className="text-zinc-400">
                Run <code>supabase/migrations/20261019_init.sql</code> in your Supabase SQL Editor.
              </p>
            </div>
          </div>

          <div className="pt-2 border-t border-[#22222d] flex items-center justify-between text-xs text-zinc-400">
            <span>RLS Protected: 8 Tables</span>
            <a
              href="https://supabase.com/dashboard"
              target="_blank"
              rel="noreferrer"
              className="hover:text-white inline-flex items-center gap-1"
            >
              <span>Supabase Console</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>

        {/* 3. OpenAI Primary AI Engine */}
        <div className="p-6 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-4">
          <div className="flex items-center justify-between border-b border-[#22222d] pb-3">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-lg bg-zinc-800 border border-zinc-700 flex items-center justify-center text-white">
                <Bot className="w-4 h-4 text-emerald-400" />
              </div>
              <div>
                <h3 className="text-sm font-bold text-white">OpenAI Engine</h3>
                <p className="text-[11px] text-zinc-400">Primary Provider: gpt-4o-mini</p>
              </div>
            </div>
            {status.openAiConfigured ? (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-400 px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>API Ready</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-400 px-2 py-0.5 rounded bg-amber-950/60 border border-amber-500/30">
                <Info className="w-3.5 h-3.5" />
                <span>Demo Engine</span>
              </span>
            )}
          </div>

          <div className="space-y-2 text-xs text-zinc-300">
            <p>
              Powers structured performance audits, 7-day action planning, and viral caption generation. API keys are strictly accessed on the server.
            </p>
            <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800 text-[11px] text-zinc-400">
              Configured via <code>OPENAI_API_KEY</code> & <code>OPENAI_MODEL</code>.
            </div>
          </div>

          <div className="pt-2 border-t border-[#22222d] flex items-center justify-between text-xs text-zinc-400">
            <span>Primary Provider Active: {status.primaryAiProvider === 'openai' ? 'Yes' : 'Secondary'}</span>
            <a
              href="https://platform.openai.com/api-keys"
              target="_blank"
              rel="noreferrer"
              className="hover:text-white inline-flex items-center gap-1"
            >
              <span>Get API Key</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>

        {/* 4. Google Gemini Backup AI Engine */}
        <div className="p-6 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-4">
          <div className="flex items-center justify-between border-b border-[#22222d] pb-3">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-lg bg-zinc-800 border border-zinc-700 flex items-center justify-center text-white">
                <Sparkles className="w-4 h-4 text-rose-400" />
              </div>
              <div>
                <h3 className="text-sm font-bold text-white">Google Gemini Engine</h3>
                <p className="text-[11px] text-zinc-400">Backup Provider: gemini-2.5-flash</p>
              </div>
            </div>
            {status.geminiConfigured ? (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-emerald-400 px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30">
                <CheckCircle2 className="w-3.5 h-3.5" />
                <span>API Ready</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 text-[11px] font-bold text-amber-400 px-2 py-0.5 rounded bg-amber-950/60 border border-amber-500/30">
                <Info className="w-3.5 h-3.5" />
                <span>Demo Fallback</span>
              </span>
            )}
          </div>

          <div className="space-y-2 text-xs text-zinc-300">
            <p>
              Acts as the automatic failover engine if the primary provider hits quota limits, rate limits, or transient timeouts.
            </p>
            <div className="p-2.5 rounded-xl bg-zinc-900 border border-zinc-800 text-[11px] text-zinc-400">
              Configured via <code>GEMINI_API_KEY</code> & <code>GEMINI_MODEL</code>.
            </div>
          </div>

          <div className="pt-2 border-t border-[#22222d] flex items-center justify-between text-xs text-zinc-400">
            <span>Failover Priority: 2nd tier</span>
            <a
              href="https://aistudio.google.com/"
              target="_blank"
              rel="noreferrer"
              className="hover:text-white inline-flex items-center gap-1"
            >
              <span>Get Gemini Key</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>
      </div>

      {/* Automated Daily Synchronization Guide */}
      <div className="p-6 rounded-2xl bg-[#121217] border border-[#22222d] shadow-lg shadow-black/40 space-y-3">
        <div className="flex items-center gap-2">
          <Clock className="w-4 h-4 text-red-500" />
          <h3 className="text-sm font-bold text-white uppercase tracking-wider">
            Automated Cron Synchronization Setup
          </h3>
        </div>
        <p className="text-xs text-zinc-300 leading-relaxed">
          Daily automatic metrics refresh is executed securely via our protected endpoint <code>/api/sync/instagram</code>.
          Authenticate automated jobs using <code>Authorization: Bearer CRON_SECRET</code>. Compatible with Vercel Cron Jobs on the Hobby and Pro tiers.
        </p>
        <div className="p-3 rounded-xl bg-zinc-900 border border-zinc-800 font-mono text-xs text-zinc-300 overflow-x-auto">
          <code>
            {`// vercel.json cron config:\n{\n  "crons": [\n    {\n      "path": "/api/sync/instagram",\n      "schedule": "0 6 * * *"\n    }\n  ]\n}`}
          </code>
        </div>
      </div>
    </AppLayout>
  );
}
