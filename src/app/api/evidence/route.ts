import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET(req: NextRequest) {
  try {
    const search = req.nextUrl.search || '';
    const res = await proxyFetch(`/api/evidence${search}`);
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to fetch evidence ledger.' },
      { status: 503 }
    );
  }
}
