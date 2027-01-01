'use client';

import React, { useState, Suspense } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  LayoutDashboard,
  PenTool,
  CalendarDays,
  FileText,
  User,
} from 'lucide-react';
import { Sidebar } from './Sidebar';
import { Header } from './Header';
import { DashboardAtmosphere, TypingKeywordOverlay } from './DashboardAtmosphere';

const MOBILE_TABS = [
  { name: 'Results', href: '/dashboard', icon: LayoutDashboard, prefixes: ['/dashboard', '/analysis', '/content-performance', '/analytics'] },
  { name: 'Writing', href: '/content-studio', icon: PenTool, prefixes: ['/content-studio'] },
  { name: 'Calendar', href: '/content-planner', icon: CalendarDays, prefixes: ['/content-planner'] },
  { name: 'Reports', href: '/reports', icon: FileText, prefixes: ['/reports', '/history'] },
  { name: 'Account', href: '/account', icon: User, prefixes: ['/account'] },
];

interface AppLayoutProps {
  children: React.ReactNode;
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
  hideGlobalFilters?: boolean;
}

export function AppLayout({
  children,
  title,
  subtitle,
  actions,
  hideGlobalFilters = false,
}: AppLayoutProps) {
  const [mobileOpen, setMobileOpen] = useState(false);
  const pathname = usePathname();

  return (
    <div className="flex h-dvh w-full max-w-full overflow-hidden dash-shell relative">
      {/* Live Background + Smooth Zero-Blur Rainbow Aura */}
      <DashboardAtmosphere />

      {/* Desktop & Tablet Sidebar */}
      <div className="hidden md:flex h-full shrink-0 relative z-10">
        <Suspense fallback={<div className="md:w-56 lg:w-64 bg-white/95 border-r border-slate-200" />}>
          <Sidebar />
        </Suspense>
      </div>

      {/* Mobile Slide-Over Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 md:hidden flex">
          <div
            className="fixed inset-0 bg-slate-950/55 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-50 h-full w-72 max-w-[84vw]">
            <Suspense fallback={<div className="w-72 bg-white h-full" />}>
              <Sidebar onCloseMobile={() => setMobileOpen(false)} />
            </Suspense>
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0 h-full overflow-hidden relative z-10">
        <Header
          onToggleMobile={() => setMobileOpen((prev) => !prev)}
          title={title}
          subtitle={subtitle}
          actions={actions}
          hideGlobalFilters={hideGlobalFilters}
        />
        <main className="flex-1 overflow-y-auto overflow-x-hidden px-3 sm:px-6 lg:px-8 py-4 sm:py-5 pb-24 md:pb-12">
          <div className="max-w-6xl mx-auto space-y-5">
            <TypingKeywordOverlay />
            {children}
          </div>
        </main>

        {/* Thumb-Friendly Mobile Bottom Navigation Dock */}
        <nav
          aria-label="Mobile workspace navigation"
          className="md:hidden fixed bottom-0 inset-x-0 z-40 px-2.5 pt-1.5 pb-[calc(0.45rem+env(safe-area-inset-bottom))] pointer-events-none"
        >
          <div className="pointer-events-auto dash-mobile-dock rounded-2xl grid grid-cols-5 gap-1 p-1.5">
            {MOBILE_TABS.map((tab) => {
              const Icon = tab.icon;
              const isActive = tab.prefixes.some(
                (p) => pathname === p || pathname.startsWith(`${p}/`)
              );
              return (
                <Link
                  key={tab.href}
                  href={tab.href}
                  aria-current={isActive ? 'page' : undefined}
                  className={`flex flex-col items-center justify-center gap-0.5 min-h-[46px] rounded-xl text-[10px] font-bold transition-all ${
                    isActive
                      ? 'dash-rainbow-active text-white'
                      : 'text-black hover:bg-slate-100'
                  }`}
                >
                  <Icon className="w-4 h-4 shrink-0" />
                  <span className="truncate max-w-full px-0.5">{tab.name}</span>
                </Link>
              );
            })}
          </div>
        </nav>
      </div>
    </div>
  );
}
