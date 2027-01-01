import { NextRequest, NextResponse } from 'next/server';

export const dynamic = 'force-dynamic';

const BACKEND_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

async function forwardAdmin(
  req: NextRequest,
  context: { params: Promise<{ path: string[] }> },
  method: 'GET' | 'POST'
) {
  const { path } = await context.params;
  const subPath = (path || []).join('/');
  // Strict allowlist for admin routes
  if (
    subPath !== 'enquiries' &&
    subPath !== 'outbox' &&
    !/^enquiries\/[A-Za-z0-9\-]{8,64}\/retry$/.test(subPath)
  ) {
    return NextResponse.json({ detail: 'Invalid admin endpoint.' }, { status: 404 });
  }

  const targetUrl = `${BACKEND_URL}/api/admin/${subPath}${req.nextUrl.search}`;
  const headers: Record<string, string> = {};
  const cookie = req.headers.get('cookie');
  if (cookie) headers['Cookie'] = cookie;
  const ua = req.headers.get('user-agent');
  if (ua) headers['User-Agent'] = ua;

  try {
    const upstream = await fetch(targetUrl, {
      method,
      headers,
      cache: 'no-store',
      signal: AbortSignal.timeout(12000),
    });
    const text = await upstream.text();
    try {
      const data = JSON.parse(text);
      return NextResponse.json(data, { status: upstream.status });
    } catch {
      return NextResponse.json({ detail: 'Unexpected admin backend response.' }, { status: 502 });
    }
  } catch {
    return NextResponse.json({ detail: 'Unable to reach TRENDVEX backend service.' }, { status: 503 });
  }
}

export async function GET(req: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return forwardAdmin(req, context, 'GET');
}

export async function POST(req: NextRequest, context: { params: Promise<{ path: string[] }> }) {
  return forwardAdmin(req, context, 'POST');
}
