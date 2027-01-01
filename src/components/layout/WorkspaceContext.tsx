'use client';

import React, { createContext, useContext, useState, useEffect, useCallback, useMemo } from 'react';
import { AnalysisRecord, PlatformStatus } from '@/types/trendvex';
import { DateRangeFilter, PlatformFilter } from '@/lib/useTrendvexData';
import { useAuth } from '@/components/auth/AuthContext';

interface ToastItem {
  id: number;
  message: string;
  tone: 'info' | 'success' | 'error';
}

interface WorkspaceContextValue {
  analyses: AnalysisRecord[];
  setAnalyses: React.Dispatch<React.SetStateAction<AnalysisRecord[]>>;
  platforms: PlatformStatus[];
  loading: boolean;
  syncing: boolean;
  error: string | null;
  lastSyncedAt: string | null;
  dateRange: DateRangeFilter;
  setDateRange: (range: DateRangeFilter) => void;
  platformFilter: PlatformFilter;
  setPlatformFilter: (platform: PlatformFilter) => void;
  accountFilter: string;
  setAccountFilter: (account: string) => void;
  availableAccounts: string[];
  refresh: (silent?: boolean) => Promise<void>;
  notify: (message: string, tone?: ToastItem['tone']) => void;
}

const WorkspaceContext = createContext<WorkspaceContextValue | null>(null);

export function WorkspaceProvider({ children }: { children: React.ReactNode }) {
  const { user, loading: authLoading } = useAuth();
  const [analyses, setAnalyses] = useState<AnalysisRecord[]>([]);
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [lastSyncedAt, setLastSyncedAt] = useState<string | null>(null);

  const [dateRange, setDateRange] = useState<DateRangeFilter>('all');
  const [platformFilter, setPlatformFilter] = useState<PlatformFilter>('all');
  const [accountFilter, setAccountFilter] = useState<string>('all');
  const [toasts, setToasts] = useState<ToastItem[]>([]);

  const notify = useCallback((message: string, tone: ToastItem['tone'] = 'info') => {
    const id = Date.now() + Math.floor(Math.random() * 1000);
    setToasts((prev) => [...prev.slice(-2), { id, message, tone }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 3200);
  }, []);

  const refresh = useCallback(async (silent = true) => {
    setSyncing(true);
    setError(null);
    try {
      const [analysesRes, platformsRes] = await Promise.all([
        fetch('/api/analyses?limit=100', { cache: 'no-store' }),
        fetch('/api/platforms', { cache: 'no-store' }),
      ]);

      if (!analysesRes.ok && !platformsRes.ok) {
        throw new Error('Unable to reach the TRENDVEX Java Spring Boot backend.');
      }

      if (analysesRes.ok) {
        const data = await analysesRes.json();
        if (Array.isArray(data)) setAnalyses(data);
      } else if (analysesRes.status === 401) {
        // Signed out: never keep another user's cached entries in state
        setAnalyses([]);
      }
      if (platformsRes.ok) {
        const pData = await platformsRes.json();
        if (Array.isArray(pData)) setPlatforms(pData);
      }

      setLastSyncedAt(new Date().toISOString());
      if (!silent) {
        notify('Workspace data synchronized with backend.', 'success');
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Failed to load workspace data.';
      setError(msg);
      if (!silent) {
        notify(msg, 'error');
      }
    } finally {
      setLoading(false);
      setSyncing(false);
    }
  }, [notify]);

  // Re-sync user-owned DB entries immediately whenever auth state changes (login, signup, logout)
  useEffect(() => {
    if (authLoading) return;
    if (!user) {
      setAnalyses([]);
    }
    void refresh(true);
  }, [authLoading, user?.id, refresh]);

  const availableAccounts = useMemo(() => {
    const set = new Set<string>();
    for (const r of analyses) {
      if (r.creator && r.creator !== 'Credentials Missing' && r.creator !== 'Authorization Required') {
        set.add(r.creator);
      }
    }
    return Array.from(set).sort();
  }, [analyses]);

  return (
    <WorkspaceContext.Provider
      value={{
        analyses,
        setAnalyses,
        platforms,
        loading,
        syncing,
        error,
        lastSyncedAt,
        dateRange,
        setDateRange,
        platformFilter,
        setPlatformFilter,
        accountFilter,
        setAccountFilter,
        availableAccounts,
        refresh,
        notify,
      }}
    >
      {children}

      {/* Global Toast Stack */}
      {toasts.length > 0 && (
        <div className="fixed bottom-5 right-5 z-50 flex flex-col gap-2 pointer-events-none" aria-live="polite">
          {toasts.map((t) => (
            <div
              key={t.id}
              className={`px-4 py-2.5 rounded-xl border text-xs font-medium shadow-xl backdrop-blur-md animate-fadeIn ${
                t.tone === 'success'
                  ? 'bg-[#0D1422]/95 border-[#36D6D0]/40 text-[#F8FAFC]'
                  : t.tone === 'error'
                  ? 'bg-[#1a1020]/95 border-rose-500/40 text-rose-200'
                  : 'bg-[#111B2E]/95 border-[#5B8CFF]/40 text-[#F8FAFC]'
              }`}
            >
              {t.message}
            </div>
          ))}
        </div>
      )}
    </WorkspaceContext.Provider>
  );
}

export function useWorkspace() {
  const ctx = useContext(WorkspaceContext);
  if (!ctx) {
    throw new Error('useWorkspace must be used within WorkspaceProvider');
  }
  return ctx;
}
