import { NextRequest, NextResponse } from 'next/server';
import { ContentPlannerRequestSchema } from '@/lib/ai/types';
import { generateContentPlannerCopy } from '@/lib/ai/service';

export async function POST(req: NextRequest) {
  try {
    const json = await req.json();
    const parseResult = ContentPlannerRequestSchema.safeParse(json);

    if (!parseResult.success) {
      return NextResponse.json(
        {
          error: 'VALIDATION_ERROR',
          message: 'Invalid request payload for content generation.',
          details: parseResult.error.format(),
        },
        { status: 400 }
      );
    }

    const result = await generateContentPlannerCopy(parseResult.data);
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
      { error: 'CONTENT_GEN_ERROR', message: errorMsg },
      { status: 500 }
    );
  }
}
