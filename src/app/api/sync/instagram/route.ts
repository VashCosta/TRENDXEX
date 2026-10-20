import { NextRequest, NextResponse } from 'next/server';
import { runInstagramSync } from '@/lib/instagram/api';

export async function POST(req: NextRequest) {
  try {
    const authHeader = req.headers.get('authorization');
    const cronSecret = process.env.CRON_SECRET;

    // Check if triggered by scheduled cron job
    const isCron = Boolean(
      cronSecret &&
      authHeader &&
      authHeader === `Bearer ${cronSecret}`
    );

    // If request contains body, parse trigger options
    let body: { userId?: string } = {};
    try {
      body = await req.json();
    } catch {
      // Body is optional
    }

    const userId = body.userId || 'demo_user';
    const result = await runInstagramSync(userId, !isCron);

    return NextResponse.json(result);
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : String(err);
    return NextResponse.json(
      {
        success: false,
        message: `Sync operation encountered an internal error: ${msg}`,
        syncedAt: new Date().toISOString(),
        mode: 'demo',
        error: msg,
      },
      { status: 500 }
    );
  }
}

// Support GET for direct Vercel Cron invocations
export async function GET(req: NextRequest) {
  const authHeader = req.headers.get('authorization');
  const cronSecret = process.env.CRON_SECRET;

  if (cronSecret && authHeader !== `Bearer ${cronSecret}`) {
    return NextResponse.json({ error: 'UNAUTHORIZED: Invalid cron secret header' }, { status: 401 });
  }

  const result = await runInstagramSync('system_cron_user', false);
  return NextResponse.json(result);
}
