import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function GET(
  req: NextRequest,
  { params }: { params: Promise<{ analysisId: string }> }
) {
  try {
    const { analysisId } = await params;
    const token = req.headers.get('x-job-token') || req.nextUrl.searchParams.get('token') || '';
    const cookie = req.headers.get('cookie');
    const qs = token ? `?token=${encodeURIComponent(token)}` : '';
    const headers: Record<string, string> = {};
    if (token) headers['X-Job-Token'] = token;
    if (cookie) headers['Cookie'] = cookie;
    const res = await proxyFetch(`/api/analysis/jobs/${encodeURIComponent(analysisId)}${qs}`, {
      headers,
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to check analysis job status.' },
      { status: 503 }
    );
  }
}
