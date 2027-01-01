'use client';

import React, { useEffect, useRef, useState, useCallback } from 'react';
import {
  ChevronUp,
  ChevronDown,
  ArrowRight,
  Sparkles,
  TrendingUp,
  Play,
  Compass,
} from 'lucide-react';
import { YouTubeIcon, XIcon } from '@/components/trendvex/PlatformIcons';

interface ScrollStoryStageProps {
  onSceneChange?: (sceneIndex: number, progress: number) => void;
  onExploreServices?: () => void;
  onDiscoverTrendvex?: () => void;
  onAnalyseContent?: () => void;
}

function clamp01(v: number): number {
  return Math.max(0, Math.min(1, v));
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t;
}

function interpolateRgb(c1: [number, number, number], c2: [number, number, number], t: number): string {
  const r = Math.round(lerp(c1[0], c2[0], t));
  const g = Math.round(lerp(c1[1], c2[1], t));
  const b = Math.round(lerp(c1[2], c2[2], t));
  return `rgb(${r}, ${g}, ${b})`;
}

export function ScrollStoryStage({
  onSceneChange,
  onExploreServices,
  onDiscoverTrendvex,
  onAnalyseContent,
}: ScrollStoryStageProps) {
  const spacerRef = useRef<HTMLDivElement | null>(null);
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const onSceneChangeRef = useRef(onSceneChange);
  onSceneChangeRef.current = onSceneChange;

  const [progress, setProgress] = useState(0);
  const [reducedMotion, setReducedMotion] = useState(false);
  const [lowPowerDevice, setLowPowerDevice] = useState(false);
  const [isMobile, setIsMobile] = useState(false);

  const smoothRef = useRef(0);
  const targetRef = useRef(0);
  const mouseRef = useRef({ x: 0, y: 0 });
  const visibleRef = useRef(true);

  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReducedMotion(mq.matches);
    const updateViewportFlags = () => {
      const cores = typeof navigator !== 'undefined' && navigator.hardwareConcurrency ? navigator.hardwareConcurrency : 8;
      setLowPowerDevice(cores <= 2 || window.innerWidth < 640);
      setIsMobile(window.innerWidth < 768);
    };
    updateViewportFlags();

    const listener = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener('change', listener);
    window.addEventListener('resize', updateViewportFlags);
    return () => {
      mq.removeEventListener('change', listener);
      window.removeEventListener('resize', updateViewportFlags);
    };
  }, []);

  // Compute scroll target progress inside 270vh stage spacer
  useEffect(() => {
    const updateTarget = () => {
      const el = spacerRef.current;
      if (!el) return;
      const rect = el.getBoundingClientRect();
      const maxScroll = Math.max(1, el.offsetHeight - window.innerHeight);
      targetRef.current = clamp01(-rect.top / maxScroll);
      visibleRef.current = rect.bottom > -100 && rect.top < window.innerHeight + 100;
    };

    updateTarget();
    window.addEventListener('scroll', updateTarget, { passive: true });
    window.addEventListener('resize', updateTarget);
    return () => {
      window.removeEventListener('scroll', updateTarget);
      window.removeEventListener('resize', updateTarget);
    };
  }, []);

  const handleMouseMove = useCallback(
    (e: React.MouseEvent<HTMLDivElement>) => {
      if (reducedMotion || lowPowerDevice) return;
      const nx = (e.clientX / window.innerWidth - 0.5) * 2;
      const ny = (e.clientY / window.innerHeight - 0.5) * 2;
      mouseRef.current = { x: nx, y: ny };
      if (spacerRef.current) {
        spacerRef.current.style.setProperty('--hero-mx', nx.toFixed(4));
        spacerRef.current.style.setProperty('--hero-my', ny.toFixed(4));
      }
    },
    [reducedMotion, lowPowerDevice]
  );

  // Spring-interpolated playhead & luminous HDR particle network
  useEffect(() => {
    let rafId = 0;
    const canvas = canvasRef.current;
    const ctx = canvas?.getContext('2d');

    const nodeCount = reducedMotion ? 16 : lowPowerDevice ? 22 : 44;
    const palette = ['#38BDF8', '#60A5FA', '#A78BFA', '#EC4899', '#FB7185', '#FB923C'];
    const nodes = Array.from({ length: nodeCount }, (_, idx) => ({
      x: Math.random(),
      y: Math.random(),
      vx: (Math.random() - 0.5) * 0.00042,
      vy: (Math.random() - 0.5) * 0.00042,
      r: 1.5 + (idx % 3) * 0.9,
      color: palette[idx % palette.length],
    }));

    const resizeCanvas = () => {
      if (!canvas) return;
      const dpr = Math.min(window.devicePixelRatio || 1, lowPowerDevice ? 1.25 : 2);
      canvas.width = Math.floor(window.innerWidth * dpr);
      canvas.height = Math.floor(window.innerHeight * dpr);
      if (ctx) {
        ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      }
    };

    resizeCanvas();
    window.addEventListener('resize', resizeCanvas);

    let lastScene = -1;
    let lastCommittedProgress = -1;

    const tick = () => {
      const target = targetRef.current;
      const factor = reducedMotion ? 1 : 0.12;
      smoothRef.current += (target - smoothRef.current) * factor;
      if (Math.abs(target - smoothRef.current) < 0.0005) {
        smoothRef.current = target;
      }

      const p = smoothRef.current;
      const scene = p < 0.34 ? 0 : p < 0.68 ? 1 : 2;

      if (Math.abs(p - lastCommittedProgress) > 0.0015) {
        lastCommittedProgress = p;
        setProgress(p);
      }

      if (scene !== lastScene) {
        lastScene = scene;
        onSceneChangeRef.current?.(scene, p);
      }

      // Skip canvas drawing when the hero stage is scrolled out of view
      if (canvas && ctx && visibleRef.current) {
        const w = window.innerWidth;
        const h = window.innerHeight;
        ctx.clearRect(0, 0, w, h);

        const maxDist = Math.min(w, h) * 0.18;
        const speedBoost = 1 + p * 0.9;

        for (let i = 0; i < nodes.length; i++) {
          const n = nodes[i];
          if (!reducedMotion) {
            n.x += n.vx * speedBoost;
            n.y += n.vy * speedBoost;
            if (n.x < 0 || n.x > 1) n.vx *= -1;
            if (n.y < 0 || n.y > 1) n.vy *= -1;
          }

          const px = n.x * w + mouseRef.current.x * 16;
          const py = n.y * h + mouseRef.current.y * 12;

          for (let j = i + 1; j < nodes.length; j++) {
            const m = nodes[j];
            const mx = m.x * w + mouseRef.current.x * 16;
            const my = m.y * h + mouseRef.current.y * 12;
            const dx = px - mx;
            const dy = py - my;
            const dist = Math.hypot(dx, dy);
            if (dist < maxDist) {
              const alpha = (1 - dist / maxDist) * 0.24;
              ctx.strokeStyle =
                i % 3 === 0
                  ? `rgba(56, 189, 248, ${alpha})`
                  : i % 3 === 1
                  ? `rgba(167, 139, 250, ${alpha})`
                  : `rgba(251, 113, 133, ${alpha * 0.85})`;
              ctx.lineWidth = 1;
              ctx.beginPath();
              ctx.moveTo(px, py);
              ctx.lineTo(mx, my);
              ctx.stroke();
            }
          }

          ctx.fillStyle = n.color;
          ctx.globalAlpha = 0.82;
          ctx.beginPath();
          ctx.arc(px, py, n.r, 0, Math.PI * 2);
          ctx.fill();
          ctx.globalAlpha = 1;
        }
      }

      rafId = window.requestAnimationFrame(tick);
    };

    rafId = window.requestAnimationFrame(tick);
    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener('resize', resizeCanvas);
    };
  }, [reducedMotion, lowPowerDevice]);

  const scrollToScene = (index: number) => {
    const el = spacerRef.current;
    if (!el) return;
    const maxScroll = Math.max(1, el.offsetHeight - window.innerHeight);
    const targets = [0, 0.48, 0.94];
    const destY = el.offsetTop + maxScroll * targets[Math.max(0, Math.min(2, index))];
    window.scrollTo({ top: destY, behavior: reducedMotion ? 'auto' : 'smooth' });
  };

  const activeScene = progress < 0.34 ? 0 : progress < 0.68 ? 1 : 2;

  // Dynamic HDR chromatic backdrop wash across scenes
  const gradeTint =
    progress < 0.5
      ? interpolateRgb([14, 38, 102], [68, 28, 128], progress * 2)
      : interpolateRgb([68, 28, 128], [136, 36, 98], (progress - 0.5) * 2);

  const compactStaticHero = reducedMotion || isMobile;

  // Scene opacities with smooth overlaps
  const s1Opacity = compactStaticHero ? 1 : clamp01(1 - (progress - 0.2) / 0.17);
  const s2Opacity = compactStaticHero ? 0 : clamp01((progress - 0.24) / 0.16) * clamp01(1 - (progress - 0.58) / 0.16);
  const s3Opacity = compactStaticHero ? 0 : clamp01((progress - 0.62) / 0.18);

  const chartProgress = clamp01((progress - 0.28) / 0.35);

  return (
    <section
      id="home"
      ref={spacerRef}
      onMouseMove={handleMouseMove}
      className="relative w-full"
      style={{ height: compactStaticHero ? 'auto' : '270vh' }}
      aria-label="TRENDVEX Hero Showcase"
    >
      {/* Layer 1–6: Sticky Full-Viewport Cinematic Stage over fixed continuous video */}
      <div
        className={`${compactStaticHero ? 'relative pt-24 pb-8 min-h-[100svh] flex items-center sm:py-28' : 'sticky top-0 h-screen'} w-full overflow-hidden`}
      >
        {/* LAYER 2: Colour Grading Layer */}
        <div
          className="absolute inset-0 pointer-events-none mix-blend-multiply opacity-55"
          style={{ backgroundColor: gradeTint }}
        />

        {/* LAYER 3: Dynamic HDR Ambient Gradient Lighting Layer */}
        <div
          className="absolute inset-0 pointer-events-none"
          style={{
            background: `
              radial-gradient(circle at ${lerp(18, 34, progress)}% ${lerp(24, 38, progress)}%, rgba(59, 130, 246, 0.34), transparent 48%),
              radial-gradient(circle at ${lerp(82, 65, progress)}% ${lerp(28, 72, progress)}%, rgba(236, 72, 153, 0.28), transparent 46%),
              radial-gradient(circle at ${lerp(48, 75, progress)}% ${lerp(82, 24, progress)}%, rgba(34, 211, 238, 0.26), transparent 46%),
              radial-gradient(circle at 86% 84%, rgba(251, 146, 60, 0.22), transparent 42%)
            `,
          }}
        />
        {/* Clean smooth HDR ambient glow — square grid boxes removed */}

        {/* LAYER 4: Animated Light-Particle Network Canvas */}
        <canvas ref={canvasRef} className="absolute inset-0 w-full h-full pointer-events-none" />

        {/* LAYER 5: Content & Typography Scenes */}
        <div className="relative z-10 h-full w-full max-w-[1440px] mx-auto px-5 sm:px-8 lg:px-12 xl:px-14 flex items-center">
          {/* SCENE 01 — HERO */}
          <div
            className="w-full"
            style={{
              opacity: s1Opacity,
              pointerEvents: s1Opacity > 0.2 ? 'auto' : 'none',
              transform: compactStaticHero
                ? 'none'
                : `translate3d(calc(var(--hero-mx, 0) * -6px), calc(${-progress * 70}px + var(--hero-my, 0) * -5px), 0) scale(${lerp(1, 0.95, clamp01(progress / 0.34))})`,
            }}
          >
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 sm:gap-10 items-center">
              <div className="lg:col-span-7 space-y-4 sm:space-y-6 text-center lg:text-left">
                <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full hdr-glass text-[11px] sm:text-xs font-medium text-cyan-200">
                  <span className="w-2 h-2 rounded-full bg-cyan-300 animate-pulse" />
                  <span>AI-Powered Social Media Intelligence</span>
                </div>

                <h1 className="text-[30px] sm:text-5xl lg:text-6xl xl:text-[64px] font-extrabold tracking-tight leading-[1.06] text-white drop-shadow-[0_6px_30px_rgba(15,23,42,0.55)]">
                  SEE THE TRENDS
                  <br />
                  BEFORE THEY
                  <br />
                  <span className="hdr-gradient-text">SHAPE TOMORROW</span>
                </h1>

                <p className="text-sm sm:text-lg text-slate-100/90 max-w-xl mx-auto lg:mx-0 leading-relaxed">
                  Understand your social performance, uncover valuable insights and make smarter decisions with TRENDVEX.
                </p>

                <div className="flex flex-wrap items-center justify-center lg:justify-start gap-2.5 sm:gap-3.5 pt-1 sm:pt-2">
                  <button
                    type="button"
                    onClick={() => (onAnalyseContent ? onAnalyseContent() : document.getElementById('analyse-workspace')?.scrollIntoView({ behavior: 'smooth' }))}
                    className="inline-flex items-center gap-2 px-4 py-2.5 sm:px-6 sm:py-3.5 rounded-xl bg-gradient-to-r from-cyan-500 via-blue-600 to-pink-500 hover:brightness-110 text-white text-xs sm:text-sm font-semibold tracking-wide shadow-[0_12px_32px_-8px_rgba(56,189,248,0.65)] transition-all cursor-pointer"
                  >
                    <Sparkles className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
                    <span>Analyse your Content</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => (onExploreServices ? onExploreServices() : document.getElementById('services')?.scrollIntoView({ behavior: 'smooth' }))}
                    className="inline-flex items-center gap-2 px-4 py-2.5 sm:px-6 sm:py-3.5 rounded-xl bg-gradient-to-r from-blue-600 via-violet-600 to-pink-500 hover:brightness-110 text-white text-xs sm:text-sm font-semibold tracking-wide shadow-[0_12px_32px_-8px_rgba(139,92,246,0.65)] transition-all cursor-pointer"
                  >
                    <span>Explore Our Services</span>
                    <ArrowRight className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => (onDiscoverTrendvex ? onDiscoverTrendvex() : document.getElementById('about')?.scrollIntoView({ behavior: 'smooth' }))}
                    className="inline-flex items-center gap-2 px-4 py-2.5 sm:px-6 sm:py-3.5 rounded-xl hdr-glass hover:bg-white/15 text-white text-xs sm:text-sm font-semibold transition-all cursor-pointer"
                  >
                    <Compass className="w-3.5 h-3.5 sm:w-4 sm:h-4 text-cyan-300" />
                    <span>Discover TRENDVEX</span>
                  </button>
                </div>
              </div>

              {/* Floating Connected Signal Network (YouTube ↔ TRENDVEX Signal Core ↔ X) */}
              <div className="lg:col-span-5 relative">
                <div className="relative h-[265px] sm:h-[380px] lg:h-[420px] w-full max-w-[330px] sm:max-w-[440px] lg:max-w-[460px] mx-auto">
                  {/* Multi-layer HDR Ambient Luminous Halo */}
                  <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-52 h-52 sm:w-80 sm:h-80 rounded-full bg-gradient-to-tr from-cyan-400/28 via-violet-500/28 to-pink-500/26 blur-3xl hdr-core-halo pointer-events-none" />
                  <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-36 h-36 sm:w-52 sm:h-52 rounded-full border border-cyan-300/25 pointer-events-none" />
                  <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-48 h-48 sm:w-72 sm:h-72 rounded-full border border-violet-300/15 border-dashed pointer-events-none" />

                  {/* Animated HDR SVG Signal Connectors linking YouTube ↔ Signal Core ↔ X */}
                  <svg
                    className="absolute inset-0 w-full h-full pointer-events-none z-[5]"
                    viewBox="0 0 460 420"
                    fill="none"
                    aria-hidden="true"
                  >
                    <defs>
                      <linearGradient id="ytToCoreGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                        <stop offset="0%" stopColor="#fb7185" />
                        <stop offset="50%" stopColor="#a855f7" />
                        <stop offset="100%" stopColor="#22d3ee" />
                      </linearGradient>
                      <linearGradient id="xToCoreGrad" x1="100%" y1="100%" x2="0%" y2="0%">
                        <stop offset="0%" stopColor="#38bdf8" />
                        <stop offset="55%" stopColor="#6366f1" />
                        <stop offset="100%" stopColor="#ec4899" />
                      </linearGradient>
                      <linearGradient id="syncArcGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                        <stop offset="0%" stopColor="#fb923c" stopOpacity="0.45" />
                        <stop offset="50%" stopColor="#c084fc" stopOpacity="0.3" />
                        <stop offset="100%" stopColor="#22d3ee" stopOpacity="0.45" />
                      </linearGradient>
                      <filter id="hdrBeamGlow" x="-40%" y="-40%" width="180%" height="180%">
                        <feGaussianBlur stdDeviation="4" result="blur" />
                        <feMerge>
                          <feMergeNode in="blur" />
                          <feMergeNode in="SourceGraphic" />
                        </feMerge>
                      </filter>
                    </defs>

                    {/* Subtle Cross-Platform Sync Arc */}
                    <path
                      id="crossSyncArc"
                      d="M 110 86 C 36 220, 120 385, 315 362"
                      stroke="url(#syncArcGrad)"
                      strokeWidth="1.25"
                      strokeDasharray="5 7"
                      className={reducedMotion ? '' : 'hdr-signal-dash'}
                    />

                    {/* Soft Glow Underlays */}
                    <path
                      d="M 148 82 C 205 110, 212 140, 224 166"
                      stroke="url(#ytToCoreGrad)"
                      strokeWidth="7"
                      strokeOpacity="0.24"
                      strokeLinecap="round"
                      filter="url(#hdrBeamGlow)"
                    />
                    <path
                      d="M 314 338 C 268 308, 250 282, 238 256"
                      stroke="url(#xToCoreGrad)"
                      strokeWidth="7"
                      strokeOpacity="0.24"
                      strokeLinecap="round"
                      filter="url(#hdrBeamGlow)"
                    />

                    {/* Primary Luminous Connectors */}
                    <path
                      id="ytSignalPath"
                      d="M 148 82 C 205 110, 212 140, 224 166"
                      stroke="url(#ytToCoreGrad)"
                      strokeWidth="2.5"
                      strokeLinecap="round"
                    />
                    <path
                      id="xSignalPath"
                      d="M 314 338 C 268 308, 250 282, 238 256"
                      stroke="url(#xToCoreGrad)"
                      strokeWidth="2.5"
                      strokeLinecap="round"
                    />

                    {/* Animated Flowing Signal Pulses */}
                    {!reducedMotion && (
                      <>
                        <circle r="4.5" fill="#fb7185" filter="url(#hdrBeamGlow)">
                          <animateMotion dur="2.2s" repeatCount="indefinite" path="M 148 82 C 205 110, 212 140, 224 166" />
                        </circle>
                        <circle r="3" fill="#22d3ee" filter="url(#hdrBeamGlow)">
                          <animateMotion dur="2.2s" begin="1.1s" repeatCount="indefinite" path="M 224 166 C 212 140, 205 110, 148 82" />
                        </circle>
                        <circle r="4.5" fill="#38bdf8" filter="url(#hdrBeamGlow)">
                          <animateMotion dur="2.4s" repeatCount="indefinite" path="M 314 338 C 268 308, 250 282, 238 256" />
                        </circle>
                        <circle r="3" fill="#ec4899" filter="url(#hdrBeamGlow)">
                          <animateMotion dur="2.4s" begin="1.2s" repeatCount="indefinite" path="M 238 256 C 250 282, 268 308, 314 338" />
                        </circle>
                      </>
                    )}

                    {/* Luminous Junction Nodes */}
                    <circle cx="148" cy="82" r="4.5" fill="#fb7185" filter="url(#hdrBeamGlow)" />
                    <circle cx="224" cy="166" r="4" fill="#22d3ee" filter="url(#hdrBeamGlow)" />
                    <circle cx="238" cy="256" r="4" fill="#c084fc" filter="url(#hdrBeamGlow)" />
                    <circle cx="314" cy="338" r="4.5" fill="#38bdf8" filter="url(#hdrBeamGlow)" />
                  </svg>

                  {/* Node 1: YouTube Analytics (interactive pearl-white HDR card) */}
                  <a
                    href="/youtube"
                    className="absolute top-1 left-0 sm:top-3 signin-pearl-card hdr-node-card rounded-xl sm:rounded-2xl px-2.5 py-2 sm:px-4 sm:py-3 flex items-center gap-2 sm:gap-3 z-20 group transform-gpu"
                    style={{ transform: 'translate3d(calc(var(--hero-mx, 0) * 7px), calc(var(--hero-my, 0) * 5px), 0)' }}
                    aria-label="Open YouTube Analytics"
                  >
                    <div className="w-7 h-7 sm:w-10 sm:h-10 rounded-lg sm:rounded-xl bg-gradient-to-br from-rose-500 to-orange-500 flex items-center justify-center text-white shadow-[0_6px_18px_-4px_rgba(244,63,94,0.65)] shrink-0">
                      <YouTubeIcon className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
                    </div>
                    <div className="whitespace-nowrap">
                      <div className="text-[11px] sm:text-xs font-bold text-[#14122B] flex items-center gap-1.5">
                        YouTube Analytics
                        <span className="w-1.5 h-1.5 rounded-full bg-emerald-500 shadow-[0_0_8px_#10b981]" />
                      </div>
                      <div className="text-[9.5px] sm:text-[11px] text-[#5B5675]">Views &amp; Channel Telemetry</div>
                    </div>
                  </a>

                  {/* Central Intelligence Core — connects YouTube & X and launches live analysis */}
                  <button
                    type="button"
                    onClick={() => (onAnalyseContent ? onAnalyseContent() : document.getElementById('analyse-workspace')?.scrollIntoView({ behavior: 'smooth' }))}
                    className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-24 h-24 sm:w-40 sm:h-40 rounded-2xl sm:rounded-3xl signin-pearl-card hdr-signal-core flex flex-col items-center justify-center gap-1 sm:gap-2 animate-floatSlow z-20 p-2.5 sm:p-4 cursor-pointer"
                    aria-label="Open TRENDVEX Signal Core Analysis Workspace"
                  >
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src="/images/trendvex-icon.png"
                      alt="TRENDVEX Signal Core"
                      className="w-9 sm:w-14 h-auto object-contain drop-shadow-[0_4px_16px_rgba(79,91,213,0.48)]"
                    />
                    <span className="text-[9px] sm:text-[11px] font-extrabold tracking-[0.16em] text-[#14122B] uppercase">
                      TREND<span className="ig-gradient-text">VEX</span>
                    </span>
                    <span className="inline-flex items-center gap-1 text-[8.5px] sm:text-[10px] text-[#5B5675] font-semibold -mt-0.5 sm:-mt-1">
                      <span className="w-1.5 h-1.5 rounded-full bg-cyan-500 animate-pulse" />
                      Signal Core
                    </span>
                  </button>

                  {/* Node 2: X Intelligence (interactive pearl-white HDR card) */}
                  <a
                    href="/x"
                    className="absolute bottom-1 right-0 sm:bottom-3 signin-pearl-card hdr-node-card rounded-xl sm:rounded-2xl px-2.5 py-2 sm:px-4 sm:py-3 flex items-center gap-2 sm:gap-3 z-20 group transform-gpu"
                    style={{ transform: 'translate3d(calc(var(--hero-mx, 0) * -7px), calc(var(--hero-my, 0) * -5px), 0)' }}
                    aria-label="Open X Intelligence"
                  >
                    <div className="w-7 h-7 sm:w-10 sm:h-10 rounded-lg sm:rounded-xl bg-gradient-to-br from-cyan-500 to-blue-600 flex items-center justify-center text-white shadow-[0_6px_18px_-4px_rgba(14,165,233,0.65)] shrink-0">
                      <XIcon className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
                    </div>
                    <div className="whitespace-nowrap">
                      <div className="text-[11px] sm:text-xs font-bold text-[#14122B] flex items-center gap-1.5">
                        X Intelligence
                        <span className="w-1.5 h-1.5 rounded-full bg-cyan-500 shadow-[0_0_8px_#06b6d4]" />
                      </div>
                      <div className="text-[9.5px] sm:text-[11px] text-[#5B5675]">Public Posts &amp; Engagement</div>
                    </div>
                  </a>
                </div>
              </div>
            </div>
          </div>

          {/* SCENE 02 — SIGNAL SYNTHESIS (scroll-driven transform) */}
          {!compactStaticHero && (
            <div
              className="absolute inset-x-5 sm:inset-x-8 lg:inset-x-12 xl:inset-x-14 max-w-[1440px] mx-auto"
              style={{
                opacity: s2Opacity,
                pointerEvents: s2Opacity > 0.25 ? 'auto' : 'none',
                transform: `translate3d(0, ${(1 - clamp01((progress - 0.24) / 0.2)) * 42}px, 0)`,
              }}
            >
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
                <div className="lg:col-span-6 space-y-4">
                  <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full hdr-glass text-xs font-medium text-pink-200">
                    <TrendingUp className="w-3.5 h-3.5 text-pink-300" />
                    <span>Signal Synthesis in Motion</span>
                  </div>
                  <h2 className="text-3xl sm:text-5xl font-bold text-white leading-tight">
                    DATA IS EVERYWHERE.
                    <br />
                    <span className="bg-gradient-to-r from-cyan-300 via-blue-400 to-fuchsia-400 bg-clip-text text-transparent">
                      CLARITY TAKES FOCUS.
                    </span>
                  </h2>
                  <p className="text-sm sm:text-base text-slate-100/90 leading-relaxed max-w-lg">
                    See how audience attention, engagement velocity, and content resonance connect across YouTube and X — without guesswork or vanity noise.
                  </p>
                </div>

                <div className="lg:col-span-6 hdr-glass rounded-2xl p-6 space-y-4 shadow-2xl">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-white">Illustrative Signal Synchronization</span>
                    <span className="px-2 py-0.5 rounded-full bg-amber-400/20 border border-amber-300/40 text-amber-200 text-[10px]">
                      Demo Visual
                    </span>
                  </div>
                  <div className="space-y-3">
                    {[
                      { label: 'YouTube Audience Retention Curve', pct: Math.round(chartProgress * 84), bar: 'from-cyan-400 to-blue-500' },
                      { label: 'X Conversation Velocity', pct: Math.round(chartProgress * 71), bar: 'from-violet-400 to-pink-500' },
                      { label: 'Content Topic Alignment', pct: Math.round(chartProgress * 92), bar: 'from-coral-400 via-rose-400 to-orange-400' },
                    ].map((row) => (
                      <div key={row.label} className="space-y-1.5">
                        <div className="flex justify-between text-xs text-slate-100">
                          <span>{row.label}</span>
                          <span className="font-mono text-cyan-200">{row.pct}%</span>
                        </div>
                        <div className="h-2 rounded-full bg-white/10 overflow-hidden">
                          <div
                            className={`h-full rounded-full bg-gradient-to-r ${row.bar}`}
                            style={{ width: `${row.pct}%`, backgroundImage: row.bar.includes('coral') ? 'linear-gradient(to right, #fb7185, #fb923c)' : undefined }}
                          />
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* SCENE 03 — TRANSITION TO INTELLIGENCE */}
          {!compactStaticHero && (
            <div
              className="absolute inset-x-5 sm:inset-x-8 max-w-4xl mx-auto text-center space-y-6"
              style={{
                opacity: s3Opacity,
                pointerEvents: s3Opacity > 0.25 ? 'auto' : 'none',
                transform: `translate3d(0, ${(1 - s3Opacity) * 32}px, 0)`,
              }}
            >
              <div className="inline-flex items-center gap-2 px-3.5 py-1 rounded-full hdr-glass text-xs text-orange-200">
                <Play className="w-3.5 h-3.5 text-orange-300" />
                <span>Actionable Growth Workflows</span>
              </div>
              <h2 className="text-3xl sm:text-6xl font-extrabold text-white tracking-tight leading-tight">
                ANALYSE. UNDERSTAND.
                <span className="block hdr-gradient-text">EVOLVE WITH CONFIDENCE.</span>
              </h2>
              <p className="text-sm sm:text-lg text-slate-100/90 max-w-2xl mx-auto">
                Continue below to explore TRENDVEX services, inspect live YouTube &amp; X analytics capabilities, and test our interactive intelligence workspace.
              </p>
            </div>
          )}
        </div>

        {/* LAYER 6: Interactive Scene Progress & Prev/Next Controls */}
        {!compactStaticHero && (
          <div className="absolute right-4 sm:right-7 top-1/2 -translate-y-1/2 z-30 flex flex-col items-center gap-2.5">
            <button
              type="button"
              onClick={() => scrollToScene(Math.max(0, activeScene - 1))}
              className="p-2 rounded-full hdr-glass text-white hover:bg-white/15 transition-colors cursor-pointer"
              aria-label="Previous scene"
            >
              <ChevronUp className="w-4 h-4" />
            </button>

            <div className="flex flex-col items-center gap-2 py-1.5">
              {[0, 1, 2].map((idx) => (
                <button
                  key={idx}
                  type="button"
                  onClick={() => scrollToScene(idx)}
                  aria-label={`Jump to scene ${idx + 1}`}
                  className={`rounded-full transition-all cursor-pointer ${
                    activeScene === idx
                      ? 'w-2.5 h-7 bg-gradient-to-b from-cyan-300 via-blue-400 to-pink-400 shadow-[0_0_12px_rgba(34,211,238,0.85)]'
                      : 'w-2 h-2 bg-white/35 hover:bg-white/65'
                  }`}
                />
              ))}
            </div>

            <button
              type="button"
              onClick={() => scrollToScene(Math.min(2, activeScene + 1))}
              className="p-2 rounded-full hdr-glass text-white hover:bg-white/15 transition-colors cursor-pointer"
              aria-label="Next scene"
            >
              <ChevronDown className="w-4 h-4" />
            </button>
          </div>
        )}

        {/* Scroll Cue */}
        {!compactStaticHero && (
          <div
            className="absolute bottom-6 left-1/2 -translate-x-1/2 z-20 flex flex-col items-center gap-1.5 text-[11px] font-medium text-white/85 pointer-events-none"
            style={{ opacity: clamp01(1 - progress * 4) }}
          >
            <span>Scroll to explore</span>
            <ChevronDown className="w-4 h-4 text-cyan-300 animate-bounce" />
          </div>
        )}
      </div>
    </section>
  );
}
