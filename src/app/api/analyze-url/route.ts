import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(req: NextRequest) {
  try {
    const body = await req.json();
    if (!body?.url || typeof body.url !== 'string') {
      return NextResponse.json({ error: true, detail: 'URL is required.' }, { status: 400 });
    }

    const cookie = req.headers.get('cookie');
    const res = await proxyFetch('/api/analyze-url', {
      method: 'POST',
      headers: cookie ? { Cookie: cookie } : undefined,
      body: JSON.stringify({ url: body.url.trim() })
    });

    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch (error: any) {
    return NextResponse.json(
      {
        error: true,
        detail: `Failed to connect to TRENDVEX Spring Boot backend. Ensure the Java backend server is running on port 8000 (mvn spring-boot:run).`
      },
      { status: 503 }
    );
  }
}
