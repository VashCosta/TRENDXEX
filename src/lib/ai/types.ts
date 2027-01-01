import { z } from 'zod';
import { ContentFormat, Platform } from '../types';

export const InsightRequestSchema = z.object({
  dateRange: z.enum(['7d', '14d', '30d', '90d', 'all']).default('30d'),
  platform: z.enum(['all', 'instagram', 'tiktok', 'youtube', 'facebook', 'x']).default('all'),
  totalReach: z.number().nonnegative(),
  totalImpressions: z.number().nonnegative(),
  totalInteractions: z.number().nonnegative(),
  engagementRate: z.number().nonnegative(),
  followersGained: z.number(),
  postCount: z.number().int().nonnegative(),
  topPostSummary: z.string().max(500).optional(),
  formatBreakdown: z.array(z.object({
    format: z.string(),
    count: z.number(),
    reach: z.number(),
    engagementRate: z.number(),
  })).optional(),
});

export type InsightRequest = z.infer<typeof InsightRequestSchema>;

export const ContentPlannerRequestSchema = z.object({
  platform: z.enum(['instagram', 'tiktok', 'youtube', 'facebook', 'x']).default('youtube'),
  format: z.enum(['reel', 'carousel', 'image', 'video', 'story']).default('reel'),
  topic: z.string().min(3).max(300),
  targetAudience: z.string().min(3).max(300),
  objective: z.enum(['reach', 'engagement', 'leads', 'community', 'sales']).default('reach'),
  tone: z.enum(['educational', 'inspirational', 'casual', 'provocative', 'direct']).default('educational'),
});

export type ContentPlannerRequest = z.infer<typeof ContentPlannerRequestSchema>;

export interface GeneratedContentResult {
  title: string;
  hook: string;
  caption: string;
  hashtags: string[];
  callToAction: string;
  recommendedTime: string;
  audioOrVisualDirection: string;
  provider: 'openai' | 'gemini' | 'demo';
  modelUsed: string;
}
