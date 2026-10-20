'use client';

import React, { useEffect, useState, Suspense } from 'react';
import { useParams, useRouter } from 'next/navigation';
import Link from 'next/link';
import {
  Compass,
  ArrowLeft,
  Download,
  Share2,
  Copy,
  Check,
  Eye,
  ThumbsUp,
  MessageSquare,
  Repeat,
  Percent,
  ExternalLink,
  Calendar,
  User,
  Clock,
  AlertTriangle,
  FileSpreadsheet,
  FileText,
  Loader2,
  RefreshCw
} from 'lucide-react';
import { YouTubeIcon, InstagramIcon, XIcon } from '@/components/trendvex/PlatformIcons';
import { AppLayout } from '@/components/layout/AppLayout';
import { MetricCard } from '@/components/trendvex/MetricCard';
import { SentimentPanel } from '@/components/trendvex/SentimentPanel';
import { ContentIntelligenceCard } from '@/components/trendvex/ContentIntelligenceCard';
import { RecommendationCards } from '@/components/trendvex/RecommendationCards';
import { TransparencyCard } from '@/components/trendvex/TransparencyCard';
import { AnalysisCharts } from '@/components/trendvex/AnalysisCharts';
import { AnalysisRecord } from '@/types/trendvex';

function AnalysisContent() {
  const params = useParams();
  const router = useRouter();
  const analysisId = params?.id as string;

  const [analysis, setAnalysis] = useState<AnalysisRecord | null>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    async function loadAnalysis() {
      if (!analysisId) return;
      setLoading(true);
      try {
        const res = await fetch(`/api/analyses/${analysisId}`);
        if (!res.ok) {
          setError('Analysis report not found.');
          setLoading(false);
          return;
        }
        const data = await res.json();
        setAnalysis(data);
      } catch (err: any) {
        setError('Network error loading analysis report.');
      } finally {
        setLoading(false);
      }
    }
    loadAnalysis();
  }, [analysisId]);

  const handleCopyLink = () => {
    if (typeof window !== 'undefined') {
      navigator.clipboard.writeText(window.location.href);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    }
  };

  const getPlatformIcon = (platform: string) => {
    switch (platform) {
      case 'youtube':
        return <YouTubeIcon className="w-4 h-4 text-red-500" />;
      case 'instagram':
        return <InstagramIcon className="w-4 h-4 text-pink-500" />;
      case 'x':
        return <XIcon className="w-4 h-4 text-sky-400" />;
      default:
        return <Compass className="w-4 h-4 text-zinc-400" />;
    }
  };

  if (loading) {
    return (
      <AppLayout title="Loading Report...">
        <div className="py-24 flex flex-col items-center justify-center space-y-4">
          <Loader2 className="w-8 h-8 text-red-500 animate-spin" />
          <p className="text-sm text-zinc-400">Retrieving social intelligence analysis...</p>
        </div>
      </AppLayout>
    );
  }

  if (error || !analysis) {
    return (
      <AppLayout title="Analysis Not Found">
        <div className="py-16 text-center space-y-4 max-w-md mx-auto">
          <div className="p-4 rounded-2xl bg-red-950/40 border border-red-500/30 text-red-300">
            <AlertTriangle className="w-8 h-8 text-red-400 mx-auto mb-2" />
            <h3 className="font-bold text-white mb-1">Report Unavailable</h3>
            <p className="text-xs text-zinc-400">{error || 'Requested analysis does not exist.'}</p>
          </div>
          <Link
            href="/dashboard"
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-zinc-900 border border-zinc-800 text-xs font-semibold text-white hover:border-red-500/40 transition-colors"
          >
            <ArrowLeft className="w-3.5 h-3.5" />
            <span>Return to Workspace</span>
          </Link>
        </div>
      </AppLayout>
    );
  }

  const { metrics, sentiment, content_intelligence, recommendations, transparency } = analysis;

  return (
    <AppLayout
      title={analysis.title || 'Analysis Report'}
      subtitle={`Verified ${analysis.platform.toUpperCase()} ${analysis.content_type} Intelligence`}
      actions={
        <div className="flex items-center gap-2">
          {/* Copy Link */}
          <button
            onClick={handleCopyLink}
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:border-zinc-700 text-xs font-semibold text-zinc-300 hover:text-white transition-colors"
            title="Copy Report URL"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
            <span className="hidden sm:inline">{copied ? 'Copied' : 'Copy Link'}</span>
          </button>

          {/* Export CSV */}
          <a
            href={`/api/analyses/${analysis.id}/report?format=csv`}
            download
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:border-red-500/40 text-xs font-semibold text-zinc-300 hover:text-white transition-colors"
            title="Export CSV"
          >
            <FileSpreadsheet className="w-3.5 h-3.5 text-emerald-400" />
            <span className="hidden sm:inline">Export CSV</span>
          </a>

          {/* Export PDF */}
          <a
            href={`/api/analyses/${analysis.id}/report?format=pdf`}
            download
            className="flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-zinc-900 border border-zinc-800 hover:border-red-500/40 text-xs font-semibold text-zinc-300 hover:text-white transition-colors"
            title="Export PDF"
          >
            <FileText className="w-3.5 h-3.5 text-red-400" />
            <span className="hidden sm:inline">Export PDF</span>
          </a>
        </div>
      }
    >
      {/* Demo Warning Banner if Demo */}
      {analysis.is_demo && (
        <div className="p-4 rounded-xl bg-red-950/40 border border-red-500/40 flex items-center justify-between text-xs text-red-200">
          <div className="flex items-center gap-2 font-bold tracking-wide">
            <span className="px-2 py-0.5 rounded bg-red-900 border border-red-500/50 text-[10px] uppercase">
              Notice
            </span>
            <span>DEMO DATA — NOT LIVE. Simulated dataset for evaluation and workflow validation.</span>
          </div>
          <Link href="/" className="underline text-red-300 hover:text-white font-semibold text-[11px]">
            Analyze a real URL
          </Link>
        </div>
      )}

      {/* Content Header Card */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] flex flex-col md:flex-row gap-6 items-start">
        {analysis.thumbnail_url && (
          /* eslint-disable-next-line @next/next/no-img-element */
          <img
            src={analysis.thumbnail_url}
            alt=""
            className="w-full md:w-48 h-32 md:h-32 rounded-xl object-cover bg-zinc-900 border border-zinc-800 shrink-0 shadow-lg"
          />
        )}

        <div className="flex-1 space-y-3 min-w-0">
          {/* Meta Tags */}
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 font-semibold text-white capitalize">
              {getPlatformIcon(analysis.platform)}
              {analysis.platform}
            </span>
            <span className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 text-zinc-300 font-medium capitalize">
              {analysis.content_type}
            </span>
            <span className="px-2.5 py-1 rounded-lg bg-zinc-900 border border-zinc-800 font-mono text-zinc-400 text-[11px]">
              ID: {analysis.content_id || 'N/A'}
            </span>
          </div>

          {/* Title */}
          <h2 className="text-xl sm:text-2xl font-extrabold text-white leading-tight">
            {analysis.title || 'Social Media Content'}
          </h2>

          {/* Subtitle / Creator */}
          <div className="flex flex-wrap items-center gap-4 text-xs text-zinc-400">
            {analysis.creator && (
              <span className="flex items-center gap-1.5 font-medium text-zinc-300">
                <User className="w-3.5 h-3.5 text-zinc-400" />
                {analysis.creator}
              </span>
            )}
            {analysis.published_at && (
              <span className="flex items-center gap-1.5 font-mono text-zinc-400">
                <Calendar className="w-3.5 h-3.5 text-zinc-500" />
                {new Date(analysis.published_at).toLocaleDateString(undefined, { dateStyle: 'medium' })}
              </span>
            )}
            <a
              href={analysis.permalink || analysis.normalized_url}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-1 text-red-400 hover:text-red-300 font-medium transition-colors"
            >
              <span>Original Post</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          </div>
        </div>
      </div>

      {/* Primary Metrics Grid */}
      <div className="grid grid-cols-2 lg:grid-cols-5 gap-4">
        <MetricCard
          label="Views / Impressions"
          value={metrics.views}
          icon={Eye}
          color="text-red-400"
          subtitle="Total verified reach"
        />
        <MetricCard
          label="Likes"
          value={metrics.likes}
          icon={ThumbsUp}
          color="text-rose-400"
          subtitle="Audience approval"
        />
        <MetricCard
          label="Comments"
          value={metrics.comments}
          icon={MessageSquare}
          color="text-violet-400"
          subtitle="Textual reactions"
        />
        <MetricCard
          label="Shares / Reposts"
          value={metrics.shares ?? metrics.reposts}
          icon={Repeat}
          color="text-sky-400"
          subtitle="Amplification count"
        />
        <MetricCard
          label="Engagement Rate"
          value={metrics.engagement_rate !== null && metrics.engagement_rate !== undefined ? `${metrics.engagement_rate}%` : null}
          icon={Percent}
          color="text-emerald-400"
          badge="Formula"
          formula={metrics.engagement_formula}
        />
      </div>

      {/* Visual Charts */}
      <AnalysisCharts metrics={metrics} sentiment={sentiment} />

      {/* Audience Sentiment & Content Intelligence */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <SentimentPanel sentiment={sentiment} />
        <ContentIntelligenceCard intel={content_intelligence} />
      </div>

      {/* Actionable Recommendations */}
      <RecommendationCards recommendations={recommendations} />

      {/* Data Transparency & Platform Audit */}
      <TransparencyCard transparency={transparency} isDemo={analysis.is_demo} />

      {/* Bottom Action Footer */}
      <div className="p-6 rounded-2xl bg-[#12121a] border border-[#20202e] flex flex-col sm:flex-row items-center justify-between gap-4">
        <div className="space-y-1 text-center sm:text-left">
          <h4 className="text-sm font-bold text-white">Need to evaluate another piece of content?</h4>
          <p className="text-xs text-zinc-400">Paste any public or authorized URL into the analyzer.</p>
        </div>
        <div className="flex items-center gap-3">
          <Link
            href="/"
            className="px-4 py-2 rounded-xl bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-500 hover:to-rose-500 text-white font-semibold text-xs transition-all shadow-md shadow-red-950/40"
          >
            Analyze Another Link
          </Link>
          <Link
            href="/history"
            className="px-4 py-2 rounded-xl bg-zinc-900 border border-zinc-800 hover:border-zinc-700 text-white font-semibold text-xs transition-colors"
          >
            View History
          </Link>
        </div>
      </div>
    </AppLayout>
  );
}

export default function AnalysisDetailPage() {
  return (
    <Suspense
      fallback={
        <AppLayout title="Loading Analysis Report...">
          <div className="py-24 flex flex-col items-center justify-center space-y-4">
            <Loader2 className="w-8 h-8 text-red-500 animate-spin" />
            <p className="text-sm text-zinc-400">Loading analysis workspace...</p>
          </div>
        </AppLayout>
      }
    >
      <AnalysisContent />
    </Suspense>
  );
}
