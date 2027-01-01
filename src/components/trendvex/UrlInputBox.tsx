'use client';

import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/navigation';
import {
  Search,
  ArrowRight,
  X,
  Loader2,
  AlertCircle,
  Video,
  Film,
  User,
  MessageSquare,
} from 'lucide-react';
import { YouTubeIcon, XIcon } from './PlatformIcons';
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
          body: JSON.stringify({ url: url.trim() }),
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
        const u = url.toLowerCase();
        let p: Platform | null = null;
        let c: ContentType | null = null;
        if (u.includes('youtube.com') || u.includes('youtu.be')) {
          p = 'youtube';
          c = u.includes('/shorts/') ? 'short' : u.includes('@') ? 'channel' : 'video';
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
        body: JSON.stringify({ url: url.trim() }),
      });

      const data = await res.json();

      if (!res.ok || data.error) {
        setErrorMsg(data.detail || 'Failed to analyze URL. Please verify the link format.');
        setLoading(false);
        return;
      }

      if (onSuccess) {
        onSuccess(data.id);
      } else {
        router.push(`/analysis/${data.id}`);
      }
    } catch {
      setErrorMsg('Unable to reach the analysis service. Please try again.');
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

    const platformIcons: Partial<Record<Platform, React.ReactNode>> = {
      youtube: <YouTubeIcon className="w-3.5 h-3.5 text-red-500" />,
      x: <XIcon className="w-3.5 h-3.5 text-sky-400" />,
    };

    const typeIcons = {
      video: <Video className="w-3 h-3" />,
      short: <Film className="w-3 h-3" />,
      channel: <User className="w-3 h-3" />,
      post: <MessageSquare className="w-3 h-3" />,
      reel: <Film className="w-3 h-3" />,
      profile: <User className="w-3 h-3" />,
    };

    return (
      <div className="flex items-center gap-1.5 animate-fadeIn">
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md bg-zinc-800 border border-zinc-700 text-xs font-medium text-zinc-100">
          {platformIcons[detection.platform]}
          <span className="capitalize">{detection.platform === 'x' ? 'X' : detection.platform}</span>
        </span>
        {detection.content_type && (
          <span className="inline-flex items-center gap-1 px-2 py-1 rounded-md bg-zinc-900 border border-zinc-800 text-xs text-zinc-400 capitalize">
            {typeIcons[detection.content_type]}
            {detection.content_type}
          </span>
        )}
      </div>
    );
  };

  const isLarge = size === 'large';

  return (
    <div className="w-full max-w-2xl mx-auto space-y-3">
      <form
        onSubmit={handleAnalyze}
        className={`relative flex items-center bg-[#111B2E]/90 backdrop-blur-md border rounded-xl transition-colors ${
          errorMsg
            ? 'border-rose-500/60'
            : detection?.is_valid
            ? 'border-[#36D6D0]/60'
            : 'border-slate-700/70 focus-within:border-[#5B8CFF]'
        } ${isLarge ? 'p-1.5 sm:p-2' : 'p-1.5'}`}
      >
        <div className="pl-3 pr-2 text-[#94A3B8] flex items-center">
          <Search className="w-4 h-4" />
        </div>

        <input
          type="text"
          value={url}
          onChange={(e) => setUrl(e.target.value)}
          placeholder="Paste a YouTube or X URL..."
          aria-label="Social media URL to analyze"
          className="flex-1 bg-transparent border-none text-[#F8FAFC] text-sm placeholder-[#94A3B8]/60 focus:outline-none min-w-0"
          disabled={loading}
        />

        <div className="hidden sm:flex items-center mr-2">{renderPlatformBadge()}</div>

        {url && !loading && (
          <button
            type="button"
            onClick={handleClear}
            className="p-1.5 text-[#94A3B8] hover:text-white rounded-md hover:bg-[#0D1422] transition-colors mr-1 cursor-pointer"
            aria-label="Clear URL"
          >
            <X className="w-4 h-4" />
          </button>
        )}

        <button
          type="submit"
          disabled={!url.trim() || loading}
          className={`inline-flex items-center gap-1.5 rounded-lg font-medium text-xs sm:text-sm shrink-0 transition-colors ${
            !url.trim() || loading
              ? 'bg-slate-800 text-slate-500 cursor-not-allowed'
              : 'bg-[#5B8CFF] hover:bg-[#4a7bf7] text-white cursor-pointer'
          } ${isLarge ? 'px-4 py-2.5' : 'px-3.5 py-2'}`}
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

      <div className="sm:hidden flex justify-center">{renderPlatformBadge()}</div>

      {errorMsg && (
        <div className="flex items-start gap-2 p-3 rounded-lg bg-red-950/40 border border-red-500/30 text-xs text-red-300">
          <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
          <span>{errorMsg}</span>
        </div>
      )}

      {isLarge && !loading && (
        <div className="flex flex-wrap items-center justify-center gap-2 text-xs">
          <span className="text-zinc-500">Try a demo sample:</span>
          <button
            type="button"
            onClick={() => handlePreset('https://www.youtube.com/watch?v=dQw4w9WgXcQ')}
            className="px-2.5 py-1 rounded-md bg-zinc-900 border border-zinc-800 hover:border-zinc-700 text-zinc-300 hover:text-white transition-colors inline-flex items-center gap-1.5 cursor-pointer"
          >
            <YouTubeIcon className="w-3.5 h-3.5 text-red-500" />
            <span>YouTube Video</span>
          </button>
          <button
            type="button"
            onClick={() => handlePreset('https://x.com/techinsights/status/1789012345678901234')}
            className="px-2.5 py-1 rounded-md bg-zinc-900 border border-zinc-800 hover:border-zinc-700 text-zinc-300 hover:text-white transition-colors inline-flex items-center gap-1.5 cursor-pointer"
          >
            <XIcon className="w-3.5 h-3.5 text-sky-400" />
            <span>X Post</span>
          </button>
        </div>
      )}
    </div>
  );
}
