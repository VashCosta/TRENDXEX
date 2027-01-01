export type Platform = 'instagram' | 'tiktok' | 'youtube' | 'facebook' | 'x';

export type ContentFormat = 'reel' | 'carousel' | 'image' | 'video' | 'story';

export interface PostMetric {
  reach: number;
  impressions: number;
  likes: number;
  comments: number;
  shares: number;
  saves: number;
  followerGrowth: number;
  engagementRate: number; // Configurable: (likes + comments + shares + saves) / reach * 100
}

export interface SocialPost {
  id: string;
  platform: Platform;
  externalPostId?: string;
  caption: string;
  format: ContentFormat;
  mediaUrl?: string;
  thumbnailUrl?: string;
  permalink?: string;
  publishedAt: string; // ISO date string
  metrics: PostMetric;
}

export interface DailyAggregatedMetric {
  date: string; // YYYY-MM-DD
  reach: number;
  impressions: number;
  interactions: number; // likes + comments + shares + saves
  likes: number;
  comments: number;
  shares: number;
  saves: number;
  followerGrowth: number;
  avgEngagementRate: number;
  postCount: number;
}

export interface KPIStats {
  totalReach: number;
  totalImpressions: number;
  totalInteractions: number;
  engagementRate: number;
  followersGained: number;
  topPost: SocialPost | null;
  postCount: number;

  // Previous period comparison (% deltas)
  reachDelta: number;
  impressionsDelta: number;
  interactionsDelta: number;
  engagementRateDelta: number;
  followersDelta: number;
}

export type DateRangePreset = '7d' | '14d' | '30d' | '90d' | 'all';

export interface FilterState {
  dateRange: DateRangePreset;
  platform: Platform | 'all';
  format: ContentFormat | 'all';
  searchQuery: string;
  sortBy: 'date' | 'reach' | 'engagement' | 'likes' | 'saves';
  sortOrder: 'asc' | 'desc';
}

export interface AIInsightObservation {
  title: string;
  description: string;
  dataEvidence: string;
  impactLevel: 'high' | 'medium' | 'low';
}

export interface AIInsightExperiment {
  hypothesis: string;
  testAction: string;
  successMetric: string;
  durationDays: number;
}

export interface AIInsightResult {
  performanceSummary: string;
  observations: AIInsightObservation[];
  experiments: AIInsightExperiment[];
  suggestedFormats: {
    format: ContentFormat;
    recommendation: string;
    rationale: string;
  }[];
  postingStrategy: {
    bestDays: string[];
    bestTimes: string[];
    frequencyPerWeek: number;
    notes: string;
  };
  sevenDayActionPlan: {
    day: number;
    dayName: string;
    action: string;
    format: ContentFormat;
    targetObjective: string;
  }[];
  limitations: string;
  provider: 'openai' | 'gemini' | 'demo';
  modelUsed: string;
  generatedAt: string;
}

export interface ContentCalendarItem {
  id: string;
  title: string;
  platform: Platform;
  format: ContentFormat;
  topic: string;
  targetAudience: string;
  objective: 'reach' | 'engagement' | 'leads' | 'community' | 'sales';
  tone: 'educational' | 'inspirational' | 'casual' | 'provocative' | 'direct';
  caption: string;
  hashtags: string[];
  callToAction: string;
  scheduledFor: string; // ISO date string
  status: 'draft' | 'scheduled' | 'published';
  createdAt: string;
}

export interface ConnectionStatus {
  configured: boolean;
  name: string;
  description: string;
  status: 'connected' | 'demo' | 'error' | 'not_configured';
  lastSynced?: string;
  details?: Record<string, string | number | boolean>;
}
