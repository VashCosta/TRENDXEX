import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET(req: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  try {
    const { id } = await params;
    const cookie = req.headers.get('cookie');
    const res = await proxyFetch(`/api/analyses/${id}`, {
      headers: cookie ? { Cookie: cookie } : undefined,
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch (error: any) {
    return NextResponse.json(
      { error: true, detail: 'Failed to communicate with Spring Boot backend.' },
      { status: 503 }
    );
  }
}

export async function DELETE(req: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  try {
    const { id } = await params;
    const cookie = req.headers.get('cookie');
    const res = await proxyFetch(`/api/analyses/${id}`, {
      method: 'DELETE',
      headers: cookie ? { Cookie: cookie } : undefined,
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch (error: any) {
    return NextResponse.json(
      { error: true, detail: 'Failed to communicate with Spring Boot backend.' },
      { status: 503 }
    );
  }
}
