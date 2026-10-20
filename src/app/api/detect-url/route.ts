import { NextRequest, NextResponse } from 'next/server';
import { proxyFetch } from '@/lib/api-client';

export async function POST(req: NextRequest) {
  try {
    const body = await req.json();
    const res = await proxyFetch('/api/detect-url', {
      method: 'POST',
      body: JSON.stringify({ url: body.url || '' })
    });
    const data = await res.json();
    return NextResponse.json(data, { status: res.status });
  } catch (error: any) {
    // If backend is down, perform local fallback regex detection so UI stays reactive
    try {
      const body = await req.clone().json();
      const url = (body.url || '').toLowerCase();
      let platform = null;
      let contentType = null;

      if (url.includes('youtube.com') || url.includes('youtu.be')) {
        platform = 'youtube';
        if (url.includes('/shorts/')) contentType = 'short';
        else if (url.includes('@') || url.includes('/channel/')) contentType = 'channel';
        else contentType = 'video';
      } else if (url.includes('instagram.com')) {
        platform = 'instagram';
        if (url.includes('/reel/') || url.includes('/reels/')) contentType = 'reel';
        else if (url.includes('/p/')) contentType = 'post';
        else contentType = 'profile';
      } else if (url.includes('x.com') || url.includes('twitter.com')) {
        platform = 'x';
        if (url.includes('/status/')) contentType = 'post';
        else contentType = 'profile';
      }

      return NextResponse.json({
        is_valid: Boolean(platform),
        platform,
        content_type: contentType,
        normalized_url: body.url
      });
    } catch {
      return NextResponse.json({ is_valid: false, error: 'Invalid URL' }, { status: 400 });
    }
  }
}
