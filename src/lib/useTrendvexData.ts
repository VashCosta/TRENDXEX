'use client';

import { useState, useEffect, useCallback } from 'react';
import { AnalysisRecord, Platform, PlatformStatus, RecommendationItem } from '@/types/trendvex';

export type DateRangeFilter = '7d' | '14d' | '30d' | '90d' | 'all';
export type PlatformFilter = 'all' | Platform;

export interface DashboardSummary {
  totalFollowers: number | null;
  totalViews: number | null;
  totalEngagements: number | null;
  engagementRate: number | null;
  engagementFormula: string;
  hasDemoRecords: boolean;
  liveCount: number;
  demoCount: number;
  trendPoints: {
    date: string;
    views: number;
    engagements: number;
    engagementRate: number | null;
    count: number;
  }[];
  topContent: AnalysisRecord[];
  topRecommendation: {
    item: RecommendationItem;
    sourceTitle: string;
    sourceId: string;
    platform: Platform;
    isDemo: boolean;
  } | null;
}

export function useTrendvexData(limit = 50) {
  const [analyses, setAnalyses] = useState<AnalysisRecord[]>([]);
  const [platforms, setPlatforms] = useState<PlatformStatus[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [lastSyncedAt, setLastSyncedAt] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [analysesRes, platformsRes] = await Promise.all([
        fetch(`/api/analyses?limit=${limit}`, { cache: 'no-store' }),
        fetch('/api/platforms', { cache: 'no-store' }),
      ]);

      if (!analysesRes.ok && !platformsRes.ok) {
        throw new Error('Unable to connect to the TRENDVEX backend service.');
      }

      if (analysesRes.ok) {
        const data = await analysesRes.json();
        if (Array.isArray(data)) {
          setAnalyses(data);
        }
      }
      if (platformsRes.ok) {
        const pData = await platformsRes.json();
        if (Array.isArray(pData)) {
          setPlatforms(pData);
        }
      }
      setLastSyncedAt(new Date().toISOString());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load workspace data.');
    } finally {
      setLoading(false);
    }
  }, [limit]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  return { analyses, setAnalyses, platforms, loading, error, lastSyncedAt, refresh };
}

export function filterAnalyses(
  records: AnalysisRecord[],
  dateRange: DateRangeFilter,
  platform: PlatformFilter
): AnalysisRecord[] {
  const now = Date.now();
  const daysMap: Record<Exclude<DateRangeFilter, 'all'>, number> = {
    '7d': 7,
    '14d': 14,
    '30d': 30,
    '90d': 90,
  };

  return records.filter((rec) => {
    if (platform !== 'all' && rec.platform !== platform) {
      return false;
    }
    if (dateRange !== 'all') {
      const dateStr = rec.published_at || rec.created_at;
      if (dateStr) {
        const ts = new Date(dateStr).getTime();
        if (!Number.isNaN(ts)) {
          const cutoff = now - daysMap[dateRange] * 86400000;
          if (ts < cutoff) {
            return false;
          }
        }
      }
    }
    return true;
  });
}

