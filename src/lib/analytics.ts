import { SocialPost, FilterState, KPIStats, DailyAggregatedMetric, ContentFormat } from './types';

/**
 * ENGAGEMENT RATE DEFINITION:
 * By default in SocialPulse AI:
 *   Engagement Rate (%) = ((likes + comments + shares + saves) / reach) * 100
 *
 * NOTE: This definition is configurable. Some platforms or brand agencies calculate:
 * - Interactions / Impressions * 100
 * - Interactions / Follower Count * 100
 * We safely guard against division by zero.
 */
export function calculateEngagementRate(
  likes: number,
  comments: number,
  shares: number,
  saves: number,
  reach: number
): number {
  if (!reach || reach <= 0) return 0;
  const interactions = likes + comments + shares + saves;
  const rate = (interactions / reach) * 100;
  return Number(rate.toFixed(2));
}

export function getLatestPostDate(posts: SocialPost[]): Date {
  if (!posts || posts.length === 0) return new Date(1792368000000);
  let maxTime = 0;
  for (const p of posts) {
    const t = new Date(p.publishedAt).getTime();
    if (t > maxTime) maxTime = t;
  }
  return new Date(maxTime || 1792368000000);
}

/**
 * Filter posts by date range, platform, content format, and search query
 */
export function filterPosts(posts: SocialPost[], filters: FilterState): SocialPost[] {
  const anchorDate = getLatestPostDate(posts);

  return posts.filter((post) => {
    // 1. Date Range Filter
    if (filters.dateRange !== 'all') {
      const days = parseInt(filters.dateRange.replace('d', ''), 10);
      const cutoff = new Date(anchorDate);
      cutoff.setDate(anchorDate.getDate() - days);
      const postDate = new Date(post.publishedAt);
      if (postDate < cutoff) return false;
    }

    // 2. Platform Filter
    if (filters.platform !== 'all' && post.platform !== filters.platform) {
      return false;
    }

    // 3. Format Filter
    if (filters.format !== 'all' && post.format !== filters.format) {
      return false;
    }

    // 4. Search Filter
    if (filters.searchQuery.trim() !== '') {
      const q = filters.searchQuery.toLowerCase();
      const matchCaption = post.caption.toLowerCase().includes(q);
      const matchFormat = post.format.toLowerCase().includes(q);
      if (!matchCaption && !matchFormat) return false;
    }

    return true;
  });
}

/**
 * Sort posts by selected metric and order
 */
export function sortPosts(posts: SocialPost[], sortBy: FilterState['sortBy'], sortOrder: FilterState['sortOrder']): SocialPost[] {
  return [...posts].sort((a, b) => {
    let valA = 0;
    let valB = 0;

    switch (sortBy) {
      case 'date':
        valA = new Date(a.publishedAt).getTime();
        valB = new Date(b.publishedAt).getTime();
        break;
      case 'reach':
        valA = a.metrics.reach;
        valB = b.metrics.reach;
        break;
      case 'engagement':
        valA = a.metrics.engagementRate;
        valB = b.metrics.engagementRate;
        break;
      case 'likes':
        valA = a.metrics.likes;
        valB = b.metrics.likes;
        break;
      case 'saves':
        valA = a.metrics.saves;
        valB = b.metrics.saves;
        break;
      default:
        valA = new Date(a.publishedAt).getTime();
        valB = new Date(b.publishedAt).getTime();
    }

    return sortOrder === 'desc' ? valB - valA : valA - valB;
  });
}

/**
 * Compute KPI stats directly from the provided dataset, including previous-period deltas
 */
