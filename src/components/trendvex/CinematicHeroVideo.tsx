'use client';

import React, { useState, useRef, useEffect } from 'react';
import {
  Volume2,
  VolumeX,
  Play,
  Pause,
  Film,
  Sparkles,
  Maximize2,
  Minimize2,
  Layers,
  Globe,
  Cpu,
  MonitorPlay
} from 'lucide-react';

export interface VideoTrack {
  id: string;
  name: string;
  badge: string;
  src: string;
  description: string;
  category: 'global' | 'cyber' | 'portfolio';
}

export const VIDEO_TRACKS: VideoTrack[] = [
  {
    id: 'global-network',
    name: 'Global Intelligence Grid',
    badge: '1080p HD',
    src: '/videos/global-network.mp4',
    description: 'Real-time global social media connections, satellite nodes & traffic matrix',
    category: 'global'
  },
  {
    id: 'cyber-matrix',
    name: 'Neural Data Stream',
    badge: '4K RENDER',
    src: '/videos/cyber-matrix.mp4',
    description: 'High-velocity algorithm data stream & cybernetic visual computing',
    category: 'cyber'
  },
  {
    id: 'portfolio-bg',
    name: 'Creator Studio Cinematic',
    badge: 'ORIGINAL',
    src: '/videos/portfolio-bg.mp4',
    description: 'Cinematic creator portfolio showcase with golden chromatic grading',
    category: 'portfolio'
  }
];

