'use client';

import React, { useEffect, useRef, useState, useCallback } from 'react';
import {
  Sparkles,
  Sun,
  ChevronDown,
  Activity,
  Sliders
} from 'lucide-react';

export type LuminescencePreset = 'ultra-hdr' | 'neural-prism' | 'solar-surge' | 'cyber-stealth';

interface PresetConfig {
  id: LuminescencePreset;
  name: string;
  badge: string;
  icon: string;
  primaryGlow: string;
  secondaryGlow: string;
  accentHex: string;
  glowSpread: number;
  particleColors: string[];
}

export const LUMINESCENCE_PRESETS: Record<LuminescencePreset, PresetConfig> = {
  'ultra-hdr': {
    id: 'ultra-hdr',
    name: 'Ultra HDR Luminescence',
    badge: 'LIVE HDR',
    icon: '⚡',
    primaryGlow: 'rgba(239, 68, 68, 0.4)',
    secondaryGlow: 'rgba(139, 92, 246, 0.35)',
    accentHex: '#ef4444',
    glowSpread: 28,
    particleColors: ['#ef4444', '#f43f5e', '#8b5cf6', '#60a5fa', '#ffffff']
  },
  'neural-prism': {
    id: 'neural-prism',
    name: 'Neural Prism AI',
    badge: 'PRISMATIC',
    icon: '🔮',
    primaryGlow: 'rgba(168, 85, 247, 0.45)',
    secondaryGlow: 'rgba(59, 130, 246, 0.4)',
    accentHex: '#a855f7',
    glowSpread: 30,
    particleColors: ['#a855f7', '#ec4899', '#3b82f6', '#06b6d4', '#e0e7ff']
  },
  'solar-surge': {
    id: 'solar-surge',
    name: 'Solar Surge (IG/YT)',
    badge: 'SOLAR VIP',
    icon: '🌅',
    primaryGlow: 'rgba(240, 148, 51, 0.48)',
    secondaryGlow: 'rgba(225, 48, 108, 0.42)',
    accentHex: '#f09433',
    glowSpread: 30,
    particleColors: ['#ff0000', '#f09433', '#e1306c', '#f59e0b', '#fffbeb']
  },
  'cyber-stealth': {
    id: 'cyber-stealth',
    name: 'Quantum Cyber Stealth',
    badge: 'ZERO GLOSS',
    icon: '🌌',
    primaryGlow: 'rgba(29, 161, 242, 0.3)',
    secondaryGlow: 'rgba(16, 185, 129, 0.25)',
    accentHex: '#00f2fe',
    glowSpread: 20,
    particleColors: ['#00f2fe', '#4facfe', '#10b981', '#38bdf8', '#e2e8f0']
  }
};

interface TouchShockwave {
  x: number;
  y: number;
  radius: number;
  maxRadius: number;
  alpha: number;
  color: string;
  speed: number;
}

interface SynapseNode {
  x: number;
  y: number;
  vx: number;
  vy: number;
  baseRadius: number;
  color: string;
  alpha: number;
  energy: number;
}

