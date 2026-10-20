import { NextRequest, NextResponse } from 'next/server';
import {
  verifyOAuthState,
  exchangeCodeForAccessToken,
  getLongLivedToken,
  fetchUserInstagramAccounts,
} from '@/lib/instagram/api';
import { getSupabaseServerClient } from '@/lib/supabase/server';

export async function GET(req: NextRequest) {
  const { searchParams } = new URL(req.url);
  const code = searchParams.get('code');
  const state = searchParams.get('state');
  const error = searchParams.get('error');
  const errorDescription = searchParams.get('error_description');

  if (error) {
    console.error('[Meta OAuth Error]', error, errorDescription);
    const redirectUrl = new URL(`/connections?error=${encodeURIComponent(errorDescription || error)}`, req.url);
    return NextResponse.redirect(redirectUrl);
  }

  if (!state || !code) {
    const redirectUrl = new URL('/connections?error=missing_oauth_parameters', req.url);
    return NextResponse.redirect(redirectUrl);
  }

  // Verify CSRF state token
  const statePayload = verifyOAuthState(state);
  if (!statePayload) {
    const redirectUrl = new URL('/connections?error=invalid_or_expired_state', req.url);
    return NextResponse.redirect(redirectUrl);
  }

  try {
    // 1. Exchange short-lived token
    const { accessToken: shortToken } = await exchangeCodeForAccessToken(code);

    // 2. Upgrade to 60-day long-lived token
    const longToken = await getLongLivedToken(shortToken);

    // 3. Fetch user connected Instagram Professional accounts
    const pages = await fetchUserInstagramAccounts(longToken);

    // 4. Save to Supabase if configured
    const supabase = getSupabaseServerClient();
    if (supabase) {
      for (const page of pages) {
        if (page.instagram_business_account) {
          const igAcc = page.instagram_business_account;
          await supabase.from('connected_accounts').upsert({
            user_id: statePayload.userId,
            platform: 'instagram',
            platform_account_id: igAcc.id,
            account_username: igAcc.username || page.name,
            account_name: igAcc.name || page.name,
            profile_picture_url: igAcc.profile_picture_url,
            access_token: page.access_token,
            is_active: true,
          }, { onConflict: 'user_id,platform,platform_account_id' });
        }
      }
    }

    const successUrl = new URL('/connections?status=connected&provider=instagram', req.url);
    return NextResponse.redirect(successUrl);
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : String(err);
    console.error('[OAuth Exchange Error]', msg);
    const errUrl = new URL(`/connections?error=${encodeURIComponent(msg)}`, req.url);
    return NextResponse.redirect(errUrl);
  }
}
