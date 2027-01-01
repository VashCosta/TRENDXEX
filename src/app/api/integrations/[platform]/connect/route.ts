import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(
  req: NextRequest,
  { params }: { params: Promise<{ platform: string }> }
) {
  try {
    const { platform } = await params;
    const rawBody = await req.text();
    const res = await proxyFetch(`/api/integrations/${platform}/connect`, {
      method: 'POST',
      body: rawBody || '{}',
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Failed to connect integration via Spring Boot backend.' },
      { status: 503 }
    );
  }
}
