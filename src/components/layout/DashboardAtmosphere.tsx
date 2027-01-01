'use client';

import React, { useEffect, useRef, useState } from 'react';

const BG_VIDEO_SRC = '/videos/global-network.mp4';

const TYPING_KEYWORDS = [
  'YouTube & X Results',
  'Content Writing',
  'Content Calendar',
  'Reports',
  'Account',
];

export function TypingKeywordOverlay() {
  const [idx, setIdx] = useState(0);
  const [sub, setSub] = useState(0);
  const [deleting, setDeleting] = useState(false);
  const [reduced, setReduced] = useState(false);

  useEffect(() => {
    const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
    setReduced(mq.matches);
    const listener = (e: MediaQueryListEvent) => setReduced(e.matches);
    mq.addEventListener('change', listener);
    return () => mq.removeEventListener('change', listener);
  }, []);

  useEffect(() => {
    if (reduced) return;
    const word = TYPING_KEYWORDS[idx];
    const delay = deleting ? 42 : sub === word.length ? 1500 : 75;
    const timer = window.setTimeout(() => {
      if (!deleting && sub < word.length) {
        setSub((s) => s + 1);
      } else if (!deleting && sub === word.length) {
        setDeleting(true);
      } else if (deleting && sub > 0) {
        setSub((s) => s - 1);
      } else {
        setDeleting(false);
        setIdx((i) => (i + 1) % TYPING_KEYWORDS.length);
      }
    }, delay);
    return () => window.clearTimeout(timer);
  }, [idx, sub, deleting, reduced]);

  const text = reduced ? TYPING_KEYWORDS[0] : TYPING_KEYWORDS[idx].slice(0, sub);

  return (
    <div className="dash-rainbow-bar flex flex-wrap items-center justify-between gap-3 px-4 py-2.5 rounded-2xl">
      <div className="flex items-center gap-2.5 min-w-0">
        <span className="w-2.5 h-2.5 rounded-full bg-gradient-to-tr from-cyan-400 via-pink-500 to-amber-400 shadow-[0_0_12px_rgba(236,72,153,0.55)] animate-pulse shrink-0" />
        <span className="text-[11px] uppercase tracking-[0.16em] text-slate-500 font-semibold shrink-0">
          Workspace
        </span>
        <span className="dash-rainbow-text text-sm sm:text-base font-extrabold tracking-[-0.02em] truncate">
          {text}
          {!reduced && <span className="iso-caret" aria-hidden="true" />}
        </span>
      </div>
      <span className="hidden sm:inline-flex items-center gap-1.5 text-[11px] font-semibold text-indigo-600">
        TRENDVEX Live Results
      </span>
    </div>
  );
}

export function DashboardAtmosphere() {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const spotRef = useRef<HTMLDivElement | null>(null);
  const rippleRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const v = videoRef.current;
    if (!v) return;
    v.muted = true;
    v.play().catch(() => {});
  }, []);

  // Smooth 60fps spring-interpolated rainbow prism spotlight
  useEffect(() => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    let targetX = window.innerWidth * 0.55;
    let targetY = window.innerHeight * 0.35;
    let curX = targetX;
    let curY = targetY;
    let raf = 0;

    const tick = () => {
      curX += (targetX - curX) * 0.14;
      curY += (targetY - curY) * 0.14;
      if (spotRef.current) {
        spotRef.current.style.transform = `translate3d(${curX - 280}px, ${curY - 280}px, 0)`;
      }
      if (Math.abs(targetX - curX) > 0.4 || Math.abs(targetY - curY) > 0.4) {
        raf = requestAnimationFrame(tick);
      } else {
        raf = 0;
      }
    };

    const kick = () => {
      if (!raf) raf = requestAnimationFrame(tick);
    };

    const onMove = (e: PointerEvent) => {
      targetX = e.clientX;
      targetY = e.clientY;
      kick();
    };

    const onDown = (e: PointerEvent) => {
      targetX = e.clientX;
      targetY = e.clientY;
      kick();
      if (rippleRef.current) {
        rippleRef.current.style.left = `${e.clientX}px`;
        rippleRef.current.style.top = `${e.clientY}px`;
        rippleRef.current.classList.remove('is-pulsing');
        void rippleRef.current.offsetWidth;
        rippleRef.current.classList.add('is-pulsing');
      }
    };

    window.addEventListener('pointermove', onMove, { passive: true });
    window.addEventListener('pointerdown', onDown, { passive: true });
    kick();

    return () => {
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerdown', onDown);
      if (raf) cancelAnimationFrame(raf);
    };
  }, []);

  return (
    <div className="pointer-events-none fixed inset-0 overflow-hidden z-0 select-none bg-[#f2f4f9] transform-gpu" aria-hidden="true">
      <video
        ref={videoRef}
        src={BG_VIDEO_SRC}
        autoPlay
        muted
        loop
        playsInline
        disablePictureInPicture
        preload="metadata"
        className="absolute inset-0 w-full h-full object-cover object-center opacity-[0.06] saturate-125 contrast-105 transform-gpu"
      />

      {/* Crisp, low-glare HDR pearl gradient */}
      <div
        className="absolute inset-0"
        style={{
          background:
            'linear-gradient(135deg, rgba(244,246,251,0.92) 0%, rgba(238,244,252,0.88) 38%, rgba(246,240,250,0.88) 70%, rgba(248,245,242,0.90) 100%)',
        }}
      />

      {/* Zero-blur GPU radial HDR rainbow aura (60–120fps silky smooth, vibrant frame around crisp cards) */}
      <div
        className="absolute -top-32 -left-24 w-[620px] h-[620px] rounded-full ws-motion-orb-a transform-gpu"
        style={{ background: 'radial-gradient(circle, rgba(14,165,233,0.28) 0%, rgba(14,165,233,0) 68%)' }}
      />
      <div
        className="absolute -top-24 right-[2%] w-[580px] h-[580px] rounded-full ws-motion-orb-b transform-gpu"
        style={{ background: 'radial-gradient(circle, rgba(236,72,153,0.26) 0%, rgba(236,72,153,0) 68%)' }}
      />
      <div
        className="absolute top-[30%] left-[20%] w-[620px] h-[620px] rounded-full ws-motion-orb-a transform-gpu"
        style={{ background: 'radial-gradient(circle, rgba(139,92,246,0.24) 0%, rgba(139,92,246,0) 68%)' }}
      />
      <div
        className="absolute -bottom-28 right-[8%] w-[600px] h-[600px] rounded-full ws-motion-orb-b transform-gpu"
        style={{ background: 'radial-gradient(circle, rgba(251,146,60,0.28) 0%, rgba(251,146,60,0) 68%)' }}
      />
      <div
        className="absolute bottom-[4%] -left-20 w-[540px] h-[540px] rounded-full ws-motion-orb-a transform-gpu"
        style={{ background: 'radial-gradient(circle, rgba(16,185,129,0.24) 0%, rgba(16,185,129,0) 68%)' }}
      />

      {/* 60fps Rainbow Pointer Spotlight */}
      <div ref={spotRef} className="iso-touch-spotlight" />

      {/* Tactile Rainbow Touch/Click Ripple */}
      <div ref={rippleRef} className="iso-touch-ripple" />
    </div>
  );
}
