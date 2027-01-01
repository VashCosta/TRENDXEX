import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export const dynamic = 'force-dynamic';

export async function POST(req: NextRequest) {
  try {
    const rawBody = await req.text();
    const res = await proxyFetch('/api/contact', {
      method: 'POST',
      body: rawBody || '{}',
      signal: AbortSignal.timeout(15000),
    });
    const text = await res.text();
    try {
      const data = JSON.parse(text);
      return NextResponse.json(data, { status: res.status });
    } catch {
      return NextResponse.json({ detail: 'Invalid response from contact service.' }, { status: 502 });
    }
  } catch {
    return NextResponse.json(
      {
        error: true,
        detail: 'Unable to submit your enquiry right now. Please ensure the backend service is available.',
      },
      { status: 503 }
    );
  }
}
