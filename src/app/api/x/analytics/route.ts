import { NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET() {
  try {
    const res = await proxyFetch('/api/x/analytics');
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Failed to fetch X analytics from Spring Boot backend.' },
      { status: 503 }
    );
  }
}
