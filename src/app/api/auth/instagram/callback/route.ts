import { NextResponse } from 'next/server';

export async function GET() {
  return NextResponse.json(
    {
      error: true,
      detail: 'Instagram authentication callback is temporarily disabled.',
    },
    { status: 503 }
  );
}
