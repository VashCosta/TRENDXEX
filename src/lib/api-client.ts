const BACKEND_URL = process.env.TRENDVEX_API_URL || 'http://127.0.0.1:8000';

export async function proxyFetch(endpoint: string, options?: RequestInit) {
  const url = `${BACKEND_URL}${endpoint.startsWith('/') ? endpoint : `/${endpoint}`}`;
  try {
    const res = await fetch(url, {
      signal: AbortSignal.timeout(15000),
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(options?.headers || {})
      },
      cache: 'no-store'
    });
    return res;
  } catch (error) {
    console.error(`Error connecting to TRENDVEX Spring Boot backend at ${url}:`, error);
    throw error;
  }
}
