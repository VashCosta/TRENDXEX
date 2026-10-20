'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { Menu, Zap, Sparkles, Plus, Server, CheckCircle2, AlertCircle } from 'lucide-react';

interface HeaderProps {
  onToggleMobile: () => void;
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
}

export function Header({ onToggleMobile, title, subtitle, actions }: HeaderProps) {
  const [backendHealthy, setBackendHealthy] = useState<boolean | null>(null);

  useEffect(() => {
    async function checkHealth() {
      try {
        const res = await fetch('/api/health');
        if (res.ok) {
          setBackendHealthy(true);
        } else {
          setBackendHealthy(false);
        }
      } catch {
        setBackendHealthy(false);
      }
    }
    checkHealth();
  }, []);

  return (
    <header className="h-18 px-4 sm:px-6 bg-[#09090e]/90 backdrop-blur-md border-b border-[#1e1e28] sticky top-0 z-30 flex items-center justify-between">
      {/* Left: Mobile Toggle + Title */}
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onToggleMobile}
          className="md:hidden p-2 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-300 hover:text-white"
          aria-label="Toggle navigation menu"
        >
          <Menu className="w-5 h-5" />
        </button>
        <div>
          <h1 className="text-lg sm:text-xl font-bold tracking-tight text-white flex items-center gap-2">
            {title}
          </h1>
          {subtitle && (
            <p className="text-xs text-zinc-400 hidden sm:block">
              {subtitle}
            </p>
          )}
        </div>
      </div>

      {/* Right: Backend Status & Actions */}
      <div className="flex items-center gap-3">
        {/* Backend Status indicator */}
        <div className="hidden lg:flex items-center gap-2 px-3 py-1.5 rounded-full bg-zinc-900/80 border border-zinc-800 text-xs">
          <Server className="w-3.5 h-3.5 text-zinc-400" />
          <span className="text-zinc-400">FastAPI:</span>
          {backendHealthy === null ? (
            <span className="text-zinc-500 font-mono text-[11px]">Connecting...</span>
          ) : backendHealthy ? (
            <span className="flex items-center gap-1 text-emerald-400 font-medium text-[11px]">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
              Live (Port 8000)
            </span>
          ) : (
            <span className="flex items-center gap-1 text-amber-400 font-medium text-[11px]">
              <span className="w-1.5 h-1.5 rounded-full bg-amber-400"></span>
              Offline
            </span>
          )}
        </div>

        {actions}

        <Link
          href="/"
          className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-500 hover:to-rose-500 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40 hover:scale-[1.02]"
        >
          <Plus className="w-3.5 h-3.5" />
          <span className="hidden sm:inline">Analyze New Link</span>
          <span className="sm:hidden">Analyze</span>
        </Link>
      </div>
    </header>
  );
}
