'use client';

import React, { useEffect, useRef, useState } from 'react';
import Link from 'next/link';
import { Menu, X as CloseIcon, ChevronDown, User, LayoutDashboard, LogOut } from 'lucide-react';
import { useAuth } from '@/components/auth/AuthContext';

export interface NavLinkItem {
  label: string;
  href: string;
}

interface TrendvexHeaderProps {
  navLinks: NavLinkItem[];
  scrolled: boolean;
  onAnalyseClick: () => void;
}

export function TrendvexHeader({ navLinks, scrolled, onAnalyseClick }: TrendvexHeaderProps) {
  const { user, openAuthModal, logout } = useAuth();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [activeHref, setActiveHref] = useState<string>('#home');
  const dropdownRef = useRef<HTMLDivElement>(null);
  const progressBarRef = useRef<HTMLDivElement>(null);

  // Zero-re-render GPU scroll-progress hairline inside the floating header dock
  useEffect(() => {
    let rafId = 0;
    const updateProgress = () => {
      rafId = 0;
      if (!progressBarRef.current) return;
      const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
      const ratio = Math.min(1, Math.max(0, window.scrollY / maxScroll));
      progressBarRef.current.style.transform = `scaleX(${ratio.toFixed(4)})`;
    };
    const onScroll = () => {
      if (!rafId) rafId = window.requestAnimationFrame(updateProgress);
    };
    updateProgress();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.removeEventListener('scroll', onScroll);
    };
  }, []);

  useEffect(() => {
    const handleOutside = (e: MouseEvent) => {
      if (dropdownRef.current && !dropdownRef.current.contains(e.target as Node)) {
        setMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  // Track which section is closest to the viewport center for crisp active pill highlight
  useEffect(() => {
    const sectionIds = navLinks.map((l) => l.href.replace(/^#/, '')).filter(Boolean);
    const updateActive = () => {
      const midY = window.scrollY + window.innerHeight * 0.48;
      if (window.scrollY < 160) {
        setActiveHref('#home');
        return;
      }
      let bestId = sectionIds[0] || 'home';
      let bestDist = Infinity;
      for (const id of sectionIds) {
        const el = document.getElementById(id);
        if (!el) continue;
        const top = el.offsetTop;
        const center = top + el.offsetHeight * 0.5;
        const dist = Math.abs(midY - center);
        if (dist < bestDist) {
          bestDist = dist;
          bestId = id;
        }
      }
      setActiveHref(`#${bestId}`);
    };
    updateActive();
    window.addEventListener('scroll', updateActive, { passive: true });
    return () => window.removeEventListener('scroll', updateActive);
  }, [navLinks]);

  const handleNavClick = (e: React.MouseEvent<HTMLAnchorElement>, href: string) => {
    if (!href.startsWith('#')) return;
    e.preventDefault();
    setMobileOpen(false);
    setActiveHref(href);

    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const behavior: ScrollBehavior = reduced ? 'auto' : 'smooth';

    if (href === '#home') {
      window.scrollTo({ top: 0, behavior });
      window.history.replaceState(null, '', href);
      return;
    }

    const id = href.slice(1);
    const target = document.getElementById(id);
    if (!target) return;

    const headerEl = e.currentTarget.closest('header');
    const headerOffset = headerEl ? headerEl.getBoundingClientRect().height + 16 : 98;
    const rect = target.getBoundingClientRect();
    const availableHeight = Math.max(240, window.innerHeight - headerOffset);

    // Center the section vertically inside the visible area below the fixed header;
    // if the section is taller than the viewport, align its heading cleanly right below the header.
    const desiredTop =
      rect.height <= availableHeight
        ? rect.top + window.scrollY - headerOffset - (availableHeight - rect.height) / 2
        : rect.top + window.scrollY - headerOffset - 12;

    window.scrollTo({ top: Math.max(0, desiredTop), behavior });
    window.history.replaceState(null, '', href);
  };

  const initials = (user?.full_name || user?.email || 'TV')
    .split(/\s+/)
    .map((s) => s[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  return (
    <header className="fixed top-0 inset-x-0 z-50 w-full pointer-events-none">
      <div
        className={`pointer-events-auto w-full tvx-header-prism tvx-header-full overflow-visible relative pt-[env(safe-area-inset-top)] transition-all duration-300 ${
          scrolled ? 'is-scrolled' : ''
        }`}
      >
        <div className="w-full max-w-[1600px] mx-auto h-[72px] sm:h-[84px] px-4 sm:px-8 lg:px-12 xl:px-14 flex items-center justify-between gap-4 sm:gap-6 relative z-10">
          {/* Official TRENDVEX Logo */}
          <a
            href="#home"
            onClick={(e) => handleNavClick(e, '#home')}
            className="flex items-center shrink-0 group py-1 min-h-[44px]"
            aria-label="TRENDVEX Home"
          >
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src="/images/trendvex-logo-horizontal.png"
              alt="TRENDVEX"
              className="h-9 sm:h-11 lg:h-12 w-auto object-contain drop-shadow-[0_0_20px_rgba(34,211,238,0.5)] transition-transform duration-300 group-hover:scale-[1.03]"
            />
          </a>

          {/* Signature Floating Glass Nav Rail with Luminous Active Capsule */}
          <nav
            className="hidden lg:flex items-center gap-1 xl:gap-1.5 p-1.5 rounded-full tvx-header-nav-rail text-[14px] xl:text-[15px] font-semibold text-white/90"
            aria-label="Primary navigation"
          >
            {navLinks.map((item) => {
              const isActive = activeHref === item.href;
              return (
                <a
                  key={item.href}
                  href={item.href}
                  onClick={(e) => handleNavClick(e, item.href)}
                  className={`whitespace-nowrap shrink-0 px-4 xl:px-5 py-2.5 rounded-full transition-all duration-250 ${
                    isActive
                      ? 'tvx-header-active-pill text-white'
                      : 'text-white/90 hover:text-white hover:bg-white/[0.12]'
                  }`}
                >
                  {item.label}
                </a>
              );
            })}
          </nav>

          {/* Auth-Aware Actions */}
          <div className="hidden lg:flex items-center gap-3 shrink-0">
            {user ? (
              <>
                <button
                  type="button"
                  onClick={onAnalyseClick}
                  className="liquid-glass-btn-primary px-6 py-2.5 rounded-full text-[14px] font-semibold cursor-pointer"
                >
                  Analyse your Content
                </button>
                <div className="relative" ref={dropdownRef}>
                  <button
                    type="button"
                    onClick={() => setMenuOpen((v) => !v)}
                    className="flex items-center gap-2 rounded-full bg-white/[0.08] hover:bg-white/[0.14] border border-white/15 pl-1.5 pr-3 py-1 transition cursor-pointer"
                    aria-expanded={menuOpen}
                    aria-label="Account menu"
                  >
                    <span className="w-7 h-7 rounded-full bg-gradient-to-tr from-cyan-400 via-blue-500 to-violet-500 flex items-center justify-center text-[11px] font-bold text-white shadow-inner">
                      {initials}
                    </span>
                    <span className="text-xs font-medium text-white max-w-[110px] truncate">{user.full_name}</span>
                    <ChevronDown className={`w-3.5 h-3.5 text-slate-300 transition-transform duration-200 ${menuOpen ? 'rotate-180' : ''}`} />
                  </button>

                  {menuOpen && (
                    <div className="absolute right-0 mt-2.5 w-60 liquid-glass-elevated p-1.5 text-xs lg-view-swap">
                      <div className="px-3 py-2.5 border-b border-[#EFEAF8]">
                        <div className="font-semibold text-[#14122B] truncate">{user.full_name}</div>
                        <div className="text-[#6E6787] truncate text-[11px] mt-0.5">{user.email}</div>
                      </div>
                      <Link
                        href="/account"
                        onClick={() => setMenuOpen(false)}
                        className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-[#14122B] hover:bg-[#F7F4FC] mt-1 transition"
                      >
                        <User className="w-3.5 h-3.5 text-[#4F5BD5]" />
                        My Account
                      </Link>
                      <Link
                        href="/dashboard"
                        onClick={() => setMenuOpen(false)}
                        className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-[#14122B] hover:bg-[#F7F4FC] transition"
                      >
                        <LayoutDashboard className="w-3.5 h-3.5 text-[#962FBF]" />
                        Analytics Dashboard
                      </Link>
                      {user.is_admin && (
                        <Link
                          href="/admin/enquiries"
                          onClick={() => setMenuOpen(false)}
                          className="flex items-center gap-2.5 px-3 py-2 rounded-xl text-[#14122B] hover:bg-[#F7F4FC] transition"
                        >
                          <User className="w-3.5 h-3.5 text-[#D62976]" />
                          Admin Enquiries
                        </Link>
                      )}
                      <button
                        type="button"
                        onClick={() => {
                          setMenuOpen(false);
                          void logout();
                        }}
                        className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl text-rose-600 hover:bg-rose-50 mt-1 transition cursor-pointer"
                      >
                        <LogOut className="w-3.5 h-3.5" />
                        Sign Out
                      </button>
                    </div>
                  )}
                </div>
              </>
            ) : (
              <>
                <button
                  type="button"
                  onClick={() => openAuthModal('login')}
                  className="px-5 py-2.5 rounded-full text-[14px] font-medium text-white/95 hover:text-white hover:bg-white/[0.12] border border-transparent hover:border-white/20 transition cursor-pointer"
                >
                  Sign In
                </button>
                <button
                  type="button"
                  onClick={onAnalyseClick}
                  className="liquid-glass-btn-primary px-6 py-2.5 rounded-full text-[14px] font-semibold cursor-pointer"
                >
                  Analyse your Content
                </button>
              </>
            )}
          </div>

          {/* Mobile Toggle (44x44 accessible tap target) */}
          <button
            type="button"
            onClick={() => setMobileOpen((v) => !v)}
            className="lg:hidden min-w-[44px] min-h-[44px] flex items-center justify-center rounded-xl bg-white/[0.12] border border-white/25 text-white hover:bg-white/20 transition cursor-pointer"
            aria-label="Toggle navigation menu"
            aria-expanded={mobileOpen}
          >
            {mobileOpen ? <CloseIcon className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>

        {/* Live Scroll-Progress Rainbow Hairline spanning full edge-to-edge width */}
        <div className="pointer-events-none absolute inset-x-0 bottom-0 h-[3px] overflow-hidden bg-white/10" aria-hidden="true">
          <div
            ref={progressBarRef}
            className="h-full w-full origin-left bg-gradient-to-r from-cyan-400 via-violet-400 via-pink-400 to-amber-300"
            style={{ transform: 'scaleX(0)' }}
          />
        </div>

        {/* Responsive Mobile Glass Drawer */}
        {mobileOpen && (
          <div className="lg:hidden border-t border-white/15 px-4 py-4 space-y-1.5 lg-view-swap">
            {navLinks.map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={(e) => handleNavClick(e, item.href)}
                className={`flex items-center min-h-[44px] px-3.5 rounded-xl text-sm font-semibold transition ${
                  activeHref === item.href
                    ? 'tvx-header-active-pill text-white'
                    : 'text-slate-100 hover:text-white hover:bg-white/[0.08]'
                }`}
              >
                {item.label}
              </a>
            ))}

            <div className="pt-3 mt-2 border-t border-white/10 space-y-2.5">
              <button
                type="button"
                onClick={() => {
                  setMobileOpen(false);
                  onAnalyseClick();
                }}
                className="w-full py-2.5 rounded-full liquid-glass-btn-primary text-sm font-semibold cursor-pointer"
              >
                Analyse your Content
              </button>

              {user ? (
                <div className="grid grid-cols-2 gap-2">
                  <Link
                    href="/account"
                    onClick={() => setMobileOpen(false)}
                    className="text-center py-2 rounded-full border border-white/15 bg-white/[0.06] text-xs font-medium text-white hover:bg-white/10"
                  >
                    My Account
                  </Link>
                  <button
                    type="button"
                    onClick={() => {
                      setMobileOpen(false);
                      void logout();
                    }}
                    className="py-2 rounded-full border border-rose-400/30 bg-rose-500/12 text-xs font-medium text-rose-200 cursor-pointer"
                  >
                    Sign Out
                  </button>
                </div>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    setMobileOpen(false);
                    openAuthModal('login');
                  }}
                  className="w-full py-2.5 rounded-full border border-white/18 bg-white/[0.05] text-sm font-medium text-white hover:bg-white/10 cursor-pointer"
                >
                  Sign In
                </button>
              )}
            </div>
          </div>
        )}
      </div>
    </header>
  );
}
