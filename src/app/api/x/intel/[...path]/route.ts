import { NextRequest, NextResponse } from 'next/server';

const TRENDVEX_API_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

const ALLOWED_PREFIXES = new Set([
  'overview',
  'providers',
  'import',
  'competitors',
  'advisor',
  'strategy',
  'export',
]);

function buildTargetUrl(pathSegments: string[], search: string): string | null {
  if (!pathSegments.length || !ALLOWED_PREFIXES.has(pathSegments[0])) {
    return null;
  }
  if (pathSegments[0] === 'export' && pathSegments[1]?.toLowerCase() === 'pdf') {
    return null;
  }
  const encoded = pathSegments.map((seg) => {
    if (!seg || seg === '.' || seg === '..' || seg.includes('\\')) {
      return null;
    }
    return encodeURIComponent(seg);
  });
  if (encoded.some((s) => s === null)) {
    return null;
  }
  return `${TRENDVEX_API_URL}/api/x/intel/${encoded.join('/')}${search}`;
}

async function proxyRequest(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> },
  method: 'GET' | 'POST' | 'DELETE'
) {
  const { path } = await context.params;
  const targetUrl = buildTargetUrl(path ?? [], request.nextUrl.search);
  if (!targetUrl) {
    return NextResponse.json({ detail: 'Invalid X intelligence endpoint path.' }, { status: 400 });
  }

  try {
    const headers: Record<string, string> = {};
    const cookie = request.headers.get('cookie');
    if (cookie) headers['Cookie'] = cookie;
    const ua = request.headers.get('user-agent');
    if (ua) headers['User-Agent'] = ua;
    let body: string | undefined;

    if (method === 'POST') {
      headers['Content-Type'] = request.headers.get('content-type') || 'application/json';
      body = await request.text();
    }

    const res = await fetch(targetUrl, {
      method,
      headers,
      body,
      cache: 'no-store',
    });

    const contentType = res.headers.get('content-type') || 'application/json';
    const contentDisposition = res.headers.get('content-disposition');

    if (contentType.includes('application/pdf') || contentType.includes('text/csv')) {
      const buffer = await res.arrayBuffer();
      const responseHeaders = new Headers();
      responseHeaders.set('Content-Type', contentType);
      if (contentDisposition) {
        responseHeaders.set('Content-Disposition', contentDisposition);
      }
      return new NextResponse(buffer, {
        status: res.status,
        headers: responseHeaders,
      });
    }

    const text = await res.text();
    return new NextResponse(text, {
      status: res.status,
      headers: {
        'Content-Type': contentType,
      },
    });
  } catch {
    return NextResponse.json(
      { detail: 'Unable to reach TRENDVEX backend for X Intelligence Engine.' },
      { status: 502 }
    );
  }
}

export async function GET(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  return proxyRequest(request, context, 'GET');
}

export async function POST(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  return proxyRequest(request, context, 'POST');
}

export async function DELETE(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  return proxyRequest(request, context, 'DELETE');
}
