import { NextRequest } from 'next/server';

const BACKEND_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

export async function GET(
  req: NextRequest,
  { params }: { params: Promise<{ analysisId: string }> }
) {
  const { analysisId } = await params;
  const token = req.headers.get('x-job-token') || req.nextUrl.searchParams.get('token') || '';
  const qs = token ? `?token=${encodeURIComponent(token)}` : '';
  const target = `${BACKEND_URL}/api/analysis/jobs/${encodeURIComponent(analysisId)}/stream${qs}`;

  try {
    const cookie = req.headers.get('cookie');
    const upstream = await fetch(target, {
      headers: {
        Accept: 'text/event-stream',
        ...(token ? { 'X-Job-Token': token } : {}),
        ...(cookie ? { Cookie: cookie } : {}),
      },
      cache: 'no-store',
    });

    if (!upstream.ok || !upstream.body) {
      return new Response(
        JSON.stringify({ detail: 'Unable to open analysis event stream.' }),
        { status: upstream.status, headers: { 'Content-Type': 'application/json' } }
      );
    }

    return new Response(upstream.body, {
      status: 200,
      headers: {
        'Content-Type': 'text/event-stream',
        'Cache-Control': 'no-cache, no-transform',
        Connection: 'keep-alive',
      },
    });
  } catch {
    return new Response(
      JSON.stringify({ detail: 'Analysis stream unavailable.' }),
      { status: 503, headers: { 'Content-Type': 'application/json' } }
    );
  }
}
