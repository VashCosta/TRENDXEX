import { NextRequest, NextResponse } from 'next/server';

const BACKEND_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

export async function GET(req: NextRequest, { params }: { params: Promise<{ id: string }> }) {
  try {
    const { id } = await params;
    const { searchParams } = new URL(req.url);
    const format = searchParams.get('format') === 'pdf' ? 'pdf' : 'csv';

    const url = `${BACKEND_URL}/api/analyses/${id}/report?format=${format}`;
    const res = await fetch(url, { cache: 'no-store' });

    if (!res.ok) {
      return NextResponse.json(
        { error: true, detail: `Backend returned error ${res.status}` },
        { status: res.status }
      );
    }

    const contentType = res.headers.get('content-type') || (format === 'pdf' ? 'application/pdf' : 'text/csv');
    const contentDisposition = res.headers.get('content-disposition') || `attachment; filename="trendvex_report.${format}"`;

    const blob = await res.arrayBuffer();

    return new NextResponse(blob, {
      status: 200,
      headers: {
        'Content-Type': contentType,
        'Content-Disposition': contentDisposition
      }
    });
  } catch (error: any) {
    return NextResponse.json(
      { error: true, detail: 'Failed to retrieve report from FastAPI backend.' },
      { status: 503 }
    );
  }
}
