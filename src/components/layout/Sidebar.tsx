'use client';

import React from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  LayoutDashboard,
  PenTool,
  CalendarDays,
  FileText,
  ArrowLeft,
  User,
} from 'lucide-react';

interface SidebarProps {
  onCloseMobile?: () => void;
}

interface NavItem {
  name: string;
  href: string;
  icon: React.ComponentType<{ className?: string }>;
  matchPrefixes?: string[];
  section: 'workspace' | 'account';
  accent: string;
}

const NAV_ITEMS: NavItem[] = [
  {
    name: 'Results',
    href: '/dashboard',
    icon: LayoutDashboard,
    matchPrefixes: ['/dashboard', '/analysis', '/content-performance', '/analytics'],
    section: 'workspace',
    accent: 'text-cyan-600',
  },
  {
    name: 'Content Writing',
    href: '/content-studio',
    icon: PenTool,
    matchPrefixes: ['/content-studio'],
    section: 'workspace',
    accent: 'text-violet-600',
  },
  {
    name: 'Content Calendar',
    href: '/content-planner',
    icon: CalendarDays,
    matchPrefixes: ['/content-planner'],
    section: 'workspace',
    accent: 'text-pink-600',
  },
  {
    name: 'Reports',
    href: '/reports',
    icon: FileText,
    matchPrefixes: ['/reports', '/history'],
    section: 'workspace',
    accent: 'text-amber-600',
  },
  {
    name: 'Account',
    href: '/account',
    icon: User,
    matchPrefixes: ['/account'],
    section: 'account',
    accent: 'text-emerald-600',
  },
];

export function Sidebar({ onCloseMobile }: SidebarProps) {
  const pathname = usePathname();

  const renderGroup = (label: string, section: NavItem['section']) => (
    <div className="space-y-1">
      <div className="px-3 pt-4 pb-1 text-[10px] font-bold text-black uppercase tracking-[0.14em]">
        {label}
      </div>
      {NAV_ITEMS.filter((i) => i.section === section).map((item) => {
        const Icon = item.icon;
        const prefixes = item.matchPrefixes || [item.href];
        const isActive = prefixes.some(
          (prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`)
        );

        return (
          <Link
            key={item.href}
            href={item.href}
            onClick={onCloseMobile}
            aria-current={isActive ? 'page' : undefined}
            className={`flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-[13.5px] font-semibold transition-all duration-300 ${
              isActive
                ? 'dash-rainbow-active text-white scale-[1.02]'
                : 'dash-rainbow-nav text-black hover:text-black'
            }`}
          >
            <Icon
              className={`w-4 h-4 shrink-0 ${
                isActive ? 'text-white' : item.accent
              }`}
            />
            <span className="truncate">{item.name}</span>
          </Link>
        );
      })}
    </div>
  );

  return (
    <aside className="w-full md:w-56 lg:w-64 bg-white/95 backdrop-blur-xl border-r border-slate-200/80 shadow-[8px_0_28px_-18px_rgba(15,23,42,0.14)] flex flex-col h-full shrink-0 select-none relative">
      {/* Rainbow top accent hairline */}
      <div className="h-[3px] w-full bg-gradient-to-r from-cyan-400 via-indigo-500 via-pink-500 to-amber-400 shrink-0" />

      {/* Brand Header */}
      <div className="h-16 px-5 border-b border-slate-200/70 flex items-center justify-between">
        <Link href="/" className="flex items-center gap-2.5 group" onClick={onCloseMobile}>
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src="/images/trendvex-icon.png"
            alt="TRENDVEX"
            className="w-9 h-auto object-contain drop-shadow-[0_4px_12px_rgba(79,91,213,0.35)] transition-transform group-hover:scale-105"
          />
          <div className="flex flex-col">
            <span className="font-extrabold tracking-[0.14em] text-black text-sm leading-none">
              TREND<span className="dash-rainbow-text">VEX</span>
            </span>
            <span className="text-[11px] text-black font-bold mt-1">
              Workspace
            </span>
          </div>
        </Link>
      </div>

      {/* Focused 5-Item Navigation */}
      <nav className="flex-1 px-3 py-2 overflow-y-auto space-y-1" aria-label="Workspace navigation">
        {renderGroup('Workspace', 'workspace')}
        {renderGroup('Account', 'account')}
      </nav>

      {/* Footer Link */}
      <div className="p-3 border-t border-slate-200/70">
        <Link
          href="/"
          onClick={onCloseMobile}
          className="flex items-center justify-between px-3 py-2 rounded-xl text-xs font-semibold text-slate-700 hover:text-indigo-700 hover:bg-white/90 transition-all"
        >
          <span className="flex items-center gap-2">
            <ArrowLeft className="w-3.5 h-3.5 text-cyan-600" />
            <span>Main Website</span>
          </span>
          <span className="inline-flex items-center gap-1 text-[10px] font-mono text-emerald-600 font-bold">
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-500 animate-pulse" />
            Live
          </span>
        </Link>
      </div>
    </aside>
  );
}
