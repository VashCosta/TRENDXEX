import { NextResponse } from 'next/server';
import { getRemainingDailyQuota } from '@/lib/ai/service';
import { getSystemStatus } from '@/lib/supabase/status';

export async function GET() {
  const quota = getRemainingDailyQuota('demo_user');
  const status = getSystemStatus();

  return NextResponse.json({
    quota,
    status,
  });
}
