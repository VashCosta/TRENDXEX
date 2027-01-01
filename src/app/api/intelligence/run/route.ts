import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(req: NextRequest) {
  try {
    const search = req.nextUrl.search || '';
    const res = await proxyFetch(`/api/intelligence/run${search}`, { method: 'POST' });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to run intelligence analysis against backend.' },
      { status: 503 }
    );
  }
}
