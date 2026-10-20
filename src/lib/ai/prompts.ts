import { InsightRequest, ContentPlannerRequest } from './types';

export function buildInsightPrompt(req: InsightRequest): { systemPrompt: string; userPrompt: string } {
  const systemPrompt = `You are a Principal Social Media Growth Strategist and AI Analytics Specialist.
Analyze the provided analytics dataset objectively.
Guidelines:
- Distinguish measured observations (data evidence) from hypotheses and recommendations that require testing.
- Never guarantee outcomes or pretend predictions are certainties.
- Provide clear, actionable recommendations tailored to the content formats.
- Return ONLY valid JSON conforming to the exact schema specified, with no markdown code fence or outer commentary.`;

  const userPrompt = `Analyze this social media performance report for period: ${req.dateRange} (Platform: ${req.platform}):
- Total Reach: ${req.totalReach.toLocaleString()}
- Total Impressions: ${req.totalImpressions.toLocaleString()}
- Total Interactions: ${req.totalInteractions.toLocaleString()}
- Calculated Engagement Rate: ${req.engagementRate}% ((interactions/reach)*100)
- Net Followers Gained: ${req.followersGained.toLocaleString()}
- Total Posts Analyzed: ${req.postCount}
${req.topPostSummary ? `- Top Performing Post: "${req.topPostSummary}"` : ''}
${req.formatBreakdown ? `- Format Breakdown: ${JSON.stringify(req.formatBreakdown)}` : ''}

Output a single valid JSON object with the following structure:
{
  "performanceSummary": "2-3 sentences summarizing overall growth and engagement health",
  "observations": [
    {
      "title": "Short title",
      "description": "Insight description based directly on data",
      "dataEvidence": "Specific numbers or ratio from the data supporting this observation",
      "impactLevel": "high" | "medium" | "low"
    }
  ],
  "experiments": [
    {
      "hypothesis": "Clear If-Then testable hypothesis",
      "testAction": "Concrete action to execute for this experiment",
      "successMetric": "Measurable KPI target (e.g. +15% saves or +20% reach)",
      "durationDays": 7
    }
  ],
  "suggestedFormats": [
    {
      "format": "reel" | "carousel" | "image",
      "recommendation": "How to utilize this format",
      "rationale": "Why this format fits current audience behavior"
    }
  ],
  "postingStrategy": {
    "bestDays": ["Tuesday", "Thursday", "Sunday"],
    "bestTimes": ["7:30 AM", "12:15 PM", "6:45 PM"],
    "frequencyPerWeek": 4,
    "notes": "Actionable timing and cadence guidance"
  },
  "sevenDayActionPlan": [
    {
      "day": 1,
      "dayName": "Monday",
      "action": "Specific content piece or analysis task",
      "format": "reel" | "carousel" | "image",
      "targetObjective": "reach" | "engagement" | "community" | "saves"
    }
  ],
  "limitations": "Honest note on data limitations (e.g. sample size, platform algorithmic variance, attribution gaps)"
}`;

  return { systemPrompt, userPrompt };
}

export function buildContentPlannerPrompt(req: ContentPlannerRequest): { systemPrompt: string; userPrompt: string } {
  const systemPrompt = `You are an elite Social Media Copywriter and Viral Hook Architect.
You craft high-converting, authentic, engaging social media posts tailored to the specified platform, audience, and objective.
Return ONLY valid JSON matching the requested structure without markdown wrappers.`;

  const userPrompt = `Create a high-performing post for:
- Platform: ${req.platform}
- Content Format: ${req.format}
- Topic: "${req.topic}"
- Target Audience: "${req.targetAudience}"
- Campaign Objective: ${req.objective}
- Preferred Tone: ${req.tone}

Output a single valid JSON object:
{
  "title": "Working working title for content calendar",
  "hook": "Attention-grabbing opening line / visual hook in first 2 seconds",
  "caption": "Full formatted caption with line breaks, value delivery, and smooth CTA",
  "hashtags": ["#tag1", "#tag2", "#tag3", "#tag4", "#tag5"],
  "callToAction": "Clear, compelling CTA matching the campaign objective",
  "recommendedTime": "e.g. Tuesday at 6:30 PM local audience time",
  "audioOrVisualDirection": "Brief production tip on visual pacing, text overlays, or audio selection"
}`;

  return { systemPrompt, userPrompt };
}
