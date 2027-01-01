# TRENDVEX — Production Environment Setup

Template file: `.env.production.example` (never commit real secrets).

Store production files **outside** web-served directories with strict permissions:
- `/etc/trendvex/backend.env` (`chmod 600`, `chown root:trendvex`)
- `/etc/trendvex/frontend.env` (`chmod 600`, `chown root:trendvex`)

## Required Production Variables
| Variable | Location | Purpose |
|---|---|---|
| `DATABASE_URL` | backend | `jdbc:postgresql://127.0.0.1:5432/trendvex` |
| `DATABASE_USERNAME` / `DATABASE_PASSWORD` | backend | PostgreSQL app role credentials |
| `APP_BASE_URL` | backend | `https://trendvex.in` |
| `SESSION_COOKIE_SECURE` | backend | `true` (HTTPS-only cookies) |
| `SOCIAL_AUTH_ENABLED` | backend | `false` (keeps Google/Instagram login disabled) |
| `EMAIL_PROVIDER_API_KEY` | backend | Resend API key for real OTPs, password resets & enquiries |
| `EMAIL_FROM_ADDRESS` | backend | Verified sender (e.g. `TRENDVEX <no-reply@trendvex.in>`) |
| `ENQUIRY_RECEIVER_EMAIL` | backend | `vashcosta1@gmail.com` |
| `YOUTUBE_API_KEY` | backend | YouTube Data API v3 key |
| `GEMINI_API_KEY` | backend | Google Gemini free-tier API key (`GEMINI_FREE_ONLY=true`) |
| `X_BEARER_TOKEN` | backend | X token (billable reads locked off by `X_API_ACCESS_MODE=UNKNOWN`) |
| `TRENDVEX_API_URL` | frontend | `http://127.0.0.1:8000` (server-only, never `NEXT_PUBLIC_*`) |
| `NEXT_PUBLIC_SITE_URL` | frontend | `https://trendvex.in` |

## Optional Future Variables
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_OAUTH_REDIRECT_URI=https://trendvex.in/api/auth/google/callback` (keep disabled until `SOCIAL_AUTH_ENABLED=true`).
- `NEXT_PUBLIC_GA_MEASUREMENT_ID`, `NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION`, `NEXT_PUBLIC_BING_SITE_VERIFICATION`.

> **Security rule:** Never place API keys, SMTP passwords, DB passwords, or OAuth secrets inside `NEXT_PUBLIC_*` variables.
