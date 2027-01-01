import { NextRequest, NextResponse } from 'next/server';

const TRENDVEX_API_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

export async function GET(request: NextRequest) {
  const cookie = request.headers.get('cookie');
  try {
    const res = await fetch(`${TRENDVEX_API_URL}/api/x/export/csv`, {
      headers: cookie ? { Cookie: cookie } : undefined,
      cache: 'no-store',
    });
    const csv = await res.text();
    return new NextResponse(csv, {
      status: res.status,
      headers: {
        'Content-Type': res.headers.get('content-type') || 'text/csv; charset=UTF-8',
        'Content-Disposition': 'attachment; filename="trendvex-x-analytics.csv"',
      },
    });
  } catch {
    return new NextResponse('Unable to export CSV right now.', { status: 502 });
  }
}
