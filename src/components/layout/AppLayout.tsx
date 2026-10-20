'use client';

import React, { useState, Suspense } from 'react';
import { Sidebar } from './Sidebar';
import { Header } from './Header';

interface AppLayoutProps {
  children: React.ReactNode;
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
}

export function AppLayout({
  children,
  title,
  subtitle,
  actions,
}: AppLayoutProps) {
  const [mobileOpen, setMobileOpen] = useState(false);

  return (
    <div className="flex h-screen w-screen overflow-hidden bg-[#09090e] text-zinc-100">
      {/* Desktop Sidebar */}
      <div className="hidden md:flex h-full shrink-0">
        <Suspense fallback={<div className="w-64 bg-[#0a0a0f] border-r border-[#1e1e28]" />}>
          <Sidebar />
        </Suspense>
      </div>

      {/* Mobile Drawer Backdrop & Sidebar */}
      {mobileOpen && (
        <div className="fixed inset-0 z-40 md:hidden flex">
          <div
            className="fixed inset-0 bg-black/80 backdrop-blur-sm"
            onClick={() => setMobileOpen(false)}
          />
          <div className="relative z-50 h-full w-64 max-w-[80vw]">
            <Suspense fallback={<div className="w-64 bg-[#0a0a0f]" />}>
              <Sidebar onCloseMobile={() => setMobileOpen(false)} />
            </Suspense>
          </div>
        </div>
      )}

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 h-full overflow-hidden">
        <Header
          onToggleMobile={() => setMobileOpen((prev) => !prev)}
          title={title}
          subtitle={subtitle}
          actions={actions}
        />
        <main className="flex-1 overflow-y-auto p-4 sm:p-6 lg:p-8">
          <div className="max-w-7xl mx-auto space-y-6">
            {children}
          </div>
        </main>
      </div>
    </div>
  );
}
