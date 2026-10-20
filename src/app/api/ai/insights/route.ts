import { NextRequest, NextResponse } from 'next/server';
import { InsightRequestSchema } from '@/lib/ai/types';
import { generateAIInsights } from '@/lib/ai/service';

export async function POST(req: NextRequest) {
  try {
    const json = await req.json();
    const parseResult = InsightRequestSchema.safeParse(json);

    if (!parseResult.success) {
      return NextResponse.json(
        {
          error: 'VALIDATION_ERROR',
          message: 'Invalid request payload for AI insights.',
          details: parseResult.error.format(),
        },
        { status: 400 }
      );
    }

    const result = await generateAIInsights(parseResult.data);
    return NextResponse.json({ success: true, data: result });
  } catch (err: unknown) {
    const errorMsg = err instanceof Error ? err.message : String(err);

    if (errorMsg.includes('DAILY_LIMIT_EXCEEDED')) {
      return NextResponse.json(
        { error: 'RATE_LIMIT_EXCEEDED', message: errorMsg },
        { status: 429 }
      );
    }

    return NextResponse.json(
      { error: 'AI_PROCESSING_ERROR', message: errorMsg },
      { status: 500 }
    );
  }
}
