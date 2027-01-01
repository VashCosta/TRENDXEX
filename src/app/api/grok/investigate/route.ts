import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(req: NextRequest) {
  try {
    const raw = await req.text();
    const res = await proxyFetch('/api/grok/investigate', {
      method: 'POST',
      body: raw || '{}',
    });
    const data = await res.json();
    if (res.ok && data && typeof data === 'object') {
      const sanitized = {
        investigation_id: data.investigation_id,
        platform_scope: data.platform_scope,
        source_mode: data.source_mode,
        executive_summary: data.executive_summary,
        findings: Array.isArray(data.findings) ? data.findings : [],
        recommendations: Array.isArray(data.recommendations) ? data.recommendations : [],
        content_gaps: Array.isArray(data.content_gaps) ? data.content_gaps : [],
        evidence: Array.isArray(data.evidence) ? data.evidence : [],
        rejected_notes: Array.isArray(data.rejected_notes) ? data.rejected_notes : [],
        generated_at: data.generated_at,
        quality_label: 'TRENDVEX Intelligence',
      };
      return NextResponse.json(sanitized, { status: res.status });
    }
    return NextResponse.json(
      { error: true, detail: 'Unable to complete your growth check right now.' },
      { status: res.status }
    );
  } catch {
    return NextResponse.json(
      { error: true, detail: 'Unable to run growth insights right now. Please try again.' },
      { status: 503 }
    );
  }
}
