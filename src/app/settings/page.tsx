'use client';

import React, { useEffect, useState, useCallback } from 'react';
import {
  CheckCircle2,
  XCircle,
  RefreshCw,
  Server,
  Info,
} from 'lucide-react';
import { AppLayout } from '@/components/layout/AppLayout';
import { useWorkspace } from '@/components/layout/WorkspaceContext';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { PlatformStatus } from '@/types/trendvex';
import { SystemStatus } from '@/lib/supabase/status';

export default function SettingsPage() {
  const { notify, refresh: refreshWorkspace } = useWorkspace();
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [backendHealthy, setBackendHealthy] = useState<boolean | null>(null);
  const [backendInfo, setBackendInfo] = useState<string>('');
  const [systemStatus, setSystemStatus] = useState<SystemStatus | null>(null);
  const [loading, setLoading] = useState(true);
  const [connectingPlatform, setConnectingPlatform] = useState<string | null>(null);
  const [lastChecked, setLastChecked] = useState<string | null>(null);
  const [syncNotice, setSyncNotice] = useState<{ msg: string; ok: boolean } | null>(null);

  const fetchStatuses = useCallback(async () => {
    setLoading(true);
    try {
      const [platRes, healthRes, quotaRes] = await Promise.all([
        fetch('/api/platforms', { cache: 'no-store' }),
        fetch('/api/health', { cache: 'no-store' }),
        fetch('/api/ai/quota', { cache: 'no-store' }),
      ]);

      if (platRes.ok) {
        const pData = await platRes.json();
        if (Array.isArray(pData)) setPlatforms(pData);
      }

      if (healthRes.ok) {
        const hData = await healthRes.json();
        const isHealthy = hData.status === 'healthy';
        setBackendHealthy(isHealthy);
        setBackendInfo(
          typeof hData.backend === 'object' && hData.backend?.service
            ? `${hData.backend.service} (${hData.backend.version || 'v1'})`
            : String(hData.backend || '')
        );
      } else {
        setBackendHealthy(false);
      }

      if (quotaRes.ok) {
        const qData = await quotaRes.json();
        if (qData.status) setSystemStatus(qData.status);
      }
      setLastChecked(new Date().toISOString());
    } catch {
      setBackendHealthy(false);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchStatuses();
  }, [fetchStatuses]);

  const handleVerifyIntegration = async (platform: string) => {
    setConnectingPlatform(platform);
    try {
      const res = await fetch(`/api/integrations/${platform}/connect`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({}),
      });
      const data = await res.json();
      const ok = Boolean(data.configured);
      setSyncNotice({
        msg: data.message || `${platform.toUpperCase()} status verified.`,
        ok,
      });
      notify(
        data.message || `${platform.toUpperCase()} check completed.`,
        ok ? 'success' : 'info'
      );
      await fetchStatuses();
      await refreshWorkspace(true);
    } catch {
      setSyncNotice({ msg: `Unable to reach /api/integrations/${platform}/connect.`, ok: false });
      notify('Integration verification request failed.', 'error');
    } finally {
      setConnectingPlatform(null);
    }
  };

  const getIcon = (platform: string) => {
    if (platform === 'youtube') return <YouTubeIcon className="w-5 h-5 text-red-500" />;
    if (platform === 'x') return <XIcon className="w-5 h-5 text-[#5B8CFF]" />;
    return null;
  };

  return (
    <AppLayout
      title="Settings & Integrations"
      subtitle="Java Spring Boot health, platform credentials verification, and workspace preferences"
      hideGlobalFilters
      actions={
        <button
          type="button"
          onClick={fetchStatuses}
          disabled={loading}
          className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-[#111B2E] border border-[#5B8CFF]/20 hover:border-[#5B8CFF]/45 text-xs font-medium text-[#F8FAFC] cursor-pointer disabled:opacity-50 transition-colors"
        >
          <RefreshCw className={`w-3.5 h-3.5 text-[#36D6D0] ${loading ? 'animate-spin' : ''}`} />
          <span className="hidden sm:inline">Check Status</span>
        </button>
      }
    >
      {/* Backend & Sync Summary */}
      <div className="saas-card p-5 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[#080B14] border border-[#5B8CFF]/25 flex items-center justify-center">
            <Server className="w-4 h-4 text-[#5B8CFF]" />
          </div>
          <div>
            <div className="text-sm font-semibold text-[#F8FAFC]">Java Spring Boot API Backend</div>
            <div className="text-xs text-[#94A3B8]">
              {backendHealthy === null
                ? 'Checking connection...'
                : backendHealthy
                ? `Connected — ${backendInfo}`
                : 'Backend unreachable on configured API URL'}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-3 text-xs">
          {lastChecked && (
            <span className="text-[#94A3B8] font-mono">
              Checked {new Date(lastChecked).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
            </span>
          )}
          <span
            className={`px-2.5 py-1 rounded-lg font-medium ${
              backendHealthy
                ? 'bg-[#36D6D0]/10 border border-[#36D6D0]/30 text-[#36D6D0]'
                : 'bg-red-500/10 border border-red-500/30 text-red-300'
            }`}
          >
            {backendHealthy ? 'Online' : backendHealthy === false ? 'Offline' : 'Checking'}
          </span>
        </div>
      </div>

      {/* Social Platform Integrations */}
      <div className="space-y-3">
        <div>
          <h2 className="text-sm font-semibold text-[#F8FAFC]">Connected Platforms</h2>
          <p className="text-xs text-[#94A3B8]">
            Connection credentials are managed securely on the server and are never exposed in the browser.
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
          {platforms.length > 0 ? (
            platforms.map((p) => (
              <div key={p.platform} className="saas-card p-5 flex flex-col justify-between space-y-4">
                <div className="space-y-3">
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2.5">
                      <div className="p-2 rounded-xl bg-[#080B14] border border-[#5B8CFF]/20">
                        {getIcon(p.platform)}
                      </div>
                      <div>
                        <div className="text-sm font-semibold text-[#F8FAFC]">{p.display_name}</div>
                        <div className="text-[11px] text-[#94A3B8] capitalize">
                          {p.supported_content_types.join(', ')}
                        </div>
                      </div>
                    </div>
                    {p.configured ? (
                      <CheckCircle2 className="w-4 h-4 text-[#36D6D0] shrink-0" aria-label="Configured" />
                    ) : (
                      <XCircle className="w-4 h-4 text-[#94A3B8] shrink-0" aria-label="Not configured" />
                    )}
                  </div>

                  <div className="text-xs text-[#F8FAFC]">
                    {p.configured ? 'Connected and active' : 'Unavailable — sample preview active'}
                  </div>

                  <div className="p-2.5 rounded-xl bg-[#080B14] border border-[#5B8CFF]/15 text-[11px] text-[#94A3B8]">
                    <strong className="text-[#F8FAFC]">Access:</strong> Public content &amp; analytics summary
                  </div>
                </div>

                <div className="pt-3 border-t border-[#5B8CFF]/15 flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => handleVerifyIntegration(p.platform)}
                    disabled={connectingPlatform === p.platform}
                    className="px-3 py-1.5 rounded-lg bg-[#080B14] border border-[#5B8CFF]/25 hover:border-[#36D6D0]/50 text-[11px] font-medium text-[#F8FAFC] cursor-pointer disabled:opacity-50 transition-colors"
                  >
                    {connectingPlatform === p.platform ? 'Verifying...' : 'Verify Gateway'}
                  </button>
                </div>
              </div>
            ))
          ) : (
            <div className="md:col-span-3 saas-card p-6 text-xs text-[#94A3B8]">
              {loading ? 'Loading platform integration status...' : 'Platform status unavailable while backend is offline.'}
            </div>
          )}
        </div>

        {syncNotice && (
          <div
            className={`p-3 rounded-xl text-xs border ${
              syncNotice.ok
                ? 'bg-[#36D6D0]/10 border-[#36D6D0]/30 text-[#36D6D0]'
                : 'bg-amber-950/30 border-amber-500/30 text-amber-200'
            }`}
          >
            {syncNotice.msg}
          </div>
        )}
      </div>

      {/* AI & Database Providers */}
      {systemStatus && (
        <div className="saas-card p-5 space-y-3">
          <h2 className="text-sm font-semibold text-[#F8FAFC]">Workspace Services</h2>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
            <div className="p-3 rounded-xl bg-[#080B14] border border-[#5B8CFF]/15 flex items-center justify-between">
              <span className="text-[#94A3B8]">AI Analysis Engine</span>
              <span className={systemStatus.openAiConfigured || systemStatus.geminiConfigured ? 'text-[#36D6D0]' : 'text-[#94A3B8]'}>
                {systemStatus.openAiConfigured || systemStatus.geminiConfigured ? 'Active' : 'Standard Mode'}
              </span>
            </div>
            <div className="p-3 rounded-xl bg-[#080B14] border border-[#5B8CFF]/15 flex items-center justify-between">
              <span className="text-[#94A3B8]">Content Intelligence</span>
              <span className="text-[#36D6D0]">Active</span>
            </div>
            <div className="p-3 rounded-xl bg-[#080B14] border border-[#5B8CFF]/15 flex items-center justify-between">
              <span className="text-[#94A3B8]">Account Storage</span>
              <span className="text-[#36D6D0]">Persistent</span>
            </div>
          </div>
          <p className="text-[11px] text-[#94A3B8] flex items-center gap-1.5">
            <Info className="w-3.5 h-3.5 text-[#5B8CFF]" />
            <span>Your saved analyses and reports are stored securely per account.</span>
          </p>
        </div>
      )}
    </AppLayout>
  );
}
