import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET(req: NextRequest) {
  try {
    const { searchParams } = new URL(req.url);
    const limit = searchParams.get('limit') || '50';
    const cookie = req.headers.get('cookie');

    const res = await proxyFetch(`/api/analyses?limit=${limit}`, {
      headers: cookie ? { Cookie: cookie } : undefined,
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch (error: any) {
    return NextResponse.json(
      {
        error: true,
        detail: 'Spring Boot backend unavailable. Ensure the backend server is running.'
      },
      { status: 503 }
    );
  }
}
