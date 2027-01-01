import { NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET() {
  try {
    const res = await proxyFetch('/api/health');
    const data = await res.json();
    return NextResponse.json({
      status: 'healthy',
      frontend: 'Next.js App Router (Online)',
      backend: data
    });
  } catch (error: any) {
    return NextResponse.json(
      {
        status: 'degraded',
        frontend: 'Next.js App Router (Online)',
        backend: 'Spring Boot Offline or Connecting (Port 8000)'
      },
      { status: 200 }
    );
  }
}
