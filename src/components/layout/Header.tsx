'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { Menu, Zap, Sparkles, Plus, Server, Radio } from 'lucide-react';
import { YouTubeIcon, InstagramGradientIcon, GoogleIcon, GeminiSparkIcon, XIcon } from '@/components/trendvex/PlatformIcons';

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
    <header className="relative bg-[#09090e]/95 backdrop-blur-xl border-b border-[#1e1e2d] sticky top-0 z-30">
      {/* Google 4-Color Signature Accent Stripe */}
      <div className="h-[2px] w-full gradient-google shadow-sm shadow-blue-500/20" />

      <div className="h-16 px-4 sm:px-6 flex items-center justify-between">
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
            <h1 className="text-base sm:text-lg font-bold tracking-tight text-white flex items-center gap-2">
              {title}
            </h1>
            {subtitle && (
              <p className="text-[11px] text-zinc-400 hidden sm:block">
                {subtitle}
              </p>
            )}
          </div>
        </div>

        {/* Center: Live Platform Beacons (Desktop) */}
        <div className="hidden xl:flex items-center gap-3 px-3 py-1 rounded-full bg-zinc-950/80 border border-zinc-800/80 text-[11px]">
          <span className="text-zinc-500 font-medium">Gateways:</span>
          
          <div className="flex items-center gap-1.5 text-zinc-300">
            <span className="w-1.5 h-1.5 rounded-full bg-red-500 animate-pulse" />
            <span className="text-[10px] font-mono font-semibold">YouTube</span>
          </div>

          <span className="text-zinc-700">&bull;</span>

          <div className="flex items-center gap-1.5 text-zinc-300">
            <span className="w-1.5 h-1.5 rounded-full bg-pink-500 animate-pulse" />
            <span className="text-[10px] font-mono font-semibold">Instagram</span>
          </div>

          <span className="text-zinc-700">&bull;</span>

          <div className="flex items-center gap-1.5 text-zinc-300">
            <span className="w-1.5 h-1.5 rounded-full bg-blue-400 animate-pulse" />
            <span className="text-[10px] font-mono font-semibold">Gemini 2.5</span>
          </div>

          <span className="text-zinc-700">&bull;</span>

          <div className="flex items-center gap-1.5 text-zinc-300">
            <span className="w-1.5 h-1.5 rounded-full bg-sky-400 animate-pulse" />
            <span className="text-[10px] font-mono font-semibold">X</span>
          </div>
        </div>

        {/* Right: Backend Status & Actions */}
        <div className="flex items-center gap-3">
          {/* Backend Status indicator */}
          <div className="hidden lg:flex items-center gap-2 px-3 py-1 rounded-full bg-zinc-900/90 border border-zinc-800 text-xs shadow-sm">
            <Server className="w-3.5 h-3.5 text-zinc-400" />
            <span className="text-zinc-400">FastAPI:</span>
            {backendHealthy === null ? (
              <span className="text-zinc-500 font-mono text-[11px]">Connecting...</span>
            ) : backendHealthy ? (
              <span className="flex items-center gap-1 text-emerald-400 font-medium text-[11px]">
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 shadow-sm shadow-emerald-400 animate-pulse" />
                Live:8000
              </span>
            ) : (
              <span className="flex items-center gap-1 text-amber-400 font-medium text-[11px]">
                <span className="w-1.5 h-1.5 rounded-full bg-amber-400" />
                Offline
              </span>
            )}
          </div>

          {actions}

          <Link
            href="/"
            className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-gradient-to-r from-red-600 via-rose-600 to-red-500 hover:from-red-500 hover:to-rose-500 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40 hover:scale-[1.02]"
          >
            <Plus className="w-3.5 h-3.5" />
            <span className="hidden sm:inline">Decode URL</span>
            <span className="sm:hidden">Decode</span>
          </Link>
        </div>
      </div>
    </header>
  );
}
