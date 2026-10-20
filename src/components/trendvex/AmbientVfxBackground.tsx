'use client';

import React, { useEffect, useState } from 'react';

export function AmbientVfxBackground() {
  const [mousePos, setMousePos] = useState({ x: 50, y: 30 });

  useEffect(() => {
    const handleMouseMove = (e: MouseEvent) => {
      // Calculate normalized percentage for smooth ambient tracking
      const x = Math.round((e.clientX / window.innerWidth) * 100);
      const y = Math.round((e.clientY / window.innerHeight) * 100);
      setMousePos({ x, y });
    };

    window.addEventListener('mousemove', handleMouseMove, { passive: true });
    return () => window.removeEventListener('mousemove', handleMouseMove);
  }, []);

  return (
    <div className="fixed inset-0 pointer-events-none -z-10 overflow-hidden select-none">
      {/* 1. Cyber Perspective Grid */}
      <div className="absolute inset-0 cyber-grid opacity-60" />

      {/* 2. Interactive Cursor Radial Spotlight */}
      <div
        className="absolute w-[600px] h-[600px] rounded-full blur-[140px] opacity-25 transition-transform duration-700 ease-out will-change-transform"
        style={{
          left: `${mousePos.x}%`,
          top: `${mousePos.y}%`,
          transform: 'translate(-50%, -50%)',
          background: 'radial-gradient(circle, rgba(239, 68, 68, 0.35) 0%, rgba(139, 92, 246, 0.25) 50%, rgba(66, 133, 244, 0.15) 100%)',
        }}
      />

      {/* 3. YouTube Vivid Crimson Aurora Orb (Top Left / Center) */}
      <div className="absolute top-[-10%] left-[10%] w-[550px] h-[450px] rounded-full bg-red-600/12 blur-[130px] animate-aurora-1 will-change-transform" />

      {/* 4. Instagram Neon Sunset Aurora Orb (Top Right) */}
      <div
        className="absolute top-[15%] right-[-5%] w-[600px] h-[500px] rounded-full blur-[150px] animate-aurora-2 will-change-transform"
        style={{
          background: 'linear-gradient(135deg, rgba(240, 148, 51, 0.12) 0%, rgba(225, 48, 108, 0.16) 50%, rgba(131, 58, 180, 0.14) 100%)',
        }}
      />

      {/* 5. Google Quad-Color Aurora Aura (Bottom Left / Center) */}
      <div
        className="absolute bottom-[-15%] left-[20%] w-[700px] h-[500px] rounded-full blur-[160px] animate-aurora-3 will-change-transform"
        style={{
          background: 'radial-gradient(ellipse at center, rgba(66, 133, 244, 0.12) 0%, rgba(52, 168, 83, 0.10) 45%, rgba(251, 188, 5, 0.08) 75%, transparent 100%)',
        }}
      />

      {/* 6. Subtle Cyber Scanline Texture */}
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_top,_var(--tw-gradient-stops))] from-transparent via-[#08080d]/50 to-[#08080d] pointer-events-none" />
    </div>
  );
}
