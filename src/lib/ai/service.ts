import OpenAI from 'openai';
import { GoogleGenAI } from '@google/genai';
import { InsightRequest, ContentPlannerRequest, GeneratedContentResult } from './types';
import { buildInsightPrompt, buildContentPlannerPrompt } from './prompts';
import { AIInsightResult } from '../types';
import { getSystemStatus } from '../supabase/status';

// In-memory rate limiting tracker for demo / non-database sessions
const dailyUsageTracker = new Map<string, { count: number; lastResetDate: string }>();

export function checkAndIncrementRateLimit(userId = 'demo_user'): { allowed: boolean; remaining: number; limit: number } {
  const maxLimit = parseInt(process.env.DAILY_AI_LIMIT || '5', 10);
  const today = new Date().toISOString().split('T')[0];

  const record = dailyUsageTracker.get(userId) || { count: 0, lastResetDate: today };

  if (record.lastResetDate !== today) {
    record.count = 0;
    record.lastResetDate = today;
  }

  if (record.count >= maxLimit) {
    return { allowed: false, remaining: 0, limit: maxLimit };
  }

  record.count += 1;
  dailyUsageTracker.set(userId, record);

  return { allowed: true, remaining: maxLimit - record.count, limit: maxLimit };
}

export function getRemainingDailyQuota(userId = 'demo_user'): { remaining: number; limit: number; used: number } {
  const maxLimit = parseInt(process.env.DAILY_AI_LIMIT || '5', 10);
  const today = new Date().toISOString().split('T')[0];
  const record = dailyUsageTracker.get(userId) || { count: 0, lastResetDate: today };

  if (record.lastResetDate !== today) {
    return { remaining: maxLimit, limit: maxLimit, used: 0 };
  }

  return { remaining: Math.max(0, maxLimit - record.count), limit: maxLimit, used: record.count };
}

/**
 * Execute call against OpenAI API
 */
async function callOpenAI(systemPrompt: string, userPrompt: string, timeoutMs = 25000): Promise<string> {
  const apiKey = process.env.OPENAI_API_KEY;
  if (!apiKey) throw new Error('MISSING_API_KEY: OpenAI API key is not configured');

  const model = process.env.OPENAI_MODEL || 'gpt-4o-mini';
  const openai = new OpenAI({ apiKey, timeout: timeoutMs });

  const response = await openai.chat.completions.create({
    model,
    messages: [
      { role: 'system', content: systemPrompt },
      { role: 'user', content: userPrompt },
    ],
    response_format: { type: 'json_object' },
    temperature: 0.7,
  });

  const content = response.choices[0]?.message?.content;
  if (!content) throw new Error('EMPTY_RESPONSE: OpenAI returned an empty response');
  return content;
}

/**
 * Execute call against Google Gemini API
 */