export function TouchAiLuminescenceEngine() {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [preset, setPreset] = useState<LuminescencePreset>('ultra-hdr');
  const [liveBrightness, setLiveBrightness] = useState<number>(100);
  const [touchRipplesEnabled, setTouchRipplesEnabled] = useState<boolean>(true);
  const [hudExpanded, setHudExpanded] = useState<boolean>(false);
  const [fps, setFps] = useState<number>(120);

  // Pointer state stored in ref — NO React re-renders or DOM style recalculations on move
  const pointerPos = useRef<{ x: number; y: number; active: boolean }>({
    x: -999,
    y: -999,
    active: false
  });

  const shockwaves = useRef<TouchShockwave[]>([]);
  const synapseNodes = useRef<SynapseNode[]>([]);
  const animFrameId = useRef<number | null>(null);
  const frameCount = useRef<number>(0);
  const lastFpsUpdate = useRef<number>(performance.now());

  // Apply CSS custom properties dynamically ONLY when preset or brightness changes
  const applyCssVariables = useCallback(
    (currentPreset: LuminescencePreset, brightness: number) => {
      if (typeof document === 'undefined') return;
      const root = document.documentElement;
      const cfg = LUMINESCENCE_PRESETS[currentPreset];
      const factor = brightness / 100;

      root.style.setProperty('--ai-brightness-scale', factor.toFixed(2));
      root.style.setProperty('--ai-primary-glow', cfg.primaryGlow);
      root.style.setProperty('--ai-secondary-glow', cfg.secondaryGlow);
      root.style.setProperty('--ai-accent-hex', cfg.accentHex);
      root.style.setProperty('--ai-glow-spread', `${Math.round(cfg.glowSpread * factor)}px`);
    },
    []
  );

  useEffect(() => {
    try {
      const savedPreset = localStorage.getItem('trendvex_luminescence_preset') as LuminescencePreset;
      if (savedPreset && LUMINESCENCE_PRESETS[savedPreset]) {
        setPreset(savedPreset);
      }
      const savedBrightness = localStorage.getItem('trendvex_live_brightness');
      if (savedBrightness) {
        setLiveBrightness(Number(savedBrightness));
      }
    } catch {}
  }, []);

  useEffect(() => {
    applyCssVariables(preset, liveBrightness);
    try {
      localStorage.setItem('trendvex_luminescence_preset', preset);
      localStorage.setItem('trendvex_live_brightness', liveBrightness.toString());
    } catch {}
  }, [preset, liveBrightness, applyCssVariables]);

  // Initialize a lightweight pool of 20 nodes (smooth, zero-lag performance)
  const initSynapseNodes = useCallback((width: number, height: number, cfg: PresetConfig) => {
    const count = 22;
    const nodes: SynapseNode[] = [];
    for (let i = 0; i < count; i++) {
      const color = cfg.particleColors[i % cfg.particleColors.length];
      nodes.push({
        x: Math.random() * width,
        y: Math.random() * height,
        vx: (Math.random() - 0.5) * 0.35,
        vy: (Math.random() - 0.5) * 0.35,
        baseRadius: 1.5 + Math.random() * 1.5,
        color,
        alpha: 0.25 + Math.random() * 0.35,
        energy: 0
      });
    }
    synapseNodes.current = nodes;
  }, []);

  // Trigger interactive shockwave at pointer/touch coordinate
  const triggerTouchShockwave = useCallback(
    (x: number, y: number) => {
      if (!touchRipplesEnabled) return;
      const cfg = LUMINESCENCE_PRESETS[preset];
      const color = cfg.particleColors[Math.floor(Math.random() * cfg.particleColors.length)];

      shockwaves.current.push({
        x,
        y,
        radius: 4,
        maxRadius: Math.min(window.innerWidth * 0.35, 220),
        alpha: 0.75 * (liveBrightness / 100),
        color,
        speed: 6
      });

      // Excite nearby synapse nodes
      const nodes = synapseNodes.current;
      for (let i = 0; i < nodes.length; i++) {
        const node = nodes[i];
        const dx = node.x - x;
        const dy = node.y - y;
        const dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < 180) {
          node.energy = Math.min(node.energy + (1 - dist / 180) * 1.2, 2);
        }
      }
    },
    [touchRipplesEnabled, preset, liveBrightness]
  );

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d', { alpha: true });
    if (!ctx) return;

    let width = (canvas.width = window.innerWidth);
    let height = (canvas.height = window.innerHeight);
    const cfg = LUMINESCENCE_PRESETS[preset];
    initSynapseNodes(width, height, cfg);

    const handleResize = () => {
      if (!canvas) return;
      width = canvas.width = window.innerWidth;
      height = canvas.height = window.innerHeight;
      initSynapseNodes(width, height, LUMINESCENCE_PRESETS[preset]);
    };

    window.addEventListener('resize', handleResize, { passive: true });

    // Pointer events with NO style.setProperty overhead
    const handlePointerMove = (e: PointerEvent) => {
      pointerPos.current.x = e.clientX;
      pointerPos.current.y = e.clientY;
      pointerPos.current.active = true;
    };

    const handlePointerDown = (e: PointerEvent) => {
      pointerPos.current.x = e.clientX;
      pointerPos.current.y = e.clientY;
      pointerPos.current.active = true;
      triggerTouchShockwave(e.clientX, e.clientY);
    };

    const handlePointerUp = () => {
      pointerPos.current.active = false;
    };

    // Mobile / Tablet touches
    const handleTouchStart = (e: TouchEvent) => {
      if (e.touches.length > 0) {
        const t = e.touches[0];
        pointerPos.current.x = t.clientX;
        pointerPos.current.y = t.clientY;
        pointerPos.current.active = true;
        triggerTouchShockwave(t.clientX, t.clientY);
      }
    };

    const handleTouchMove = (e: TouchEvent) => {
      if (e.touches.length > 0) {
        const t = e.touches[0];
        pointerPos.current.x = t.clientX;
        pointerPos.current.y = t.clientY;
        pointerPos.current.active = true;
      }
    };

    const handleTouchEnd = () => {
      pointerPos.current.active = false;
    };

    window.addEventListener('pointermove', handlePointerMove, { passive: true });
    window.addEventListener('pointerdown', handlePointerDown, { passive: true });
    window.addEventListener('pointerup', handlePointerUp, { passive: true });
    window.addEventListener('touchstart', handleTouchStart, { passive: true });
    window.addEventListener('touchmove', handleTouchMove, { passive: true });
    window.addEventListener('touchend', handleTouchEnd, { passive: true });

    // Ultra-Fast Zero-Lag Render Loop (NO shadowBlur, NO document-wide CSS thrashing)
    const render = (time: number) => {
      // FPS calculation throttled to every 2 seconds to avoid React re-renders
      frameCount.current++;
      if (time - lastFpsUpdate.current >= 2000) {
        const calculatedFps = Math.round((frameCount.current * 1000) / (time - lastFpsUpdate.current));
        setFps(calculatedFps);
        frameCount.current = 0;
        lastFpsUpdate.current = time;
      }

      ctx.clearRect(0, 0, width, height);

      const bFactor = liveBrightness / 100;
      const px = pointerPos.current.x;
      const py = pointerPos.current.y;
      const pActive = pointerPos.current.active;

      // 1. Render Interactive Shockwaves (Pure geometric strokes, 0ms overhead)
      const swList = shockwaves.current;
      for (let i = swList.length - 1; i >= 0; i--) {
        const sw = swList[i];
        sw.radius += sw.speed;
        sw.alpha *= 0.93;

        if (sw.radius >= sw.maxRadius || sw.alpha <= 0.02) {
          swList.splice(i, 1);
          continue;
        }

        ctx.beginPath();
        ctx.arc(sw.x, sw.y, sw.radius, 0, Math.PI * 2);
        ctx.strokeStyle = sw.color;
        ctx.lineWidth = Math.max(1, 2.5 * (1 - sw.radius / sw.maxRadius));
        ctx.globalAlpha = sw.alpha * bFactor;
        ctx.stroke();
      }

      // 2. Draw Synapse Nodes & Connections
      const nodes = synapseNodes.current;
      for (let i = 0; i < nodes.length; i++) {
        const node = nodes[i];

        node.x += node.vx;
        node.y += node.vy;

        if (node.x < 0 || node.x > width) node.vx *= -1;
        if (node.y < 0 || node.y > height) node.vy *= -1;

        if (node.energy > 0) {
          node.energy *= 0.95;
        }

        // Pointer magnetic attraction & synaptic thread
        if (pActive && px > 0 && py > 0) {
          const dx = px - node.x;
          const dy = py - node.y;
          const dist = Math.sqrt(dx * dx + dy * dy);
          if (dist < 200 && dist > 10) {
            const pull = ((200 - dist) / 200) * 0.12;
            node.x += (dx / dist) * pull * 3;
            node.y += (dy / dist) * pull * 3;

            // Simple fast line to pointer
            ctx.beginPath();
            ctx.moveTo(node.x, node.y);
            ctx.lineTo(px, py);
            ctx.strokeStyle = node.color;
            ctx.lineWidth = (1 - dist / 200) * 1.5;
            ctx.globalAlpha = (1 - dist / 200) * 0.35 * bFactor;
            ctx.stroke();
          }
        }

        // Inter-node connections (limited to nearest neighbors)
        for (let j = i + 1; j < nodes.length; j++) {
          const n2 = nodes[j];
          const ndx = node.x - n2.x;
          const ndy = node.y - n2.y;
          const nDist = Math.sqrt(ndx * ndx + ndy * ndy);

          if (nDist < 120) {
            ctx.beginPath();
            ctx.moveTo(node.x, node.y);
            ctx.lineTo(n2.x, n2.y);
            ctx.strokeStyle = node.color;
            ctx.lineWidth = (1 - nDist / 120) * 0.8;
            ctx.globalAlpha = (1 - nDist / 120) * 0.18 * bFactor;
            ctx.stroke();
          }
        }

        // Fast node drawing: Outer soft aura + inner bright point (NO shadowBlur!)
        const r = node.baseRadius + node.energy * 2;
        
        // Outer glow
        ctx.beginPath();
        ctx.arc(node.x, node.y, r * 2.2, 0, Math.PI * 2);
        ctx.fillStyle = node.color;
        ctx.globalAlpha = 0.12 * bFactor;
        ctx.fill();

        // Inner solid core
        ctx.beginPath();
        ctx.arc(node.x, node.y, r, 0, Math.PI * 2);
        ctx.fillStyle = node.color;
        ctx.globalAlpha = Math.min(0.85, node.alpha * bFactor);
        ctx.fill();
      }

      // 3. Pointer Core Glow (simple 2-circle draw, 0ms cost)
      if (pActive && px > 0 && py > 0) {
        ctx.beginPath();
        ctx.arc(px, py, 24 * bFactor, 0, Math.PI * 2);
        ctx.fillStyle = cfg.accentHex;
        ctx.globalAlpha = 0.15;
        ctx.fill();

        ctx.beginPath();
        ctx.arc(px, py, 3, 0, Math.PI * 2);
        ctx.fillStyle = '#ffffff';
        ctx.globalAlpha = 0.9;
        ctx.fill();
      }

      ctx.globalAlpha = 1;
      animFrameId.current = requestAnimationFrame(render);
    };

    animFrameId.current = requestAnimationFrame(render);

    return () => {
      window.removeEventListener('resize', handleResize);
      window.removeEventListener('pointermove', handlePointerMove);
      window.removeEventListener('pointerdown', handlePointerDown);
      window.removeEventListener('pointerup', handlePointerUp);
      window.removeEventListener('touchstart', handleTouchStart);
      window.removeEventListener('touchmove', handleTouchMove);
      window.removeEventListener('touchend', handleTouchEnd);
      if (animFrameId.current) {
        cancelAnimationFrame(animFrameId.current);
      }
    };
  }, [preset, liveBrightness, initSynapseNodes, triggerTouchShockwave]);

  return (
    <>
      {/* High-Performance Canvas Overlay without heavy CSS filters */}
      <canvas
        ref={canvasRef}
        className="fixed inset-0 pointer-events-none z-20 select-none overflow-hidden"
      />

      {/* Floating Modern AI Luminescence Controller */}
      <aside
        aria-label="Neural Luminescence Controller"
        className="fixed bottom-5 right-5 z-40 select-none font-sans"
      >
        {hudExpanded ? (
          <div className="w-80 p-4 rounded-3xl bg-[#0b0b14]/95 backdrop-blur-xl border border-white/15 shadow-2xl shadow-black/90 ring-1 ring-white/10 animate-popup-spring">
            {/* Header */}
            <div className="flex items-center justify-between pb-3 border-b border-zinc-800/80">
              <div className="flex items-center gap-2">
                <div className="p-1.5 rounded-xl bg-gradient-to-tr from-red-600 via-pink-600 to-violet-600 text-white shadow-md">
                  <Sparkles className="w-3.5 h-3.5" />
                </div>
                <div>
                  <div className="text-xs font-extrabold tracking-wide text-white flex items-center gap-1.5">
                    <span>NEURAL TOUCH AI</span>
                    <span className="px-1.5 py-0.2 rounded text-[9px] font-mono bg-red-950/80 border border-red-500/40 text-red-400 font-bold">
                      SMOOTH
                    </span>
                  </div>
                  <p className="text-[10px] text-zinc-400">Zero-Lag Luminescence Engine</p>
                </div>
              </div>

              <button
                type="button"
                onClick={() => setHudExpanded(false)}
                className="p-1.5 rounded-lg bg-zinc-900 hover:bg-zinc-800 text-zinc-400 hover:text-white transition-colors cursor-pointer"
                title="Minimize HUD"
              >
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            </div>

            {/* Performance Stats */}
            <div className="grid grid-cols-2 gap-2 my-3 p-2 rounded-2xl bg-zinc-950/70 border border-zinc-800/60 text-center font-mono text-[10px]">
              <div className="flex flex-col">
                <span className="text-zinc-500 text-[9px]">ENGINE HZ</span>
                <span className="text-emerald-400 font-bold">{fps} FPS</span>
              </div>
              <div className="flex flex-col border-l border-zinc-800/60">
                <span className="text-zinc-500 text-[9px]">LUMEN</span>
                <span className="text-amber-400 font-bold">{liveBrightness}%</span>
              </div>
            </div>

            {/* Preset Selector */}
            <div className="space-y-1.5 mb-3">
              <label className="text-[10px] font-bold text-zinc-400 uppercase tracking-wider flex items-center justify-between">
                <span>Luminescence Spectrum</span>
              </label>
              <div className="grid grid-cols-2 gap-1.5">
                {(Object.keys(LUMINESCENCE_PRESETS) as LuminescencePreset[]).map((key) => {
                  const item = LUMINESCENCE_PRESETS[key];
                  const isSelected = preset === key;
                  return (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setPreset(key)}
                      className={`p-2 rounded-xl border text-left transition-all duration-150 cursor-pointer flex items-center gap-2 ${
                        isSelected
                          ? 'bg-zinc-800/90 border-white/30 shadow-md text-white ring-1 ring-white/20'
                          : 'bg-zinc-900/60 border-zinc-800/80 text-zinc-400 hover:text-zinc-200'
                      }`}
                    >
                      <span className="text-sm">{item.icon}</span>
                      <div className="min-w-0">
                        <div className="text-[11px] font-bold truncate leading-tight">{item.name}</div>
                        <div className="text-[9px] text-zinc-500 font-mono leading-none mt-0.5">{item.badge}</div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Live Brightness Slider */}
            <div className="space-y-1.5 mb-3 p-2.5 rounded-2xl bg-zinc-950/60 border border-zinc-800/60">
              <div className="flex items-center justify-between text-[11px] font-medium text-zinc-300">
                <span className="flex items-center gap-1.5">
                  <Sun className="w-3.5 h-3.5 text-amber-400" />
                  <span>Live Brightness Booster</span>
                </span>
                <span className="font-mono font-bold text-amber-400">{liveBrightness}%</span>
              </div>
              <input
                type="range"
                min="60"
                max="140"
                step="5"
                value={liveBrightness}
                onChange={(e) => setLiveBrightness(Number(e.target.value))}
                className="w-full accent-red-500 h-1.5 bg-zinc-800 rounded-lg cursor-pointer"
              />
            </div>

            {/* Touch Shockwaves Switch */}
            <div className="flex items-center justify-between px-2.5 py-2 rounded-xl bg-zinc-900/70 border border-zinc-800/60 text-xs">
              <span className="text-zinc-300 flex items-center gap-1.5 text-[11px]">
                <Activity className="w-3.5 h-3.5 text-red-400" />
                <span>Synaptic Touch Ripples</span>
              </span>
              <button
                type="button"
                onClick={() => setTouchRipplesEnabled(!touchRipplesEnabled)}
                className={`w-9 h-5 rounded-full p-0.5 transition-colors cursor-pointer flex items-center ${
                  touchRipplesEnabled ? 'bg-red-600 justify-end' : 'bg-zinc-800 justify-start'
                }`}
              >
                <span className="w-4 h-4 rounded-full bg-white shadow-sm" />
              </button>
            </div>
          </div>
        ) : (
          /* Minimized Glowing Pill Button */
          <button
            type="button"
            onClick={() => setHudExpanded(true)}
            className="group flex items-center gap-2.5 px-3.5 py-2 rounded-full bg-[#0b0b14]/90 backdrop-blur-xl border border-white/20 hover:border-red-500/60 text-white shadow-xl hover:scale-105 active:scale-95 transition-all duration-150 cursor-pointer"
          >
            <div className="relative flex items-center justify-center">
              <span className="w-2 h-2 rounded-full bg-red-500 animate-ping absolute opacity-75" />
              <span className="w-2 h-2 rounded-full bg-red-400" />
            </div>

            <div className="flex items-center gap-1.5 text-xs font-bold tracking-wide">
              <span>{LUMINESCENCE_PRESETS[preset].icon}</span>
              <span className="hidden sm:inline">AI LUMEN</span>
              <span className="text-[10px] font-mono text-zinc-400 font-semibold px-1 rounded bg-zinc-800">
                {liveBrightness}%
              </span>
            </div>

            <Sliders className="w-3.5 h-3.5 text-zinc-400 group-hover:text-white transition-colors" />
          </button>
        )}
      </aside>
    </>
  );
}
