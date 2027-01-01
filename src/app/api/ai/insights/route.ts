import { NextRequest, NextResponse } from 'next/server';
import { InsightRequestSchema } from '@/lib/ai/types';
import { generateAIInsights } from '@/lib/ai/service';
import { proxyFetch } from '@/lib/api-client';

function sanitizeInsights(raw: Record<string, unknown>) {
  return {
    performanceSummary: raw.performanceSummary ?? '',
    observations: Array.isArray(raw.observations) ? raw.observations : [],
    experiments: Array.isArray(raw.experiments) ? raw.experiments : [],
    suggestedFormats: Array.isArray(raw.suggestedFormats) ? raw.suggestedFormats : [],
    postingStrategy: raw.postingStrategy ?? null,
    sevenDayActionPlan: Array.isArray(raw.sevenDayActionPlan) ? raw.sevenDayActionPlan : [],
    limitations: raw.limitations ?? '',
    qualityLabel: 'TRENDVEX Intelligence',
    generatedAt: typeof raw.generatedAt === 'string' ? raw.generatedAt : new Date().toISOString(),
  };
}

export async function POST(req: NextRequest) {
  try {
    const json = await req.json();
    const parseResult = InsightRequestSchema.safeParse(json);

    if (!parseResult.success) {
      return NextResponse.json(
        {
          error: 'VALIDATION_ERROR',
          message: 'Please provide valid performance details to generate insights.',
          details: parseResult.error.format(),
        },
        { status: 400 }
      );
    }

    // 1. Prefer unified Spring Boot backend intelligence pipeline
    try {
      const backendRes = await proxyFetch('/api/ai/studio/insights', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(parseResult.data),
      });
      if (backendRes.ok) {
        const payload = await backendRes.json();
        if (payload?.success && payload?.data) {
          return NextResponse.json({
            success: true,
            data: sanitizeInsights(payload.data as Record<string, unknown>),
          });
        }
      }
    } catch {
      // Fall through cleanly to local human-friendly builder
    }

    const result = await generateAIInsights(parseResult.data);
    return NextResponse.json({
      success: true,
      data: sanitizeInsights(result as unknown as Record<string, unknown>),
    });
  } catch (err: unknown) {
    const errorMsg = err instanceof Error ? err.message : String(err);

    if (errorMsg.includes('DAILY_LIMIT_EXCEEDED')) {
      return NextResponse.json(
        { error: 'RATE_LIMIT_EXCEEDED', message: errorMsg },
        { status: 429 }
      );
    }

    return NextResponse.json(
      { error: 'AI_PROCESSING_ERROR', message: 'Unable to generate insights right now. Please try again.' },
      { status: 500 }
    );
  }
}
