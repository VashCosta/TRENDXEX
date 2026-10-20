'use client';

import React from 'react';
import { Sparkles, TrendingUp, Radio, Flame, ArrowUpRight } from 'lucide-react';
import { YouTubeIcon, InstagramIcon, GoogleIcon, XIcon, InstagramGradientIcon } from './PlatformIcons';

interface TrendItem {
  id: string;
  platform: 'youtube' | 'instagram' | 'google' | 'x';
  tag: string;
  metric: string;
  velocity: string;
  format: string;
  presetUrl?: string;
}

const TRENDING_STREAMS: TrendItem[] = [
  {
    id: 't1',
    platform: 'youtube',
    tag: '#AIagents',
    metric: '482k views/day',
    velocity: '+480% / hr',
    format: 'Long-Form Architecture',
    presetUrl: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ'
  },
  {
    id: 't2',
    platform: 'instagram',
    tag: '#CyberAesthetic',
    metric: '1.4M Reels audio uses',
    velocity: '+320% viral surge',
    format: '9:16 Kinetic Reel',
    presetUrl: 'https://www.instagram.com/reel/REEL_ID_DEMO/'
  },
  {
    id: 't3',
    platform: 'google',
    tag: 'Gemini 2.5 Flash vs GPT-4o',
    metric: 'Breakout search query',
    velocity: '+1,250% spike',
    format: 'Search Algorithm Surge'
  },
  {
    id: 't4',
    platform: 'x',
    tag: '#BuildInPublic',
    metric: '68.4k posts / hr',
    velocity: '4.2x repost ratio',
    format: 'High-Authority Thread',
    presetUrl: 'https://x.com/techinsights/status/1789012345678901234'
  },
  {
    id: 't5',
    platform: 'youtube',
    tag: '#DevTips2026',
    metric: '88.6% completion rate',
    velocity: '+290% watch time',
    format: 'YouTube Shorts'
  },
  {
    id: 't6',
    platform: 'instagram',
    tag: '#GrowthHacks',
    metric: '18.2% bookmark/save rate',
    velocity: '+410% reach',
    format: '10-Slide Carousel'
  }
];

interface LiveTrendTickerProps {
  onSelectTrend?: (url: string) => void;
}

export function LiveTrendTicker({ onSelectTrend }: LiveTrendTickerProps) {
  // Double list for seamless infinite loop
  const marqueeList = [...TRENDING_STREAMS, ...TRENDING_STREAMS];

  const getPlatformIcon = (platform: TrendItem['platform']) => {
    switch (platform) {
      case 'youtube':
        return <YouTubeIcon className="w-3.5 h-3.5 text-red-500 shrink-0" />;
      case 'instagram':
        return <InstagramGradientIcon className="w-3.5 h-3.5 shrink-0" />;
      case 'google':
        return <GoogleIcon className="w-3.5 h-3.5 shrink-0" />;
      case 'x':
        return <XIcon className="w-3.5 h-3.5 text-sky-400 shrink-0" />;
    }
  };

  const getPlatformBadgeClass = (platform: TrendItem['platform']) => {
    switch (platform) {
      case 'youtube':
        return 'border-red-500/30 bg-red-950/40 text-red-300';
      case 'instagram':
        return 'border-pink-500/30 bg-pink-950/40 text-pink-300';
      case 'google':
        return 'border-blue-500/30 bg-blue-950/40 text-blue-300';
      case 'x':
        return 'border-sky-500/30 bg-sky-950/40 text-sky-300';
    }
  };

  return (
    <div className="w-full bg-[#0a0a10]/90 backdrop-blur-md border-y border-[#1c1c2a] py-2 overflow-hidden relative">
      {/* Edge gradient fade masks for cinematic effect */}
      <div className="absolute left-0 top-0 bottom-0 w-16 sm:w-28 bg-gradient-to-r from-[#08080d] to-transparent z-10 pointer-events-none" />
      <div className="absolute right-0 top-0 bottom-0 w-16 sm:w-28 bg-gradient-to-l from-[#08080d] to-transparent z-10 pointer-events-none" />

      <div className="flex items-center">
        {/* Live Pulse Beacon Header */}
        <div className="shrink-0 pl-4 sm:pl-8 pr-4 flex items-center gap-2 border-r border-zinc-800/80 z-20 bg-[#0a0a10]">
          <div className="relative flex items-center justify-center w-3 h-3">
            <span className="absolute w-3 h-3 rounded-full bg-emerald-500 animate-radar-ring opacity-75" />
            <span className="w-2 h-2 rounded-full bg-emerald-400 shadow-sm shadow-emerald-400" />
          </div>
          <div className="flex items-center gap-1.5">
            <span className="text-[11px] font-black tracking-widest uppercase text-white">
              LIVE TRENDS
            </span>
            <span className="hidden md:inline-flex px-1.5 py-0.5 rounded text-[9px] font-mono font-bold bg-zinc-800 text-zinc-400 border border-zinc-700">
              60s REFRESH
            </span>
          </div>

          {/* Soundwave Bars VFX */}
          <div className="hidden sm:flex items-center gap-0.5 h-4 px-1">
            <span className="w-0.5 bg-red-500 rounded-full animate-soundwave-1" />
            <span className="w-0.5 bg-pink-500 rounded-full animate-soundwave-2" />
            <span className="w-0.5 bg-amber-400 rounded-full animate-soundwave-3" />
            <span className="w-0.5 bg-blue-500 rounded-full animate-soundwave-4" />
            <span className="w-0.5 bg-emerald-400 rounded-full animate-soundwave-5" />
          </div>
        </div>

        {/* Marquee Track */}
        <div className="overflow-hidden flex-1">
          <div className="animate-marquee flex items-center gap-4 sm:gap-6">
            {marqueeList.map((item, idx) => (
              <div
                key={`${item.id}-${idx}`}
                onClick={() => item.presetUrl && onSelectTrend && onSelectTrend(item.presetUrl)}
                className={`flex items-center gap-2.5 px-3 py-1 rounded-xl border text-xs font-medium cursor-pointer transition-all hover:scale-105 select-none ${getPlatformBadgeClass(
                  item.platform
                )}`}
                title={item.presetUrl ? 'Click to inspect this trending sample' : undefined}
              >
                {getPlatformIcon(item.platform)}
                <span className="font-bold text-white tracking-tight">{item.tag}</span>
                <span className="text-zinc-400 text-[11px] hidden sm:inline">&bull; {item.metric}</span>
                <span className="px-1.5 py-0.5 rounded text-[10px] font-mono font-bold bg-black/40 text-emerald-400 border border-emerald-500/20 flex items-center gap-0.5">
                  <TrendingUp className="w-2.5 h-2.5" />
                  {item.velocity}
                </span>
                <span className="text-[10px] text-zinc-400 hidden lg:inline font-mono">
                  [{item.format}]
                </span>
                {item.presetUrl && (
                  <ArrowUpRight className="w-3 h-3 text-zinc-400 hover:text-white" />
                )}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