export function computeDashboardSummary(records: AnalysisRecord[]): DashboardSummary {
  // Deduplicate follower counts by creator/platform so multiple videos from one channel don't double-count
  const followersByAccount = new Map<string, number>();
  let viewsSum = 0;
  let hasAnyViews = false;
  let engagementsSum = 0;
  let hasAnyEngagements = false;
  let viewsForRate = 0;
  let engagementsForRate = 0;

  let liveCount = 0;
  let demoCount = 0;

  const trendMap = new Map<
    string,
    { date: string; views: number; engagements: number; viewsForRate: number; count: number }
  >();

  let topRecommendation: DashboardSummary['topRecommendation'] = null;

  for (const rec of records) {
    if (rec.is_demo) demoCount++;
    else if (rec.retrieval_status === 'live_success') liveCount++;

    const m = rec.metrics || {};

    if (typeof m.subscribers === 'number' && m.subscribers >= 0) {
      const accountKey = `${rec.platform}:${rec.creator || rec.content_id || rec.id}`;
      const existing = followersByAccount.get(accountKey) || 0;
      if (m.subscribers > existing) {
        followersByAccount.set(accountKey, m.subscribers);
      }
    }

    const v = typeof m.views === 'number' ? m.views : null;
    const l = typeof m.likes === 'number' ? m.likes : null;
    const c = typeof m.comments === 'number' ? m.comments : null;
    const s = typeof m.shares === 'number' ? m.shares : typeof m.reposts === 'number' ? m.reposts : null;

    if (v !== null) {
      viewsSum += v;
      hasAnyViews = true;
    }

    const hasInteractionField = l !== null || c !== null || s !== null;
    const itemEngagements = (l || 0) + (c || 0) + (s || 0);
    if (hasInteractionField) {
      engagementsSum += itemEngagements;
      hasAnyEngagements = true;
    }

    if (v !== null && v > 0 && hasInteractionField) {
      viewsForRate += v;
      engagementsForRate += itemEngagements;
    }

    // Trend bucket by published_at or created_at YYYY-MM-DD
    const dateIso = rec.published_at || rec.created_at;
    if (dateIso && (v !== null || hasInteractionField)) {
      const dayKey = dateIso.slice(0, 10);
      const bucket = trendMap.get(dayKey) || {
        date: dayKey,
        views: 0,
        engagements: 0,
        viewsForRate: 0,
        count: 0,
      };
      bucket.views += v || 0;
      bucket.engagements += hasInteractionField ? itemEngagements : 0;
      if (v !== null && v > 0 && hasInteractionField) {
        bucket.viewsForRate += v;
      }
      bucket.count += 1;
      trendMap.set(dayKey, bucket);
    }

    if (!topRecommendation && rec.recommendations && rec.recommendations.length > 0) {
      const highRec =
        rec.recommendations.find((r) => r.confidence === 'high') || rec.recommendations[0];
      topRecommendation = {
        item: highRec,
        sourceTitle: rec.title || rec.normalized_url,
        sourceId: rec.id,
        platform: rec.platform,
        isDemo: rec.is_demo,
      };
    }
  }

  let totalFollowers: number | null = null;
  if (followersByAccount.size > 0) {
    totalFollowers = Array.from(followersByAccount.values()).reduce((a, b) => a + b, 0);
  }

  const engagementRate =
    viewsForRate > 0 ? Math.round((engagementsForRate / viewsForRate) * 10000) / 100 : null;

  const trendPoints = Array.from(trendMap.values())
    .sort((a, b) => a.date.localeCompare(b.date))
    .map((b) => ({
      date: b.date,
      views: b.views,
      engagements: b.engagements,
      engagementRate:
        b.viewsForRate > 0 ? Math.round((b.engagements / b.viewsForRate) * 10000) / 100 : null,
      count: b.count,
    }));

  const topContent = [...records]
    .filter((r) => r.retrieval_status === 'live_success' || r.is_demo)
    .sort((a, b) => {
      const av = a.metrics?.views ?? -1;
      const bv = b.metrics?.views ?? -1;
      if (bv !== av) return bv - av;
      return (b.metrics?.engagement_rate ?? -1) - (a.metrics?.engagement_rate ?? -1);
    })
    .slice(0, 5);

  return {
    totalFollowers,
    totalViews: hasAnyViews ? viewsSum : null,
    totalEngagements: hasAnyEngagements ? engagementsSum : null,
    engagementRate,
    engagementFormula:
      viewsForRate > 0
        ? '(Likes + Comments + Shares) / Views × 100 across records with disclosed view counts'
        : 'Unavailable — no records with disclosed view counts in selected range',
    hasDemoRecords: demoCount > 0,
    liveCount,
    demoCount,
    trendPoints,
    topContent,
    topRecommendation,
  };
}
