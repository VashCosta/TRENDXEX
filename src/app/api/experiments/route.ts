import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET() {
  try {
    const res = await proxyFetch('/api/experiments');
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to fetch experiments.' },
      { status: 503 }
    );
  }
}

export async function POST(req: NextRequest) {
  try {
    const rawBody = await req.text();
    const res = await proxyFetch('/api/experiments', {
      method: 'POST',
      body: rawBody || '{}',
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to create experiment.' },
      { status: 503 }
    );
  }
}
