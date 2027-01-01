import { NextResponse } from 'next/server';

const BACKEND_BASE = process.env.BACKEND_URL || 'http://127.0.0.1:8000';

export async function GET() {
  try {
    const res = await fetch(`${BACKEND_BASE}/api/x/export/csv`, { cache: 'no-store' });
    const csv = await res.text();
    return new NextResponse(csv, {
      status: res.status,
      headers: {
        'Content-Type': 'text/csv; charset=UTF-8',
        'Content-Disposition': 'attachment; filename="trendvex-x-analytics.csv"',
      },
    });
  } catch {
    return new NextResponse('Unable to export CSV right now.', { status: 502 });
  }
}
