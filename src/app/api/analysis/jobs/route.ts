import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(req: NextRequest) {
  try {
    const rawBody = await req.text();
    const cookie = req.headers.get('cookie');
    const res = await proxyFetch('/api/analysis/jobs', {
      method: 'POST',
      headers: cookie ? { Cookie: cookie } : undefined,
      body: rawBody || '{}',
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to submit analysis job to backend.' },
      { status: 503 }
    );
  }
}
