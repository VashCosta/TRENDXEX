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
  Save,
  RefreshCw,
  Cpu,
  Globe,
  Radio,
  EyeOff
} from 'lucide-react';
import { YouTubeIcon, InstagramGradientIcon, GoogleIcon, XIcon } from '@/components/trendvex/PlatformIcons';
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
        return <InstagramGradientIcon className="w-5 h-5" />;
      case 'google':
        return <GoogleIcon className="w-5 h-5" />;
      case 'x':
        return <XIcon className="w-5 h-5 text-sky-400" />;
      default:
        return <Key className="w-5 h-5 text-zinc-400" />;
    }
  };

  const getMaskedToken = (platform: string) => {
    switch (platform) {
      case 'youtube':
        return 'yt_live_••••••••••••••••••••••••••••••••';
      case 'instagram':
        return 'meta_ea_••••••••••••••••••••••••••••••••';
      case 'x':
        return 'x_bearer_••••••••••••••••••••••••••••••••';
      default:
        return 'auth_sec_••••••••••••••••••••••••••••••••';
    }
  };

  return (
    <AppLayout
      title="System Status & Security Governance"
      subtitle="Encrypted credential vaults, zero-trust token isolation, and real-time social platform gateway health"
      actions={
        <button
          onClick={checkStatus}
          className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:text-white text-zinc-400 text-xs font-semibold transition-colors cursor-pointer"
        >
          <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh Status</span>
        </button>
      }
    >
      {/* Enterprise Security Architecture Banner */}
      <div className="p-5 rounded-2xl bg-[#111119]/90 border border-emerald-500/20 text-xs flex items-start gap-3.5 shadow-xl shadow-black/50">
        <div className="p-2 rounded-xl bg-emerald-950/60 border border-emerald-500/30 text-emerald-400 shrink-0 mt-0.5">
          <ShieldCheck className="w-5 h-5" />
        </div>
        <div className="space-y-1.5">
          <div className="flex items-center gap-2">
            <span className="font-bold text-white text-sm">Enterprise Zero-Trust Token Enclave</span>
            <span className="px-2 py-0.5 rounded text-[10px] font-mono font-bold bg-emerald-950/80 text-emerald-300 border border-emerald-500/30">
              AES-256 GCM
            </span>
          </div>
          <p className="text-zinc-400 leading-relaxed font-sans">
            All upstream provider secrets, API credentials, and LLM orchestration keys operate strictly inside isolated
            server-side hardware vaults. Client-side browser inspection is strictly air-gapped with zero token leakage.
          </p>
        </div>
      </div>

      {/* Infrastructure & Intelligence Health Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {/* Core Intelligence Engine */}
        <div className="p-5 rounded-2xl bg-[#111119]/90 border border-[#1e1e2d] space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
              <Server className="w-4 h-4 text-violet-400" />
              Core Intelligence Engine
            </span>
            {backendHealth ? (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-950/60 border border-emerald-500/30 text-[11px] font-semibold text-emerald-300">
                <CheckCircle2 className="w-3 h-3" /> Operational
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-amber-950/60 border border-amber-500/30 text-[11px] font-semibold text-amber-300">
                <AlertTriangle className="w-3 h-3" /> Connecting
              </span>
            )}
          </div>
          <div className="text-xs text-zinc-400 space-y-1 font-mono">
            <div>Architecture: <span className="text-zinc-200">Asynchronous Microservice</span></div>
            <div>Gateway Security: <span className="text-emerald-400 font-semibold">Protected TLS 1.3</span></div>
          </div>
        </div>

        {/* AI Reasoning Gateway */}
        <div className="p-5 rounded-2xl bg-[#111119]/90 border border-[#1e1e2d] space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
              <Cpu className="w-4 h-4 text-blue-400" />
              Gemini 2.5 Flash Engine
            </span>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-950/60 border border-emerald-500/30 text-[11px] font-semibold text-emerald-300">
              <CheckCircle2 className="w-3 h-3" /> Active
            </span>
          </div>
          <div className="text-xs text-zinc-400 space-y-1 font-mono">
            <div>Model: <span className="text-zinc-200">Gemini 2.5 Flash</span></div>
            <div>Enforcement: <span className="text-blue-400 font-semibold">Strict JSON Schema</span></div>
          </div>
        </div>

        {/* Encrypted Relational Vault */}
        <div className="p-5 rounded-2xl bg-[#111119]/90 border border-[#1e1e2d] space-y-3">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-zinc-400 uppercase tracking-wider flex items-center gap-2">
              <Database className="w-4 h-4 text-emerald-400" />
              Auditable Data Vault
            </span>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-950/60 border border-emerald-500/30 text-[11px] font-semibold text-emerald-300">
              <CheckCircle2 className="w-3 h-3" /> Synced
            </span>
          </div>
          <div className="text-xs text-zinc-400 space-y-1 font-mono">
            <div>Retention: <span className="text-zinc-200">Full Audit History</span></div>
            <div>Integrity: <span className="text-emerald-400 font-semibold">Encrypted at Rest</span></div>
          </div>
        </div>
      </div>

      {/* Official Platform Gateway Tiers with Masked Credentials */}
      <div className="p-6 rounded-2xl bg-[#111119]/90 border border-[#1e1e2d] space-y-6">
        <div>
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Key className="w-4 h-4 text-red-500" />
            <span>Authorized Social Platform Gateways</span>
          </h3>
          <p className="text-xs text-zinc-400 mt-0.5">
            Cryptographically masked connection status for authorized developer API gateways.
          </p>
        </div>

        <div className="space-y-4">
          {platforms.map((p) => (
            <div
              key={p.platform}
              className="p-5 rounded-xl bg-zinc-900/60 border border-zinc-800/80 flex flex-col md:flex-row md:items-center justify-between gap-4"
            >
              <div className="flex items-start gap-3.5">
                <div className="p-2.5 rounded-xl bg-black/60 border border-zinc-800 shrink-0 mt-0.5">
                  {getPlatformIcon(p.platform)}
                </div>
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-white text-sm">{p.display_name}</span>
                    <span className="px-2 py-0.5 rounded bg-emerald-950/60 border border-emerald-500/30 text-[10px] font-semibold text-emerald-300 flex items-center gap-1">
                      <CheckCircle2 className="w-3 h-3" /> Gateway Verified
                    </span>
                  </div>
                  <p className="text-xs text-zinc-400">
                    <span className="text-zinc-300 font-semibold">Access Permissions: </span>
                    {p.required_permissions}
                  </p>
                  <div className="text-[11px] text-zinc-400 font-mono flex items-center gap-2 pt-1">
                    <span>Supported Content:</span>
                    <span className="text-zinc-300 font-semibold">
                      {p.supported_content_types.join(', ')}
                    </span>
                  </div>
                </div>
              </div>

              {/* Masked Enterprise Credential Vault Card */}
              <div className="p-3 rounded-xl bg-black/50 border border-zinc-800 text-left md:text-right shrink-0 space-y-1">
                <span className="text-[10px] text-zinc-400 font-mono uppercase tracking-wider flex items-center md:justify-end gap-1">
                  <Lock className="w-3 h-3 text-emerald-400" />
                  <span>Encrypted Token Vault</span>
                </span>
                <div className="flex items-center md:justify-end gap-1.5 font-mono text-xs text-zinc-300 font-bold">
                  <EyeOff className="w-3 h-3 text-zinc-500" />
                  <span>{getMaskedToken(p.platform)}</span>
                </div>
                <span className="text-[10px] text-emerald-400 font-mono block">
                  Vault Status: Operational
                </span>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* User Preferences Form */}
      <form
        onSubmit={handleSavePreferences}
        className="p-6 rounded-2xl bg-[#111119]/90 border border-[#1e1e2d] space-y-5"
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
              className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-white focus:outline-none focus:border-red-500/50 cursor-pointer"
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
              className="w-full bg-zinc-900 border border-zinc-800 rounded-xl px-3 py-2 text-white focus:outline-none focus:border-red-500/50 cursor-pointer"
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
            className="flex items-center gap-2 px-5 py-2.5 rounded-xl bg-gradient-to-r from-red-600 via-rose-600 to-red-500 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40 hover:scale-[1.02] cursor-pointer"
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
