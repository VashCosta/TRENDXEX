import { NextRequest, NextResponse } from 'next/server';

export const dynamic = 'force-dynamic';

const BACKEND_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

const ALLOWED_SUBPATHS = new Set([
  'config',
  'email-health',
  'me',
  'register',
  'verify-otp',
  'resend-otp',
  'login',
  'login-otp/request',
  'login-otp/verify',
  'forgot-password',
  'reset-password',
  'change-password',
  'delete-account-request',
  'logout',
  'google/start',
  'google/callback',
]);

async function forwardAuth(
  req: NextRequest,
  context: { params: Promise<{ path: string[] }> },
  method: 'GET' | 'POST'
) {
  const { path } = await context.params;
  const subPath = (path || []).join('/');
  if (!ALLOWED_SUBPATHS.has(subPath)) {
    return NextResponse.json({ detail: 'Invalid auth endpoint.' }, { status: 404 });
  }

  const targetUrl = `${BACKEND_URL}/api/auth/${subPath}${req.nextUrl.search}`;
  const headers: Record<string, string> = {};
  const cookie = req.headers.get('cookie');
  if (cookie) headers['Cookie'] = cookie;
  const ua = req.headers.get('user-agent');
  if (ua) headers['User-Agent'] = ua;

  let body: string | undefined;
  if (method === 'POST') {
    headers['Content-Type'] = 'application/json';
    body = await req.text();
  }

  try {
    const upstream = await fetch(targetUrl, {
      method,
      headers,
      body,
      redirect: 'manual',
      cache: 'no-store',
      signal: AbortSignal.timeout(12000),
    });

    const outHeaders = new Headers();
    const setCookies =
      typeof upstream.headers.getSetCookie === 'function'
        ? upstream.headers.getSetCookie()
        : upstream.headers.get('set-cookie')
          ? [upstream.headers.get('set-cookie') as string]
          : [];
    for (const sc of setCookies) {
      outHeaders.append('Set-Cookie', sc);
    }

    const location = upstream.headers.get('location');
    if (location && upstream.status >= 300 && upstream.status < 400) {
      outHeaders.set('Location', location);
      return new NextResponse(null, { status: upstream.status, headers: outHeaders });
    }

    const contentType = upstream.headers.get('content-type') || 'application/json';
    outHeaders.set('Content-Type', contentType);
    const text = await upstream.text();
    return new NextResponse(text, { status: upstream.status, headers: outHeaders });
  } catch {
    return NextResponse.json(
      { detail: 'Unable to reach TRENDVEX authentication service.' },
      { status: 503 }
    );
  }
}

export async function GET(req: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return forwardAuth(req, context, 'GET');
}

export async function POST(req: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return forwardAuth(req, context, 'POST');
}
