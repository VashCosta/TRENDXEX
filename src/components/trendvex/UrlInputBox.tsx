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
  CheckCircle2,
  Video,
  Film,
  User,
  MessageSquare
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from './PlatformIcons';
import { Platform, ContentType, UrlDetectionResult } from '@/types/trendvex';

interface UrlInputBoxProps {
  onSuccess?: (analysisId: string) => void;
  initialValue?: string;
  size?: 'large' | 'compact';
}

export function UrlInputBox({ onSuccess, initialValue = '', size = 'large' }: UrlInputBoxProps) {
  const router = useRouter();
  const [url, setUrl] = useState(initialValue);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [detection, setDetection] = useState<UrlDetectionResult | null>(null);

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
    }, 200);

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
    } catch (err: any) {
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

  const renderPlatformBadge = () => {
    if (!detection || !detection.is_valid || !detection.platform) return null;

    const platformIcons = {
      youtube: <YouTubeIcon className="w-4 h-4 text-red-500" />,
      instagram: <InstagramIcon className="w-4 h-4 text-pink-500" />,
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
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-zinc-800/90 border border-zinc-700/60 text-xs font-semibold text-white">
          {platformIcons[detection.platform]}
          <span className="capitalize">{detection.platform === 'x' ? 'X (Twitter)' : detection.platform}</span>
        </span>
        {detection.content_type && (
          <span className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-zinc-800/50 border border-zinc-700/40 text-xs text-zinc-300 font-medium capitalize">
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
      <form
        onSubmit={handleAnalyze}
        className={`relative flex items-center bg-[#101017] border rounded-2xl transition-all duration-200 shadow-2xl ${
          errorMsg
            ? 'border-red-500/50 shadow-red-950/20'
            : detection?.is_valid
            ? 'border-red-500/40 shadow-red-950/30 ring-1 ring-red-500/20'
            : 'border-[#262636] focus-within:border-red-500/40 focus-within:ring-1 focus-within:ring-red-500/20'
        } ${isLarge ? 'p-2 sm:p-2.5' : 'p-1.5'}`}
      >
        <div className="pl-3 pr-2 text-zinc-500">
          <Search className={`${isLarge ? 'w-5 h-5' : 'w-4 h-4'}`} />
        </div>

        <input
          type="url"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          placeholder="Paste YouTube, Instagram, or X post/reel/profile link..."
          className="flex-1 bg-transparent border-none text-white text-sm sm:text-base placeholder-zinc-500 focus:outline-none min-w-0"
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
            className="p-1.5 text-zinc-400 hover:text-white rounded-lg hover:bg-zinc-800/60 transition-colors mr-1"
            title="Clear URL"
          >
            <X className="w-4 h-4" />
          </button>
        )}

        {/* Analyze Submit Button */}
        <button
          type="submit"
          disabled={!url.trim() || loading}
          className={`flex items-center gap-2 rounded-xl font-bold transition-all text-sm shrink-0 ${
            !url.trim() || loading
              ? 'bg-zinc-800 text-zinc-500 cursor-not-allowed'
              : 'bg-gradient-to-r from-red-600 via-rose-600 to-red-500 hover:from-red-500 hover:to-rose-500 text-white shadow-lg shadow-red-950/50 hover:scale-[1.02]'
          } ${isLarge ? 'px-5 py-3' : 'px-4 py-2'}`}
        >
          {loading ? (
            <>
              <Loader2 className="w-4 h-4 animate-spin" />
              <span>Analyzing...</span>
            </>
          ) : (
            <>
              <span>Analyze</span>
              <ArrowRight className="w-4 h-4" />
            </>
          )}
        </button>
      </form>

      {/* Mobile Badge Display */}
      <div className="sm:hidden flex justify-center">
        {renderPlatformBadge()}
      </div>

      {/* Error Message Feedback */}
      {errorMsg && (
        <div className="flex items-start gap-2.5 p-3 rounded-xl bg-red-950/40 border border-red-500/30 text-xs text-red-300 animate-fadeIn">
          <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
          <div className="flex-1">
            <span className="font-semibold text-red-200">Validation Notice: </span>
            {errorMsg}
          </div>
        </div>
      )}

      {/* Presets / Demo triggers */}
      {isLarge && !loading && (
        <div className="pt-2 flex flex-wrap items-center justify-center gap-2 text-xs">
          <span className="text-zinc-500 font-medium">Quick Demo Samples:</span>
          <button
            type="button"
            onClick={() => handlePreset('https://www.youtube.com/watch?v=dQw4w9WgXcQ')}
            className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 hover:border-red-500/40 text-zinc-300 hover:text-white transition-all flex items-center gap-1.5"
          >
            <YouTubeIcon className="w-3.5 h-3.5 text-red-500" />
            <span>YouTube AI Agent Video</span>
            <span className="text-[10px] text-amber-400 font-mono">DEMO</span>
          </button>
          <button
            type="button"
            onClick={() => handlePreset('https://www.instagram.com/reel/REEL_ID_DEMO/')}
            className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 hover:border-pink-500/40 text-zinc-300 hover:text-white transition-all flex items-center gap-1.5"
          >
            <InstagramIcon className="w-3.5 h-3.5 text-pink-500" />
            <span>Instagram Reel</span>
            <span className="text-[10px] text-amber-400 font-mono">DEMO</span>
          </button>
          <button
            type="button"
            onClick={() => handlePreset('https://x.com/techinsights/status/1789012345678901234')}
            className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 hover:border-sky-500/40 text-zinc-300 hover:text-white transition-all flex items-center gap-1.5"
          >
            <XIcon className="w-3.5 h-3.5 text-sky-400" />
            <span>X SaaS Thread</span>
            <span className="text-[10px] text-amber-400 font-mono">DEMO</span>
          </button>
        </div>
      )}
    </div>
  );
}
