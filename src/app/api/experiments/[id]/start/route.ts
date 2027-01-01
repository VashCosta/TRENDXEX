import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(
  _req: NextRequest,
  { params }: { params: Promise<{ id: string }> }
) {
  try {
    const { id } = await params;
    const res = await proxyFetch(`/api/experiments/${id}/start`, { method: 'POST' });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to start experiment.' },
      { status: 503 }
    );
  }
}