export function CinematicHeroVideo() {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const [selectedTrack, setSelectedTrack] = useState<VideoTrack>(VIDEO_TRACKS[0]);
  const [isMuted, setIsMuted] = useState(true);
  const [isPlaying, setIsPlaying] = useState(true);
  const [dimmerLevel, setDimmerLevel] = useState<'high' | 'medium' | 'cinematic'>('medium');
  const [theaterMode, setTheaterMode] = useState(false);

  useEffect(() => {
    if (videoRef.current) {
      videoRef.current.muted = isMuted;
      videoRef.current.play().catch(() => {
        if (videoRef.current) {
          videoRef.current.muted = true;
          setIsMuted(true);
          videoRef.current.play().catch(() => {});
        }
      });
    }
  }, [selectedTrack]);

  const toggleMute = () => {
    if (!videoRef.current) return;
    const newMuted = !isMuted;
    videoRef.current.muted = newMuted;
    setIsMuted(newMuted);
    if (!newMuted && videoRef.current.paused) {
      videoRef.current.play();
      setIsPlaying(true);
    }
  };

  const togglePlay = () => {
    if (!videoRef.current) return;
    if (isPlaying) {
      videoRef.current.pause();
      setIsPlaying(false);
    } else {
      videoRef.current.play();
      setIsPlaying(true);
    }
  };

  const handleTrackChange = (track: VideoTrack) => {
    setSelectedTrack(track);
  };

  // Grading overlay opacity based on dimmer level
  const getOverlayOpacityClass = () => {
    switch (dimmerLevel) {
      case 'cinematic':
        return 'opacity-50'; // Brightest video visibility
      case 'medium':
        return 'opacity-70'; // Balanced visibility
      case 'high':
      default:
        return 'opacity-85'; // High contrast for optimal text legibility
    }
  };

  return (
    <>
      {/* 1. Full-Screen Edge-to-Edge Cinematic Video Stage (100vw, 100vh) */}
      <div className="fixed inset-0 w-screen h-screen -z-10 overflow-hidden pointer-events-none select-none">
        <video
          ref={videoRef}
          key={selectedTrack.id}
          className="w-full h-full object-cover object-center"
          src={selectedTrack.src}
          autoPlay
          muted={isMuted}
          loop
          playsInline
          disablePictureInPicture
          preload="auto"
        />

        {/* Dark Cinematic Grading Overlay Layer */}
        <div
          className={`absolute inset-0 bg-[#08080d] transition-opacity duration-700 pointer-events-none ${getOverlayOpacityClass()}`}
        />

        {/* Deep Vignette (edges bleed seamlessly into dark canvas) */}
        <div
          className="absolute inset-0 pointer-events-none"
          style={{
            boxShadow: 'inset 0 0 180px 80px rgba(8, 8, 13, 0.95)'
          }}
        />

        {/* High-Tech Scanline Grid */}
        <div className="video-scanlines" />

        {/* Ambient Social Media Spectral Sheen */}
        <div
          className="absolute inset-0 pointer-events-none opacity-20 mix-blend-screen"
          style={{
            background:
              selectedTrack.category === 'global'
                ? 'radial-gradient(circle at 50% 30%, rgba(66, 133, 244, 0.35) 0%, rgba(239, 68, 68, 0.2) 60%, transparent 90%)'
                : selectedTrack.category === 'cyber'
                ? 'radial-gradient(circle at 50% 30%, rgba(240, 148, 51, 0.3) 0%, rgba(225, 48, 108, 0.25) 60%, transparent 90%)'
                : 'radial-gradient(circle at 50% 30%, rgba(234, 179, 8, 0.25) 0%, rgba(239, 68, 68, 0.2) 60%, transparent 90%)'
          }}
        />
      </div>

      {/* 2. Interactive Video Controller Dock (Floating Clean Enterprise Bar) */}
      <div className="relative z-20 flex items-center justify-center w-full max-w-4xl mx-auto pt-1 pb-1">
        <div className="inline-flex flex-wrap items-center gap-1.5 p-1.5 rounded-2xl bg-[#0c0c14]/85 backdrop-blur-xl border border-zinc-800/80 shadow-2xl shadow-black/80 text-xs">
          {/* Active Status Beacon */}
          <div className="flex items-center gap-2 pl-2 pr-1.5 py-1">
            <span className="relative flex h-2 w-2">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-red-400 opacity-75" />
              <span className="relative inline-flex rounded-full h-2 w-2 bg-red-500" />
            </span>
            <span className="text-zinc-400 font-medium text-[11px] hidden sm:inline">Cinema Engine:</span>
          </div>

          {/* Video Track Switchers */}
          <div className="flex items-center gap-1">
            {VIDEO_TRACKS.map((track) => {
              const active = selectedTrack.id === track.id;
              return (
                <button
                  key={track.id}
                  type="button"
                  onClick={() => handleTrackChange(track)}
                  className={`flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-[11px] font-semibold transition-all cursor-pointer ${
                    active
                      ? 'bg-gradient-to-r from-red-600 via-rose-600 to-red-500 text-white shadow-md shadow-red-950/40 border border-red-500/40'
                      : 'bg-zinc-900/70 hover:bg-zinc-800 text-zinc-400 hover:text-white border border-transparent'
                  }`}
                  title={track.description}
                >
                  {track.category === 'global' ? (
                    <Globe className="w-3 h-3" />
                  ) : track.category === 'cyber' ? (
                    <Cpu className="w-3 h-3" />
                  ) : (
                    <Film className="w-3 h-3" />
                  )}
                  <span>{track.name}</span>
                </button>
              );
            })}
          </div>

          <div className="w-[1px] h-4 bg-zinc-800 mx-1 hidden sm:block" />

          {/* Play/Pause Button */}
          <button
            type="button"
            onClick={togglePlay}
            className="p-1.5 rounded-lg bg-zinc-900/80 hover:bg-zinc-800 text-zinc-300 hover:text-white transition-colors cursor-pointer"
            title={isPlaying ? 'Pause Background Video' : 'Play Background Video'}
            aria-label={isPlaying ? 'Pause' : 'Play'}
          >
            {isPlaying ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
          </button>

          {/* Sound Mute/Unmute Toggle */}
          <button
            type="button"
            onClick={toggleMute}
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-lg transition-colors cursor-pointer text-[11px] font-medium ${
              !isMuted
                ? 'bg-red-950/70 text-red-300 border border-red-500/40'
                : 'bg-zinc-900/80 hover:bg-zinc-800 text-zinc-400 hover:text-white'
            }`}
            title={isMuted ? 'Unmute Video Audio' : 'Mute Video Audio'}
          >
            {isMuted ? (
              <>
                <VolumeX className="w-3.5 h-3.5" />
                <span className="hidden md:inline">Muted</span>
              </>
            ) : (
              <>
                <Volume2 className="w-3.5 h-3.5 text-red-400 animate-pulse" />
                <span className="hidden md:inline">Audio Live</span>
              </>
            )}
          </button>

          {/* Atmosphere Dimmer Control */}
          <div className="hidden lg:flex items-center gap-1 bg-zinc-900/60 p-0.5 rounded-lg border border-zinc-800/80">
            <span className="text-[10px] text-zinc-500 px-1 font-mono uppercase">Vibe:</span>
            <button
              type="button"
              onClick={() => setDimmerLevel('high')}
              className={`px-1.5 py-0.5 rounded text-[10px] font-mono transition-colors cursor-pointer ${
                dimmerLevel === 'high' ? 'bg-zinc-800 text-white font-bold' : 'text-zinc-500 hover:text-zinc-300'
              }`}
              title="High contrast for text readability"
            >
              Focus
            </button>
            <button
              type="button"
              onClick={() => setDimmerLevel('medium')}
              className={`px-1.5 py-0.5 rounded text-[10px] font-mono transition-colors cursor-pointer ${
                dimmerLevel === 'medium' ? 'bg-zinc-800 text-white font-bold' : 'text-zinc-500 hover:text-zinc-300'
              }`}
              title="Balanced video and text balance"
            >
              Vivid
            </button>
            <button
              type="button"
              onClick={() => setDimmerLevel('cinematic')}
              className={`px-1.5 py-0.5 rounded text-[10px] font-mono transition-colors cursor-pointer ${
                dimmerLevel === 'cinematic' ? 'bg-zinc-800 text-white font-bold' : 'text-zinc-500 hover:text-zinc-300'
              }`}
              title="Maximum cinema immersion"
            >
              Cinema
            </button>
          </div>

          {/* Theater Mode Expander */}
          <button
            type="button"
            onClick={() => setTheaterMode(true)}
            className="p-1.5 rounded-lg bg-zinc-900/80 hover:bg-zinc-800 text-zinc-400 hover:text-white transition-colors cursor-pointer hidden sm:block"
            title="Expand into Cinema Theater Showcase"
          >
            <MonitorPlay className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      {/* 3. Cinema Theater Modal Showcase (When User Clicks Expand) */}
      {theaterMode && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="TRENDVEX Cinema Theater Showcase"
          className="fixed inset-0 z-50 flex items-center justify-center p-4 sm:p-8 bg-black/90 backdrop-blur-2xl animate-fadeIn"
        >
          <div className="relative w-full max-w-5xl rounded-3xl bg-[#0c0c14] border border-[#2a2a3e] shadow-2xl overflow-hidden flex flex-col">
            {/* Modal Header */}
            <div className="p-4 px-6 border-b border-zinc-800 flex items-center justify-between bg-[#10101a]">
              <div className="flex items-center gap-3">
                <div className="p-2 rounded-xl bg-red-950/60 border border-red-500/40 text-red-500">
                  <Film className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-bold text-white flex items-center gap-2">
                    <span>TRENDVEX Cinema &mdash; {selectedTrack.name}</span>
                    <span className="text-[10px] font-mono px-2 py-0.5 rounded bg-red-500/20 text-red-300 border border-red-500/30">
                      {selectedTrack.badge}
                    </span>
                  </h3>
                  <p className="text-xs text-zinc-400">{selectedTrack.description}</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setTheaterMode(false)}
                className="p-2 rounded-xl bg-zinc-900 hover:bg-zinc-800 text-zinc-300 hover:text-white transition-colors cursor-pointer"
              >
                <Minimize2 className="w-5 h-5" />
              </button>
            </div>

            {/* Video Viewport */}
            <div className="relative aspect-video bg-black flex items-center justify-center overflow-hidden">
              <video
                src={selectedTrack.src}
                autoPlay
                controls
                loop
                playsInline
                className="w-full h-full object-cover"
              />
            </div>

            {/* Modal Footer with Track Switchers */}
            <div className="p-4 px-6 bg-[#0c0c14] border-t border-zinc-800/80 flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <span className="text-xs text-zinc-400 font-medium">Switch Video Stream:</span>
                {VIDEO_TRACKS.map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    onClick={() => handleTrackChange(t)}
                    className={`px-3 py-1.5 rounded-xl text-xs font-semibold transition-all cursor-pointer ${
                      selectedTrack.id === t.id
                        ? 'bg-gradient-to-r from-red-600 to-rose-600 text-white shadow-md'
                        : 'bg-zinc-900 hover:bg-zinc-800 text-zinc-400'
                    }`}
                  >
                    {t.name}
                  </button>
                ))}
              </div>
              <button
                type="button"
                onClick={() => setTheaterMode(false)}
                className="px-4 py-2 rounded-xl bg-zinc-800 hover:bg-zinc-700 text-white font-semibold text-xs transition-colors cursor-pointer"
              >
                Close Theater
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
