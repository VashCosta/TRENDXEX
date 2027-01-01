import { NextRequest, NextResponse } from 'next/server';
import { ContentPlannerRequestSchema } from '@/lib/ai/types';
import { generateContentPlannerCopy } from '@/lib/ai/service';
import { proxyFetch } from '@/lib/api-client';

function sanitizeDraft(raw: Record<string, unknown>) {
  return {
    title: typeof raw.title === 'string' ? raw.title : '',
    hook: typeof raw.hook === 'string' ? raw.hook : '',
    caption: typeof raw.caption === 'string' ? raw.caption : '',
    hashtags: Array.isArray(raw.hashtags) ? raw.hashtags.map(String) : [],
    callToAction: typeof raw.callToAction === 'string' ? raw.callToAction : '',
    recommendedTime: typeof raw.recommendedTime === 'string' ? raw.recommendedTime : '',
    audioOrVisualDirection: typeof raw.audioOrVisualDirection === 'string' ? raw.audioOrVisualDirection : '',
    qualityLabel: typeof raw.qualityLabel === 'string' ? raw.qualityLabel : 'Smart Draft Ready',
    generatedAt: typeof raw.generatedAt === 'string' ? raw.generatedAt : new Date().toISOString(),
  };
}

export async function POST(req: NextRequest) {
  try {
    const json = await req.json();
    const parseResult = ContentPlannerRequestSchema.safeParse(json);

    if (!parseResult.success) {
      return NextResponse.json(
        {
          error: 'VALIDATION_ERROR',
          message: 'Please check your creative brief fields and try again.',
          details: parseResult.error.format(),
        },
        { status: 400 }
      );
    }

    // 1. Prefer unified Spring Boot backend intelligence pipeline
    try {
      const backendRes = await proxyFetch('/api/ai/studio/generate-content', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(parseResult.data),
      });
      if (backendRes.ok) {
        const payload = await backendRes.json();
        if (payload?.success && payload?.data) {
          return NextResponse.json({
            success: true,
            data: sanitizeDraft(payload.data as Record<string, unknown>),
          });
        }
      }
    } catch {
      // Fall through cleanly to local human-friendly draft builder
    }

    const result = await generateContentPlannerCopy(parseResult.data);
    return NextResponse.json({
      success: true,
      data: sanitizeDraft(result as unknown as Record<string, unknown>),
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
      { error: 'CONTENT_GEN_ERROR', message: 'We could not generate that draft right now. Please try again.' },
      { status: 500 }
    );
  }
}
