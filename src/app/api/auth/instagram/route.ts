import { NextResponse } from 'next/server';

export async function GET() {
  return NextResponse.json(
    {
      error: true,
      detail: 'Instagram authentication is temporarily disabled. Please sign in with email and password.',
    },
    { status: 503 }
  );
}
