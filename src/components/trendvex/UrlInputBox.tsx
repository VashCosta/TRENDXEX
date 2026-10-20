'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  Search,
  ArrowRight,
  X,
  Loader2,
  AlertCircle,
  Sparkles,
  Video,
  Film,
  User,
  MessageSquare,
  Activity,
  Zap
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, InstagramGradientIcon, GoogleIcon, XIcon } from './PlatformIcons';
import { Platform, ContentType, UrlDetectionResult } from '@/types/trendvex';

interface UrlInputBoxProps {
  onSuccess?: (analysisId: string) => void;
  initialValue?: string;
  size?: 'large' | 'compact';
}

const LOADING_STEPS = [
  'Verifying URL security & platform headers...',
  'Extracting empirical engagement metrics & comments...',
  'Running dual NLP sentiment classification...',
  'Gemini 2.5 Flash generating grounded strategies...'
];

export function UrlInputBox({ onSuccess, initialValue = '', size = 'large' }: UrlInputBoxProps) {
  const router = useRouter();
  const [url, setUrl] = useState(initialValue);
  const [loading, setLoading] = useState(false);
  const [loadingStepIdx, setLoadingStepIdx] = useState(0);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [detection, setDetection] = useState<UrlDetectionResult | null>(null);

  // Rotate through loading step messages for high-tech feedback
  useEffect(() => {
    if (!loading) {
      setLoadingStepIdx(0);
      return;
    }
    const interval = setInterval(() => {
      setLoadingStepIdx((prev) => (prev + 1) % LOADING_STEPS.length);
    }, 1800);
    return () => clearInterval(interval);
  }, [loading]);

  // Debounced auto-detection as user types
  useEffect(() => {
    if (!url.trim()) {
      setDetection(null);
      setErrorMsg(null);
      return;
    }

    const timer = setTimeout(async () => {
      try {
        const res = await fetch('/api/detect-url', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ url: url.trim() })
        });
        if (res.ok) {
          const data: UrlDetectionResult = await res.json();
          setDetection(data);
          if (!data.is_valid && url.length > 12) {
            setErrorMsg(data.error || 'Unrecognized social media URL format.');
          } else {
            setErrorMsg(null);
          }
        }
      } catch {
        // Fallback local detection
        const u = url.toLowerCase();
        let p: Platform | null = null;
        let c: ContentType | null = null;
        if (u.includes('youtube.com') || u.includes('youtu.be')) {
          p = 'youtube';
          c = u.includes('/shorts/') ? 'short' : u.includes('@') ? 'channel' : 'video';
        } else if (u.includes('instagram.com')) {
          p = 'instagram';
          c = u.includes('/reel/') ? 'reel' : u.includes('/p/') ? 'post' : 'profile';
        } else if (u.includes('x.com') || u.includes('twitter.com')) {
          p = 'x';
          c = u.includes('/status/') ? 'post' : 'profile';
        }
        if (p) {
          setDetection({ is_valid: true, platform: p, content_type: c, normalized_url: url });
          setErrorMsg(null);
        }
      }
    }, 180);

    return () => clearTimeout(timer);
  }, [url]);

  const handleAnalyze = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    if (!url.trim() || loading) return;

    setLoading(true);
    setErrorMsg(null);

    try {
      const res = await fetch('/api/analyze-url', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ url: url.trim() })
      });

      const data = await res.json();

      if (!res.ok || data.error) {
        setErrorMsg(data.detail || 'Failed to analyze URL. Please verify format.');
        setLoading(false);
        return;
      }

      if (onSuccess) {
        onSuccess(data.id);
      } else {
        router.push(`/analysis/${data.id}`);
      }
    } catch {
      setErrorMsg('Network error connecting to analysis backend. Ensure FastAPI backend is active.');
      setLoading(false);
    }
  };

  const handleClear = () => {
    setUrl('');
    setDetection(null);
    setErrorMsg(null);
  };

  const handlePreset = (presetUrl: string) => {
    setUrl(presetUrl);
    setErrorMsg(null);
  };

  // Determine dynamic container border & glow depending on detected platform
  const getContainerGlowClasses = () => {
    if (errorMsg) {
      return 'border-red-500/60 shadow-lg shadow-red-950/30';
    }
    if (loading) {
      return 'border-violet-500/70 shadow-2xl shadow-violet-950/40 ring-1 ring-violet-500/30';
    }
    if (detection?.is_valid && detection.platform) {
      switch (detection.platform) {
        case 'youtube':
          return 'border-red-500/70 shadow-2xl shadow-red-950/40 ring-1 ring-red-500/30';
        case 'instagram':
          return 'border-pink-500/70 shadow-2xl shadow-pink-950/40 ring-1 ring-pink-500/30';
        case 'x':
          return 'border-sky-500/70 shadow-2xl shadow-sky-950/40 ring-1 ring-sky-500/30';
      }
    }
    return 'border-[#262638] hover:border-zinc-700 focus-within:border-red-500/60 focus-within:ring-1 focus-within:ring-red-500/30 shadow-2xl shadow-black/80';
  };

  const renderPlatformBadge = () => {
    if (!detection || !detection.is_valid || !detection.platform) return null;

    const platformIcons = {
      youtube: <YouTubeIcon className="w-4 h-4 text-red-500" />,
      instagram: <InstagramGradientIcon className="w-4 h-4" />,
      x: <XIcon className="w-4 h-4 text-sky-400" />
    };

    const typeIcons = {
      video: <Video className="w-3.5 h-3.5" />,
      short: <Film className="w-3.5 h-3.5" />,
      channel: <User className="w-3.5 h-3.5" />,
      post: <MessageSquare className="w-3.5 h-3.5" />,
      reel: <Film className="w-3.5 h-3.5" />,
      profile: <User className="w-3.5 h-3.5" />
    };

    return (
      <div className="flex items-center gap-1.5 animate-fadeIn">
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-zinc-800/95 border border-zinc-700/80 text-xs font-semibold text-white shadow-sm">
          {platformIcons[detection.platform]}
          <span className="capitalize">{detection.platform === 'x' ? 'X (Twitter)' : detection.platform}</span>
        </span>
        {detection.content_type && (
          <span className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-zinc-800/60 border border-zinc-700/50 text-xs text-zinc-300 font-medium capitalize">
            {typeIcons[detection.content_type]}
            {detection.content_type}
          </span>
        )}
      </div>
    );
  };

  const isLarge = size === 'large';

  return (
    <div className="w-full max-w-3xl mx-auto space-y-3">
      {/* Search Container with Live VFX */}
      <form
        onSubmit={handleAnalyze}
        className={`relative flex items-center bg-[#101018]/90 backdrop-blur-xl border rounded-2xl transition-all duration-300 overflow-hidden ${getContainerGlowClasses()} ${
          isLarge ? 'p-2 sm:p-2.5' : 'p-1.5'
        }`}
      >
        {/* Live Laser Scanline VFX */}
        {(loading || (url.length > 5 && !errorMsg)) && (
          <div
            className="animate-laser-scan pointer-events-none"
            style={{
              background: detection?.platform === 'instagram'
                ? 'linear-gradient(to bottom, transparent, #e1306c, transparent)'
                : detection?.platform === 'x'
                ? 'linear-gradient(to bottom, transparent, #1da1f2, transparent)'
                : 'linear-gradient(to bottom, transparent, #ef4444, transparent)',
              boxShadow: '0 0 12px 2px currentColor'
            }}
          />
        )}

        {/* Search Icon / Live Pulse */}
        <div className="pl-3 pr-2 text-zinc-400 flex items-center">
          {loading ? (
            <Activity className="w-5 h-5 text-violet-400 animate-pulse" />
          ) : (
            <Search className={`${isLarge ? 'w-5 h-5' : 'w-4 h-4'} text-zinc-400`} />
          )}
        </div>

        {/* Input */}
        <input
          type="url"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          placeholder="Paste YouTube, Instagram, or X post/reel/profile link..."
          className="flex-1 bg-transparent border-none text-white text-sm sm:text-base placeholder-zinc-500 focus:outline-none min-w-0 font-medium"
          autoFocus={isLarge}
          disabled={loading}
        />

        {/* Detected platform/type badges */}
        <div className="hidden sm:flex items-center mr-2">
          {renderPlatformBadge()}
        </div>

        {/* Clear Button */}
        {url && !loading && (
          <button
            type="button"
            onClick={handleClear}
            className="p-1.5 text-zinc-400 hover:text-white rounded-lg hover:bg-zinc-800/80 transition-colors mr-1"
            title="Clear URL"
          >
            <X className="w-4 h-4" />
          </button>
        )}

        {/* Analyze Submit Button with Vibrant Social Media Accent */}
        <button
          type="submit"
          disabled={!url.trim() || loading}
          className={`flex items-center gap-2 rounded-xl font-bold transition-all text-sm shrink-0 cursor-pointer ${
            !url.trim() || loading
              ? 'bg-zinc-800/90 text-zinc-500 cursor-not-allowed border border-zinc-700/40'
              : detection?.platform === 'instagram'
              ? 'gradient-instagram hover:opacity-95 text-white shadow-lg shadow-pink-950/60 hover:scale-[1.03] active:scale-[0.98]'
              : detection?.platform === 'x'
              ? 'bg-gradient-to-r from-sky-600 to-cyan-500 hover:from-sky-500 hover:to-cyan-400 text-white shadow-lg shadow-sky-950/60 hover:scale-[1.03] active:scale-[0.98]'
              : 'bg-gradient-to-r from-red-600 via-rose-600 to-red-500 hover:from-red-500 hover:to-rose-500 text-white shadow-lg shadow-red-950/60 hover:scale-[1.03] active:scale-[0.98]'
          } ${isLarge ? 'px-5 py-3' : 'px-4 py-2'}`}
        >
          {loading ? (
            <>
              <Loader2 className="w-4 h-4 animate-spin text-white" />
              <span>Analyzing...</span>
            </>
          ) : (
            <>
              <span>Decode</span>
              <ArrowRight className="w-4 h-4" />
            </>
          )}
        </button>
      </form>

      {/* Live Processing Pipeline Status Ticker */}
      {loading && (
        <div className="flex items-center justify-between px-3.5 py-2 rounded-xl bg-[#12121e]/90 border border-violet-500/30 text-xs text-violet-300 animate-fadeIn shadow-lg shadow-violet-950/20">
          <div className="flex items-center gap-2">
            <span className="w-2 h-2 rounded-full bg-violet-400 animate-ping" />
            <span className="font-medium">{LOADING_STEPS[loadingStepIdx]}</span>
          </div>
          <span className="text-[10px] font-mono text-zinc-400">
            PHASE {loadingStepIdx + 1} OF 4
          </span>
        </div>
      )}

      {/* Mobile Badge Display */}
      <div className="sm:hidden flex justify-center">
        {renderPlatformBadge()}
      </div>

      {/* Error Message Feedback */}
      {errorMsg && (
        <div className="flex items-start gap-2.5 p-3 rounded-xl bg-red-950/50 border border-red-500/40 text-xs text-red-300 animate-fadeIn shadow-lg shadow-red-950/30">
          <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
          <div className="flex-1">
            <span className="font-semibold text-red-200">Validation Notice: </span>
            {errorMsg}
          </div>
        </div>
      )}

      {/* Presets / Demo triggers with Social Media Colors */}
      {isLarge && !loading && (
        <div className="pt-2 flex flex-wrap items-center justify-center gap-2 text-xs">
          <span className="text-zinc-500 font-medium">Quick Demo Samples:</span>
          
          {/* YouTube Preset Button */}
          <button
            type="button"
            onClick={() => handlePreset('https://www.youtube.com/watch?v=dQw4w9WgXcQ')}
            className="group px-3 py-1.5 rounded-xl bg-zinc-900/90 border border-zinc-800 hover:border-red-500/50 text-zinc-300 hover:text-white transition-all flex items-center gap-2 shadow-sm hover:shadow-red-950/40 hover:scale-[1.02]"
          >
            <div className="p-1 rounded-md bg-red-950/60 border border-red-500/40 group-hover:bg-red-900/80 transition-colors">
              <YouTubeIcon className="w-3.5 h-3.5 text-red-500" />
            </div>
            <span>YouTube AI Agent Video</span>
            <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-red-500/20 text-red-300 font-mono">
              YOUTUBE
            </span>
          </button>

          {/* Instagram Preset Button */}
          <button
            type="button"
            onClick={() => handlePreset('https://www.instagram.com/reel/REEL_ID_DEMO/')}
            className="group px-3 py-1.5 rounded-xl bg-zinc-900/90 border border-zinc-800 hover:border-pink-500/50 text-zinc-300 hover:text-white transition-all flex items-center gap-2 shadow-sm hover:shadow-pink-950/40 hover:scale-[1.02]"
          >
            <div className="p-1 rounded-md bg-pink-950/60 border border-pink-500/40 group-hover:bg-pink-900/80 transition-colors">
              <InstagramGradientIcon className="w-3.5 h-3.5" />
            </div>
            <span>Instagram Reel</span>
            <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-pink-500/20 text-pink-300 font-mono">
              REEL
            </span>
          </button>

          {/* X Preset Button */}
          <button
            type="button"
            onClick={() => handlePreset('https://x.com/techinsights/status/1789012345678901234')}
            className="group px-3 py-1.5 rounded-xl bg-zinc-900/90 border border-zinc-800 hover:border-sky-500/50 text-zinc-300 hover:text-white transition-all flex items-center gap-2 shadow-sm hover:shadow-sky-950/40 hover:scale-[1.02]"
          >
            <div className="p-1 rounded-md bg-sky-950/60 border border-sky-500/40 group-hover:bg-sky-900/80 transition-colors">
              <XIcon className="w-3.5 h-3.5 text-sky-400" />
            </div>
            <span>X SaaS Thread</span>
            <span className="text-[10px] font-bold px-1.5 py-0.5 rounded bg-sky-500/20 text-sky-300 font-mono">
              X POST
            </span>
          </button>
        </div>
      )}
    </div>
  );
}
