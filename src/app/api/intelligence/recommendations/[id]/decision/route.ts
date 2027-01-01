import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(
  req: NextRequest,
  { params }: { params: Promise<{ id: string }> }
) {
  try {
    const { id } = await params;
    const rawBody = await req.text();
    const res = await proxyFetch(`/api/intelligence/recommendations/${id}/decision`, {
      method: 'POST',
      body: rawBody || '{}',
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to persist recommendation decision.' },
      { status: 503 }
    );
  }
}
