import { NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET() {
  try {
    const res = await proxyFetch('/api/intelligence/operations');
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to fetch operational telemetry.' },
      { status: 503 }
    );
  }
}
