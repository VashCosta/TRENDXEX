import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET(req: NextRequest) {
  try {
    const search = req.nextUrl.search || '';
    const res = await proxyFetch(`/api/dashboard/overview${search}`);
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Failed to fetch dashboard overview from Spring Boot backend.' },
      { status: 503 }
    );
  }
}
