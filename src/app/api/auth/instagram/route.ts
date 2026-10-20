import { NextRequest, NextResponse } from 'next/server';
import { generateOAuthState, buildInstagramAuthUrl } from '@/lib/instagram/api';
import { getSystemStatus } from '@/lib/supabase/status';

export async function GET(req: NextRequest) {
  const status = getSystemStatus();

  if (!status.metaConfigured) {
    // Redirect to connections page with explanation if not configured
    const url = new URL('/connections?error=meta_not_configured', req.url);
    return NextResponse.redirect(url);
  }

  const stateToken = generateOAuthState('demo_user');
  const authUrl = buildInstagramAuthUrl(stateToken);

  return NextResponse.redirect(authUrl);
}
