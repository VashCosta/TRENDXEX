# TRENDVEX — AI Social Media Intelligence Platform

> **See the trends before they shape tomorrow.**

TRENDVEX is a full-stack social media analytics and intelligence platform for **YouTube** and **X**. Built with a **Next.js 16** frontend (App Router, TypeScript, Tailwind CSS) and a **Java 17 / Spring Boot 3.4.3** backend using **JPA/H2** primary persistence alongside **MongoDB Atlas (`trendvex`)**, **Google Apps Script** transactional email delivery, and **Google Gemini** free-tier AI analysis.

---

## Architecture & Data Flow

```
┌──────────────────────────────────────────────────────────────┐
│                TRENDVEX Next.js 16 Frontend                  │
│          (Deployed on Vercel · App Router · TypeScript)      │
└──────────────────────────────┬───────────────────────────────┘
                               │
                 Next.js BFF Route Handlers
                 (TRENDVEX_API_URL - Server Only,
                  Forwards Session Cookies Securely)
                               │
                               ▼
┌──────────────────────────────────────────────────────────────┐
│           Spring Boot 3.4.3 Backend (Java 17 Docker)         │
│    (Deployed on Render · Spring Security · Spring Data JPA)  │
└──────────────┬───────────────────────────────┬───────────────┘
               │                               │
               ▼                               ▼
  Primary Storage (JPA/H2)         Additional Store (MongoDB Atlas)
  • Render Persistent Disk          • Database: trendvex
    (/var/data/trendvex)            • users, user_activities,
  • Requires paid Render disk         social_posts, enquiries,
    if H2 remains primary DB          email_outbox, email_delivery_attempts
               │
               ▼
  Integrations & Services (Backend Only)
  • YouTube Data API v3 (channels, videos, Shorts)
  • X Public Metadata & Intelligence (billable reads disabled)
  • Google Apps Script Email Relay (OTP & enquiries)
  • Google Gemini Free-Tier AI (OpenAI & Grok disabled by default)
  • Instagram live integration currently disabled
```

---

## Key Capabilities

1. **Same-UI Link Analysis & Saved Results (`/` & `/dashboard`)**:
   - Paste any public YouTube (channel, video, Short) or X (profile, post) URL to view structured insights inside one unified workspace.
   - Automatically saves results under your authenticated account.

2. **Honest Metrics & Data Integrity**:
   - Calculates engagement rates strictly from visible counts without inventing missing numbers.
   - Labels private or unavailable metrics honestly rather than substituting zeros.

3. **Content Writing & 7-Day Content Calendar (`/content-studio`, `/content-planner`)**:
   - Draft titles, opening lines, captions/scripts, closing questions, and focused hashtags in plain English.
   - Organize drafts and ready-to-post ideas in a private browser-based 7-day calendar (never auto-posts).

4. **Authentication, Email OTP & Enquiries**:
   - Email/password registration and login, 6-digit OTP verification, password recovery, and website enquiry delivery via **Google Apps Script** (`EMAIL_PROVIDER=APPS_SCRIPT`).
   - Session cookies (`SESSION_COOKIE_SECURE=true` in production) and server-side ownership enforcement on private records.

5. **Saved Reports & Account Management (`/reports`, `/account`)**:
   - Search, filter, reopen, or delete past results under your account.

---

## Production Deployment (Vercel + Render)

### 1. Backend on Render (Docker)
- **Root Directory:** `backend-springboot`
- **Dockerfile:** `backend-springboot/Dockerfile` (multi-stage Maven + Java 17 build; runs `mvn -B clean test package` during build; binds `0.0.0.0` and honors Render's `PORT`).
- **Health Check Path:** `/api/health`
- **Persistent Disk (Important):** Mount a **paid Render Persistent Disk** at `/var/data` and set:
  ```env
  DATABASE_URL=jdbc:h2:file:/var/data/trendvex;MODE=PostgreSQL;DB_CLOSE_DELAY=-1
  ```
  *(Without a persistent disk, H2 data resets on container restarts. MongoDB Atlas is configured alongside H2 via `SPRING_DATA_MONGODB_URI` and `SPRING_DATA_MONGODB_DATABASE=trendvex`.)*

### 2. Frontend on Vercel (Next.js 16)
- **Root Directory:** `.` (repository root)
- Set `TRENDVEX_API_URL` to your Render backend HTTPS URL (no trailing slash). Never place backend API keys or database credentials in Vercel or `NEXT_PUBLIC_*` variables.

See [.env.production.example](.env.production.example) for the complete list of Render and Vercel environment variable names.
