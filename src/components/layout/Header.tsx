'use client';

import React, { useState, useRef, useEffect } from 'react';
import Link from 'next/link';
import {
  Menu,
  UserCircle2,
  RefreshCw,
  FileText,
  Home,
  LogOut,
  User,
} from 'lucide-react';
import { useWorkspace } from './WorkspaceContext';
import { useAuth } from '@/components/auth/AuthContext';
import { DateRangeFilter, PlatformFilter } from '@/lib/useTrendvexData';

interface HeaderProps {
  onToggleMobile: () => void;
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
  hideGlobalFilters?: boolean;
}

export function Header({
  onToggleMobile,
  title,
  subtitle,
  actions,
  hideGlobalFilters = false,
}: HeaderProps) {
  const {
    syncing,
    lastSyncedAt,
    dateRange,
    setDateRange,
    platformFilter,
    setPlatformFilter,
    accountFilter,
    setAccountFilter,
    availableAccounts,
    refresh,
  } = useWorkspace();
  const { user, openAuthModal, logout } = useAuth();

  const [profileOpen, setProfileOpen] = useState(false);
  const profileRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const onDocClick = (e: MouseEvent) => {
      if (profileRef.current && !profileRef.current.contains(e.target as Node)) setProfileOpen(false);
    };
    document.addEventListener('mousedown', onDocClick);
    return () => document.removeEventListener('mousedown', onDocClick);
  }, []);

  return (
    <header className="sticky top-0 z-30 pt-[env(safe-area-inset-top)] md:pt-3 md:px-4">
      <div className="dash-rainbow-header md:rounded-2xl overflow-visible relative">
        <div className="h-[62px] sm:h-[68px] px-3 sm:px-6 flex items-center justify-between gap-2 sm:gap-4 flex-nowrap">
          {/* Left */}
          <div className="flex items-center gap-2.5 sm:gap-3 min-w-0 shrink">
            <button
              type="button"
              onClick={onToggleMobile}
              className="md:hidden min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl bg-white border border-slate-200 text-black cursor-pointer hover:bg-slate-50 shadow-sm transition-colors shrink-0"
              aria-label="Toggle navigation menu"
            >
              <Menu className="w-5 h-5" />
            </button>
            <div className="min-w-0">
              <div className="flex items-center gap-2.5 min-w-0">
                <h1 className="text-[17px] sm:text-xl font-bold tracking-tight dash-rainbow-heading inline-block truncate leading-tight">
                  {title}
                </h1>
                <span className="hidden lg:inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full dash-rainbow-pill text-[10.5px] font-bold text-black shrink-0">
                  <span className="w-1.5 h-1.5 rounded-full bg-gradient-to-tr from-cyan-500 via-pink-500 to-amber-500 animate-pulse" />
                  Live
                </span>
              </div>
              {subtitle && (
                <p className="text-xs text-black font-medium hidden sm:block truncate leading-tight mt-0.5">{subtitle}</p>
              )}
            </div>
          </div>

        {/* Right — single crisp row, never wraps */}
        <div className="flex items-center gap-2 shrink-0 flex-nowrap">
          {!hideGlobalFilters && (
            <div className="hidden xl:flex items-center gap-2">
              <select
                value={accountFilter}
                onChange={(e) => setAccountFilter(e.target.value)}
                aria-label="Account selector"
                className="liquid-glass-input rounded-xl px-2.5 py-1.5 text-xs max-w-[140px]"
              >
                <option value="all">All Channels ({availableAccounts.length || 0})</option>
                {availableAccounts.map((acc) => (
                  <option key={acc} value={acc}>
                    {acc}
                  </option>
                ))}
              </select>

              <select
                value={platformFilter}
                onChange={(e) => setPlatformFilter(e.target.value as PlatformFilter)}
                aria-label="Platform selector"
                className="liquid-glass-input rounded-xl px-2.5 py-1.5 text-xs"
              >
                <option value="all">YouTube &amp; X</option>
                <option value="youtube">YouTube</option>
                <option value="x">X</option>
              </select>

              <select
                value={dateRange}
                onChange={(e) => setDateRange(e.target.value as DateRangeFilter)}
                aria-label="Date range selector"
                className="liquid-glass-input rounded-xl px-2.5 py-1.5 text-xs"
              >
                <option value="all">All Time</option>
                <option value="7d">Last 7 Days</option>
                <option value="14d">Last 14 Days</option>
                <option value="30d">Last 30 Days</option>
                <option value="90d">Last 90 Days</option>
              </select>
            </div>
          )}

          {actions}

          <button
            type="button"
            onClick={() => refresh(false)}
            disabled={syncing}
            title={lastSyncedAt ? `Last synced ${new Date(lastSyncedAt).toLocaleTimeString()}` : 'Refresh workspace'}
            className="p-2 rounded-xl bg-white/90 border border-indigo-100 text-slate-600 hover:text-indigo-600 hover:border-cyan-300 shadow-sm transition-colors cursor-pointer disabled:opacity-50"
            aria-label="Sync workspace data"
          >
            <RefreshCw className={`w-4 h-4 ${syncing ? 'animate-spin text-indigo-600' : ''}`} />
          </button>

          {/* Profile Menu (Auth-Aware) */}
          <div className="relative" ref={profileRef}>
            <button
              type="button"
              onClick={() => setProfileOpen((v) => !v)}
              className="flex items-center gap-2 p-1.5 pr-2.5 rounded-xl bg-white/85 border border-indigo-100 text-[#14122b] hover:border-pink-300 shadow-sm transition-colors cursor-pointer"
              aria-label="Profile menu"
            >
              <UserCircle2 className="w-4 h-4 text-indigo-600" />
              {user && <span className="hidden sm:inline text-xs font-medium max-w-[96px] truncate">{user.full_name}</span>}
            </button>
            {profileOpen && (
              <div className="absolute right-0 mt-2 w-56 liquid-glass-elevated p-1.5 text-xs z-50 lg-view-swap">
                {user ? (
                  <div className="px-3 py-2 border-b border-white/10">
                    <div className="font-semibold text-white truncate">{user.full_name}</div>
                    <div className="text-slate-400 truncate text-[11px]">{user.email}</div>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => {
                      setProfileOpen(false);
                      openAuthModal('login');
                    }}
                    className="w-full text-left px-3 py-2 rounded-xl text-cyan-300 hover:bg-white/8 font-semibold cursor-pointer"
                  >
                    Sign In / Create Account
                  </button>
                )}
                <Link href="/account" onClick={() => setProfileOpen(false)} className="flex items-center gap-2 px-3 py-2 rounded-xl text-slate-200 hover:text-white hover:bg-white/8 mt-1">
                  <User className="w-3.5 h-3.5 text-cyan-300" /> Account
                </Link>
                {user?.is_admin && (
                  <Link href="/admin/enquiries" onClick={() => setProfileOpen(false)} className="flex items-center gap-2 px-3 py-2 rounded-xl text-slate-200 hover:text-white hover:bg-white/8">
                    <FileText className="w-3.5 h-3.5 text-sky-300" /> Admin Enquiries
                  </Link>
                )}
                <Link href="/" onClick={() => setProfileOpen(false)} className="flex items-center gap-2 px-3 py-2 rounded-xl text-slate-200 hover:text-white hover:bg-white/8">
                  <Home className="w-3.5 h-3.5 text-violet-300" /> Main Website
                </Link>
                <Link href="/reports" onClick={() => setProfileOpen(false)} className="flex items-center gap-2 px-3 py-2 rounded-xl text-slate-200 hover:text-white hover:bg-white/8">
                  <FileText className="w-3.5 h-3.5 text-pink-300" /> Reports
                </Link>
                {user && (
                  <button
                    type="button"
                    onClick={() => {
                      setProfileOpen(false);
                      void logout();
                    }}
                    className="w-full flex items-center gap-2 px-3 py-2 rounded-xl text-rose-300 hover:bg-rose-500/15 mt-1 cursor-pointer"
                  >
                    <LogOut className="w-3.5 h-3.5" /> Sign Out
                  </button>
                )}
              </div>
            )}
            </div>
          </div>
        </div>
        <div className="dash-rainbow-ribbon md:rounded-b-2xl" aria-hidden="true" />
      </div>
    </header>
  );
}