export function calculateKPIs(posts: SocialPost[], allHistoricalPosts: SocialPost[] = posts, dateRange: FilterState['dateRange'] = '30d'): KPIStats {
  if (posts.length === 0) {
    return {
      totalReach: 0,
      totalImpressions: 0,
      totalInteractions: 0,
      engagementRate: 0,
      followersGained: 0,
      topPost: null,
      postCount: 0,
      reachDelta: 0,
      impressionsDelta: 0,
      interactionsDelta: 0,
      engagementRateDelta: 0,
      followersDelta: 0,
    };
  }

  let totalReach = 0;
  let totalImpressions = 0;
  let totalLikes = 0;
  let totalComments = 0;
  let totalShares = 0;
  let totalSaves = 0;
  let followersGained = 0;
  let topPost: SocialPost | null = null;
  let maxEngagement = -1;

  for (const post of posts) {
    const { reach, impressions, likes, comments, shares, saves, followerGrowth, engagementRate } = post.metrics;
    totalReach += reach;
    totalImpressions += impressions;
    totalLikes += likes;
    totalComments += comments;
    totalShares += shares;
    totalSaves += saves;
    followersGained += followerGrowth;

    if (engagementRate > maxEngagement) {
      maxEngagement = engagementRate;
      topPost = post;
    }
  }

  const totalInteractions = totalLikes + totalComments + totalShares + totalSaves;
  const overallEngagementRate = calculateEngagementRate(totalLikes, totalComments, totalShares, totalSaves, totalReach);

  // Compute previous period comparison
  const days = dateRange === 'all' ? 30 : parseInt(dateRange.replace('d', ''), 10);
  const anchorDate = getLatestPostDate(allHistoricalPosts);
  const currentStart = new Date(anchorDate);
  currentStart.setDate(anchorDate.getDate() - days);

  const prevStart = new Date(anchorDate);
  prevStart.setDate(anchorDate.getDate() - (days * 2));

  const prevPeriodPosts = allHistoricalPosts.filter((p) => {
    const d = new Date(p.publishedAt);
    return d >= prevStart && d < currentStart;
  });

  let prevReach = 0;
  let prevImpressions = 0;
  let prevInteractions = 0;
  let prevFollowers = 0;

  for (const p of prevPeriodPosts) {
    prevReach += p.metrics.reach;
    prevImpressions += p.metrics.impressions;
    prevInteractions += (p.metrics.likes + p.metrics.comments + p.metrics.shares + p.metrics.saves);
    prevFollowers += p.metrics.followerGrowth;
  }

  const prevEngagementRate = calculateEngagementRate(
    prevInteractions, // total interactions
    0, 0, 0,
    prevReach
  );

  const calcDelta = (current: number, previous: number) => {
    if (previous === 0) return current > 0 ? 100 : 0;
    return Number((((current - previous) / previous) * 100).toFixed(1));
  };

  return {
    totalReach,
    totalImpressions,
    totalInteractions,
    engagementRate: overallEngagementRate,
    followersGained,
    topPost,
    postCount: posts.length,
    reachDelta: calcDelta(totalReach, prevReach),
    impressionsDelta: calcDelta(totalImpressions, prevImpressions),
    interactionsDelta: calcDelta(totalInteractions, prevInteractions),
    engagementRateDelta: calcDelta(overallEngagementRate, prevEngagementRate),
    followersDelta: calcDelta(followersGained, prevFollowers),
  };
}

/**
 * Aggregate metrics by day for time-series charts (Engagement over time & Reach over time)
 */
export function aggregateMetricsByDay(posts: SocialPost[]): DailyAggregatedMetric[] {
  const map = new Map<string, {
    reach: number;
    impressions: number;
    likes: number;
    comments: number;
    shares: number;
    saves: number;
    followerGrowth: number;
    postCount: number;
  }>();

  for (const post of posts) {
    const dateKey = post.publishedAt.split('T')[0];
    const existing = map.get(dateKey) || {
      reach: 0,
      impressions: 0,
      likes: 0,
      comments: 0,
      shares: 0,
      saves: 0,
      followerGrowth: 0,
      postCount: 0,
    };

    existing.reach += post.metrics.reach;
    existing.impressions += post.metrics.impressions;
    existing.likes += post.metrics.likes;
    existing.comments += post.metrics.comments;
    existing.shares += post.metrics.shares;
    existing.saves += post.metrics.saves;
    existing.followerGrowth += post.metrics.followerGrowth;
    existing.postCount += 1;

    map.set(dateKey, existing);
  }

  const result: DailyAggregatedMetric[] = [];
  // Sort chronological
  const sortedDates = Array.from(map.keys()).sort();

  for (const date of sortedDates) {
    const item = map.get(date)!;
    const interactions = item.likes + item.comments + item.shares + item.saves;
    const avgEngagementRate = calculateEngagementRate(item.likes, item.comments, item.shares, item.saves, item.reach);

    result.push({
      date,
      reach: item.reach,
      impressions: item.impressions,
      interactions,
      likes: item.likes,
      comments: item.comments,
      shares: item.shares,
      saves: item.saves,
      followerGrowth: item.followerGrowth,
      avgEngagementRate,
      postCount: item.postCount,
    });
  }

  return result;
}

