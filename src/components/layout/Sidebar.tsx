'use client';

import React from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  Compass,
  LayoutDashboard,
  History,
  Settings,
  Sparkles,
  ExternalLink,
  ShieldCheck,
  Zap,
  Flame,
  ArrowUpRight
} from 'lucide-react';

interface SidebarProps {
  onCloseMobile?: () => void;
}

export function Sidebar({ onCloseMobile }: SidebarProps) {
  const pathname = usePathname();

  const navItems = [
    { name: 'Analyze Link', href: '/', icon: Compass },
    { name: 'Workspace', href: '/dashboard', icon: LayoutDashboard },
    { name: 'Analysis History', href: '/history', icon: History },
    { name: 'API & Settings', href: '/settings', icon: Settings },
  ];

  return (
    <aside className="w-64 bg-[#0a0a0f] border-r border-[#1e1e28] flex flex-col h-full shrink-0 select-none">
      {/* Brand Header */}
      <div className="h-18 px-5 border-b border-[#1e1e28] flex items-center justify-between">
        <Link href="/" className="flex items-center gap-3 group" onClick={onCloseMobile}>
          <div className="w-9 h-9 rounded-xl bg-gradient-to-tr from-red-600 via-rose-500 to-violet-600 flex items-center justify-center shadow-lg shadow-red-950/50 group-hover:scale-105 transition-transform duration-200">
            <Zap className="w-5 h-5 text-white fill-white" />
          </div>
          <div className="flex flex-col">
            <div className="flex items-center gap-1.5">
              <span className="font-black tracking-wider text-white text-lg">TREND<span className="text-red-500">VEX</span></span>
            </div>
            <span className="text-[10px] text-zinc-400 font-medium tracking-tight">Decode the Trend.</span>
          </div>
        </Link>
      </div>

      {/* Platform Support Pills */}
      <div className="px-4 py-3 bg-[#111118]/80 border-b border-[#1e1e28]/70 flex items-center justify-between text-[11px] text-zinc-400">
        <span className="flex items-center gap-1.5 font-medium">
          <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
          Engines Ready
        </span>
        <div className="flex items-center gap-1 text-[10px] font-semibold text-zinc-300">
          <span className="px-1.5 py-0.5 rounded bg-zinc-800/80 border border-zinc-700/50">YT</span>
          <span className="px-1.5 py-0.5 rounded bg-zinc-800/80 border border-zinc-700/50">IG</span>
          <span className="px-1.5 py-0.5 rounded bg-zinc-800/80 border border-zinc-700/50">X</span>
        </div>
      </div>

      {/* Main Navigation */}
      <nav className="flex-1 px-3 py-4 space-y-1.5 overflow-y-auto">
        <div className="px-3 pb-1 text-[10px] font-bold text-zinc-300 uppercase tracking-wider">
          Platform Navigation
        </div>
        {navItems.map((item) => {
          const Icon = item.icon;
          const isActive = pathname === item.href || (item.href !== '/' && pathname.startsWith(item.href));

          return (
            <Link
              key={item.href}
              href={item.href}
              onClick={onCloseMobile}
              className={`flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm font-medium transition-all duration-150 group ${
                isActive
                  ? 'bg-gradient-to-r from-red-950/60 via-red-900/30 to-zinc-900/60 text-white border border-red-500/30 shadow-md shadow-red-950/20'
                  : 'text-zinc-400 hover:text-white hover:bg-zinc-900/60'
              }`}
            >
              <Icon
                className={`w-4 h-4 transition-colors ${
                  isActive ? 'text-red-400' : 'text-zinc-500 group-hover:text-zinc-300'
                }`}
              />
              <span className="flex-1">{item.name}</span>
            </Link>
          );
        })}
      </nav>

      {/* Grounded Truth Callout */}
      <div className="p-3 mx-3 mb-4 rounded-xl bg-gradient-to-br from-zinc-900/90 to-[#12121c] border border-[#272738] text-xs">
        <div className="flex items-center gap-1.5 text-zinc-300 font-semibold mb-1">
          <ShieldCheck className="w-3.5 h-3.5 text-red-400" />
          <span>No Fabricated Data</span>
        </div>
        <p className="text-[11px] text-zinc-400 leading-relaxed">
          TRENDVEX computes metrics strictly from authorized API payloads. Missing fields remain undisclosed with full formula transparency.
        </p>
      </div>

      {/* Footer Info */}
      <div className="p-4 border-t border-[#1e1e28] flex items-center justify-between text-xs text-zinc-300">
        <span className="font-mono">v1.0.0-prod</span>
        <span className="text-zinc-400">FastAPI &bull; Next.js</span>
      </div>
    </aside>
  );
}
