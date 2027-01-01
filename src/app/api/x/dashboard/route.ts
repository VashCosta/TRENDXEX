import { NextRequest, NextResponse } from 'next/server';

const BACKEND_BASE = process.env.BACKEND_URL || 'http://127.0.0.1:8000';

export async function GET(request: NextRequest) {
  const refresh = request.nextUrl.searchParams.get('refresh') === 'true' ? 'true' : 'false';
  try {
    const res = await fetch(`${BACKEND_BASE}/api/x/dashboard?refresh=${refresh}`, {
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
