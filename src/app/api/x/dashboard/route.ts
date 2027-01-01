import { NextRequest, NextResponse } from 'next/server';

const TRENDVEX_API_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

export async function GET(request: NextRequest) {
  const refresh = request.nextUrl.searchParams.get('refresh') === 'true' ? 'true' : 'false';
  const cookie = request.headers.get('cookie');
  try {
    const res = await fetch(`${TRENDVEX_API_URL}/api/x/dashboard?refresh=${refresh}`, {
      headers: cookie ? { Cookie: cookie } : undefined,
      cache: 'no-store',
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { detail: 'Unable to reach TRENDVEX backend for X analytics dashboard.' },
      { status: 502 }
    );
  }
}