/**
 * Breakdown by Content Format (Reels, Carousels, Images, etc.)
 */
export interface FormatPerformance {
  format: ContentFormat;
  label: string;
  count: number;
  totalReach: number;
  totalInteractions: number;
  avgEngagementRate: number;
  avgSaves: number;
}

export function aggregateByFormat(posts: SocialPost[]): FormatPerformance[] {
  const formatMap = new Map<ContentFormat, {
    count: number;
    totalReach: number;
    totalLikes: number;
    totalComments: number;
    totalShares: number;
    totalSaves: number;
  }>();

  for (const post of posts) {
    const existing = formatMap.get(post.format) || {
      count: 0,
      totalReach: 0,
      totalLikes: 0,
      totalComments: 0,
      totalShares: 0,
      totalSaves: 0,
    };

    existing.count += 1;
    existing.totalReach += post.metrics.reach;
    existing.totalLikes += post.metrics.likes;
    existing.totalComments += post.metrics.comments;
    existing.totalShares += post.metrics.shares;
    existing.totalSaves += post.metrics.saves;

    formatMap.set(post.format, existing);
  }

  const labels: Record<ContentFormat, string> = {
    reel: 'Reels / Short Video',
    carousel: 'Carousels',
    image: 'Single Images',
    video: 'Long-form Video',
    story: 'Stories',
  };

  const results: FormatPerformance[] = [];

  for (const [format, data] of formatMap.entries()) {
    const interactions = data.totalLikes + data.totalComments + data.totalShares + data.totalSaves;
    const avgEng = calculateEngagementRate(data.totalLikes, data.totalComments, data.totalShares, data.totalSaves, data.totalReach);
    const avgSaves = data.count > 0 ? Math.round(data.totalSaves / data.count) : 0;

    results.push({
      format,
      label: labels[format] || format,
      count: data.count,
      totalReach: data.totalReach,
      totalInteractions: interactions,
      avgEngagementRate: avgEng,
      avgSaves,
    });
  }

  return results.sort((a, b) => b.totalReach - a.totalReach);
}

/**
 * Convert filtered posts into a clean, sanitized CSV string and trigger download
 */
export function exportPostsToCSV(posts: SocialPost[], filename = 'socialpulse-analytics.csv'): void {
  const headers = [
    'Post ID',
    'Platform',
    'Published Date',
    'Format',
    'Caption',
    'Reach',
    'Impressions',
    'Likes',
    'Comments',
    'Shares',
    'Saves',
    'Followers Gained',
    'Engagement Rate (%)',
  ];

  const escapeCell = (val: string | number | undefined) => {
    if (val === undefined || val === null) return '""';
    const str = String(val).replace(/"/g, '""');
    return `"${str}"`;
  };

  const rows = posts.map((p) => [
    escapeCell(p.id),
    escapeCell(p.platform),
    escapeCell(p.publishedAt.split('T')[0]),
    escapeCell(p.format),
    escapeCell(p.caption),
    escapeCell(p.metrics.reach),
    escapeCell(p.metrics.impressions),
    escapeCell(p.metrics.likes),
    escapeCell(p.metrics.comments),
    escapeCell(p.metrics.shares),
    escapeCell(p.metrics.saves),
    escapeCell(p.metrics.followerGrowth),
    escapeCell(p.metrics.engagementRate),
  ]);

  const csvContent = [headers.join(','), ...rows.map((r) => r.join(','))].join('\n');

  if (typeof window !== 'undefined') {
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    const url = URL.createObjectURL(blob);
    link.setAttribute('href', url);
    link.setAttribute('download', filename);
    link.style.visibility = 'hidden';
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }
}