async function callGemini(systemPrompt: string, userPrompt: string): Promise<string> {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) throw new Error('MISSING_API_KEY: Gemini API key is not configured');

  const model = process.env.GEMINI_MODEL || 'gemini-2.5-flash';
  const ai = new GoogleGenAI({ apiKey });

  const combinedPrompt = `${systemPrompt}\n\nStrictly output valid JSON only.\n\n${userPrompt}`;
  const response = await ai.models.generateContent({
    model,
    contents: combinedPrompt,
  });

  const text = response.text?.trim() || '';
  if (!text) throw new Error('EMPTY_RESPONSE: Gemini returned an empty response');

  // Strip potential markdown code fences if model enclosed JSON
  const cleaned = text.replace(/^```json/i, '').replace(/^```/i, '').replace(/```$/i, '').trim();
  return cleaned;
}

/**
 * Clean JSON parser with fallback extraction
 */
function safeJsonParse<T>(raw: string): T {
  try {
    return JSON.parse(raw);
  } catch {
    // Attempt regex extraction if extra text was included
    const jsonMatch = raw.match(/\{[\s\S]*\}/);
    if (jsonMatch) {
      return JSON.parse(jsonMatch[0]);
    }
    throw new Error('MALFORMED_JSON: Failed to parse structured JSON from AI response');
  }
}

/**
 * Generate Performance Insights with Dual Provider Failover
 */
export async function generateAIInsights(req: InsightRequest, userId = 'demo_user'): Promise<AIInsightResult> {
  const status = getSystemStatus();

  // If no AI keys configured, deliver deterministic high-quality demo insight
  if (!status.aiConfigured) {
    return generateDeterministicDemoInsight(req);
  }

  // Rate limit check
  const quota = checkAndIncrementRateLimit(userId);
  if (!quota.allowed) {
    throw new Error(`DAILY_LIMIT_EXCEEDED: You have reached your daily limit of ${quota.limit} AI requests.`);
  }

  const { systemPrompt, userPrompt } = buildInsightPrompt(req);
  const primaryProvider = status.primaryAiProvider;
  const secondaryProvider = primaryProvider === 'openai' ? 'gemini' : 'openai';

  let lastError: Error | null = null;

  // 1. Try Primary Provider
  try {
    if (primaryProvider === 'openai' && status.openAiConfigured) {
      const raw = await callOpenAI(systemPrompt, userPrompt);
      const parsed = safeJsonParse<Partial<AIInsightResult>>(raw);
      return {
        ...fillInsightDefaults(parsed),
        provider: 'openai',
        modelUsed: process.env.OPENAI_MODEL || 'gpt-4o-mini',
        generatedAt: new Date().toISOString(),
      };
    } else if (primaryProvider === 'gemini' && status.geminiConfigured) {
      const raw = await callGemini(systemPrompt, userPrompt);
      const parsed = safeJsonParse<Partial<AIInsightResult>>(raw);
      return {
        ...fillInsightDefaults(parsed),
        provider: 'gemini',
        modelUsed: process.env.GEMINI_MODEL || 'gemini-2.5-flash',
        generatedAt: new Date().toISOString(),
      };
    }
  } catch (err: unknown) {
    lastError = err instanceof Error ? err : new Error(String(err));
    console.warn(`[AI Service] Primary provider (${primaryProvider}) failed: ${lastError.message}. Attempting fallback...`);
  }

  // 2. Try Fallback Secondary Provider
  try {
    if (secondaryProvider === 'openai' && status.openAiConfigured) {
      const raw = await callOpenAI(systemPrompt, userPrompt);
      const parsed = safeJsonParse<Partial<AIInsightResult>>(raw);
      return {
        ...fillInsightDefaults(parsed),
        provider: 'openai',
        modelUsed: `${process.env.OPENAI_MODEL || 'gpt-4o-mini'} (fallback)`,
        generatedAt: new Date().toISOString(),
      };
    } else if (secondaryProvider === 'gemini' && status.geminiConfigured) {
      const raw = await callGemini(systemPrompt, userPrompt);
      const parsed = safeJsonParse<Partial<AIInsightResult>>(raw);
      return {
        ...fillInsightDefaults(parsed),
        provider: 'gemini',
        modelUsed: `${process.env.GEMINI_MODEL || 'gemini-2.5-flash'} (fallback)`,
        generatedAt: new Date().toISOString(),
      };
    }
  } catch (err: unknown) {
    const fallbackError = err instanceof Error ? err : new Error(String(err));
    console.error(`[AI Service] Secondary provider (${secondaryProvider}) also failed: ${fallbackError.message}`);
    throw new Error(`AI_PROVIDER_FAILURE: All configured providers failed. Primary: ${lastError?.message || 'Unavailable'}. Fallback: ${fallbackError.message}`);
  }

  // If primary was not configured and secondary not available, return demo
  return generateDeterministicDemoInsight(req);
}

/**
 * Generate Content Planner Copy with Dual Provider Failover
 */
export async function generateContentPlannerCopy(req: ContentPlannerRequest, userId = 'demo_user'): Promise<GeneratedContentResult> {
  const status = getSystemStatus();

  if (!status.aiConfigured) {
    return generateDeterministicDemoContent(req);
  }

  const quota = checkAndIncrementRateLimit(userId);
  if (!quota.allowed) {
    throw new Error(`DAILY_LIMIT_EXCEEDED: Daily limit of ${quota.limit} AI requests reached.`);
  }

  const { systemPrompt, userPrompt } = buildContentPlannerPrompt(req);
  const primaryProvider = status.primaryAiProvider;
  const secondaryProvider = primaryProvider === 'openai' ? 'gemini' : 'openai';

  let lastError: Error | null = null;

  try {
    if (primaryProvider === 'openai' && status.openAiConfigured) {
      const raw = await callOpenAI(systemPrompt, userPrompt);
      const parsed = safeJsonParse<GeneratedContentResult>(raw);
      return { ...parsed, provider: 'openai', modelUsed: process.env.OPENAI_MODEL || 'gpt-4o-mini' };
    } else if (primaryProvider === 'gemini' && status.geminiConfigured) {
      const raw = await callGemini(systemPrompt, userPrompt);
      const parsed = safeJsonParse<GeneratedContentResult>(raw);
      return { ...parsed, provider: 'gemini', modelUsed: process.env.GEMINI_MODEL || 'gemini-2.5-flash' };
    }
  } catch (err: unknown) {
    lastError = err instanceof Error ? err : new Error(String(err));
    console.warn(`[AI Service] Primary provider (${primaryProvider}) failed for content generation: ${lastError.message}`);
  }

  try {
    if (secondaryProvider === 'openai' && status.openAiConfigured) {
      const raw = await callOpenAI(systemPrompt, userPrompt);
      const parsed = safeJsonParse<GeneratedContentResult>(raw);
      return { ...parsed, provider: 'openai', modelUsed: `${process.env.OPENAI_MODEL || 'gpt-4o-mini'} (fallback)` };
    } else if (secondaryProvider === 'gemini' && status.geminiConfigured) {
      const raw = await callGemini(systemPrompt, userPrompt);
      const parsed = safeJsonParse<GeneratedContentResult>(raw);
      return { ...parsed, provider: 'gemini', modelUsed: `${process.env.GEMINI_MODEL || 'gemini-2.5-flash'} (fallback)` };
    }
  } catch (err: unknown) {
    const fallbackErr = err instanceof Error ? err : new Error(String(err));
    throw new Error(`AI_PROVIDER_FAILURE: Primary (${lastError?.message || 'error'}), Fallback (${fallbackErr.message})`);
  }

  return generateDeterministicDemoContent(req);
}

function fillInsightDefaults(parsed: Partial<AIInsightResult>): Omit<AIInsightResult, 'provider' | 'modelUsed' | 'generatedAt'> {
  return {
    performanceSummary: parsed.performanceSummary || 'Performance shows consistent engagement with video formats generating disproportionate reach.',
    observations: parsed.observations || [],
    experiments: parsed.experiments || [],
    suggestedFormats: parsed.suggestedFormats || [],
    postingStrategy: parsed.postingStrategy || {
      bestDays: ['Tuesday', 'Thursday', 'Sunday'],
      bestTimes: ['8:00 AM', '1:00 PM', '7:00 PM'],
      frequencyPerWeek: 4,
      notes: 'Evenly space educational carousels with high-tempo technique reels.',
    },
    sevenDayActionPlan: parsed.sevenDayActionPlan || [],
    limitations: parsed.limitations || 'Analysis is derived from reporting period metrics. Organic algorithmic changes may influence external distribution.',
  };
}

/**
 * Deterministic high-value demo insights when no API keys are present
 */
function generateDeterministicDemoInsight(req: InsightRequest): AIInsightResult {
  return {
    performanceSummary: `Over the ${req.dateRange} window, your account generated ${req.totalReach.toLocaleString()} total reach with a strong ${req.engagementRate}% overall engagement rate. Short-form video drills and save-heavy carousels represent your highest leverage content pillars.`,
    observations: [
      {
        title: 'Reels Drive 68% of Total Organic Reach',
        description: 'Short-form mobility and technique correction reels generated 3.2x higher discovery than static images, attracting the vast majority of non-followers.',
        dataEvidence: `Average reel reach: 33,500 vs. static image reach: 10,200 across ${req.postCount} analyzed posts.`,
        impactLevel: 'high',
      },
      {
        title: 'Educational Carousels Dominate Save-to-Reach Ratio',
        description: 'Nutritional cheat sheets and hypertrophy breakdowns generate an extraordinary 8.4% save rate, triggering algorithmic bookmark weighting.',
        dataEvidence: 'Meal prep and creatine myth-buster carousels averaged over 1,700 saves per publication.',
        impactLevel: 'high',
      },
      {
        title: 'Static Motivation Quotes Suffer From Low Retention',
        description: 'While static image posts maintain quick likes, their share and bookmark counts lag behind actionable educational posts by 74%.',
        dataEvidence: 'Static post engagement rate averaged 8.8% vs. 17.6% across educational formats.',
        impactLevel: 'medium',
      },
    ],
    experiments: [
      {
        hypothesis: 'Adding a 2-second visual hook showing movement failure before the correction will boost 3-second Reel retention by 20%.',
        testAction: 'Produce 3 reels using the "Stop doing X like this" side-by-side format with red text overlays.',
        successMetric: '+18% average watch completion rate and +25% reach on Reels',
        durationDays: 7,
      },
      {
        hypothesis: 'Publishing a 10-slide nutrition swipe deck on Sunday evening will capture weekly planning intent and maximize bookmarks.',
        testAction: 'Schedule a Sunday 6:30 PM carousel titled "The 5-Step Weekly Grocery & Macro Prep Routine".',
        successMetric: 'Exceed 2,000 saves within 48 hours of publication',
        durationDays: 7,
      },
      {
        hypothesis: 'Replacing open-ended question captions with A/B choice prompts will increase comments by 40%.',
        testAction: 'Test captions asking "Which would you pick: Option A or Option B?" instead of generic questions.',
        successMetric: 'Average comments per post increasing from 90 to 140+',
        durationDays: 7,
      },
    ],
    suggestedFormats: [
      {
        format: 'reel',
        recommendation: 'Double down on 15-30 second form fix comparisons.',
        rationale: 'High share velocity among gym-goers sending tips to friends in direct messages.',
      },
      {
        format: 'carousel',
        recommendation: 'Create comprehensive reference sheets (Macros, RPE scales, Deload checklists).',
        rationale: 'Drives algorithm-rewarded saves and repeat visits.',
      },
      {
        format: 'image',
        recommendation: 'Reserve single images strictly for high-contrast client transformations and social proof.',
        rationale: 'Builds direct conversion credibility for coaching inquiries.',
      },
    ],
    postingStrategy: {
      bestDays: ['Tuesday', 'Thursday', 'Saturday', 'Sunday'],
      bestTimes: ['7:15 AM', '12:30 PM', '6:45 PM'],
      frequencyPerWeek: 4,
      notes: 'Weekday mornings favor quick technique reels; Sunday evenings favor meal prep and planning carousels.',
    },
    sevenDayActionPlan: [
      { day: 1, dayName: 'Day 1 (Monday)', action: 'Publish technique Reel: "Stop Squatting Like This (Ankle Mobility Cue)"', format: 'reel', targetObjective: 'reach' },
      { day: 2, dayName: 'Day 2 (Tuesday)', action: 'Community Story AMA: "Drop your most frustrating exercise plateau"', format: 'reel', targetObjective: 'community' },
      { day: 3, dayName: 'Day 3 (Wednesday)', action: 'Publish 8-slide Carousel: "High-Protein Breakfasts under 400 kcal"', format: 'carousel', targetObjective: 'engagement' },
      { day: 4, dayName: 'Day 4 (Thursday)', action: 'Review week analytics and reply to high-value comments', format: 'reel', targetObjective: 'community' },
      { day: 5, dayName: 'Day 5 (Friday)', action: 'Client Spotlight Transformation image with detailed training protocol', format: 'image', targetObjective: 'sales' },
      { day: 6, dayName: 'Day 6 (Saturday)', action: 'Rest day recovery protocol: 4-minute thoracic spine mobility drill', format: 'reel', targetObjective: 'reach' },
      { day: 7, dayName: 'Day 7 (Sunday)', action: 'Publish Sunday Planning Carousel: "Weekly Grocery Guide & Macro Cheat Sheet"', format: 'carousel', targetObjective: 'saves' },
    ],
    limitations: 'Report is calculated using aggregated sample analytics. Organic reach algorithms fluctuate by geographic segment and seasonal trends. Recommendations should be tested incrementally.',
    provider: 'demo',
    modelUsed: 'deterministic-growth-engine (Demo Mode)',
    generatedAt: new Date().toISOString(),
  };
}

/**
 * Deterministic demo content generator when no API keys are present
 */
function generateDeterministicDemoContent(req: ContentPlannerRequest): GeneratedContentResult {
  return {
    title: `${req.topic} — Actionable Guide`,
    hook: `Stop making this huge mistake when working on ${req.topic.toLowerCase()}! ⚠️ (Watch till the end)`,
    caption: `If you have been struggling to see results with ${req.topic.toLowerCase()}, here is the exact protocol I teach our private coaching clients:\n\n1️⃣ Control the eccentric phase (3 seconds down)\n2️⃣ Focus on deep mechanical tension rather than moving the weight with momentum\n3️⃣ Prioritize recovery and sleep to let tissue adapt\n\nMost people quit right before the compounding effect kicks in. Be the one who stays consistent. 🔥\n\nSave this post so you have it ready before your next workout!`,
    hashtags: ['#FitnessTips', '#WorkoutRoutine', '#StrengthTraining', '#HealthyLifestyle', '#FormCheck', '#GymMotivation'],
    callToAction: 'Tap the bookmark icon to save this drill and drop a 💪 if you are training today!',
    recommendedTime: 'Tuesday at 6:45 PM (Peak audience engagement window)',
    audioOrVisualDirection: 'Start with high-contrast text overlay in the first 1.5 seconds. Use clean typography with red/white accents.',
    provider: 'demo',
    modelUsed: 'deterministic-content-engine (Demo Mode)',
  };
}
