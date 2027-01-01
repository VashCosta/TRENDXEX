import { NextResponse } from 'next/server';

/**
 * Instagram live synchronization is intentionally disabled for this release.
 * Preserved as a route stub so future reactivation does not require Instagram secrets today.
 */
export async function POST() {
  return NextResponse.json(
    {
      success: false,
      disabled: true,
      mode: 'disabled',
      message: 'Instagram integration is currently disabled.',
      syncedAt: new Date().toISOString(),
    },
    { status: 503 }
  );
}

export async function GET() {
  return NextResponse.json(
    {
      success: false,
      disabled: true,
      mode: 'disabled',
      message: 'Instagram scheduled sync is disabled.',
    },
    { status: 503 }
  );
}
