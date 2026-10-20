# TRENDVEX — AI Social Media Intelligence Platform

> **Decode the Trend. Dominate the Feed.**

TRENDVEX is an enterprise-grade AI-powered social media intelligence platform that decodes content performance across **YouTube**, **Instagram**, and **X (Twitter)**. Built with a high-performance **Next.js App Router** frontend, a **Python FastAPI** analytical engine, official platform API integrations, an empirical metric pipeline, and an NLP sentiment and content intelligence pipeline.

---

## 🌟 Architecture & Data Flow

```
┌─────────────────────────────────────────────────────────────┐
│               TRENDVEX Next.js Frontend                     │
│  (App Router · TypeScript · Tailwind CSS · Recharts)        │
└──────────────────────────────┬──────────────────────────────┘
                               │
                Next.js Route Handlers (BFF Proxy)
                 (TRENDVEX_API_URL - Server Only)
                               │
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                 Python FastAPI Backend                      │
│   (Pydantic · HTTPX · SQLAlchemy · ReportLab · Pytest)      │
└───────────────┬──────────────────────────────┬──────────────┘
                │                              │
                ▼                              ▼
  Official Platform APIs            AI Intelligence Pipeline
  • YouTube Data API v3             • Lexicon-based Polarity Audit
  • Meta Instagram Graph API        • Flesch Readability Scoring
  • X (Twitter) API v2              • Hook Pacing & CTA Detection
                │                   • Grounded Recommendations
                ▼
┌─────────────────────────────────────────────────────────────┐
│            Relational Database (SQLAlchemy)                 │
│      PostgreSQL (Production) / SQLite (Zero-Config)         │
└─────────────────────────────────────────────────────────────┘
```

---

## 🚀 Key Features

1. **Automated URL Detection & SSRF Guard**:
   - Parses URLs in real time as the user types.
   - Detects YouTube videos, Shorts, and channels; Instagram posts, Reels, and profiles; X posts and profiles.
   - SSRF protection blocks private network IP addresses (`127.0.0.1`, `10.0.0.0/8`, `192.168.0.0/16`, `172.16.0.0/12`, `localhost`, etc.).

2. **Empirical Performance Formulas**:
   - Calculates engagement rates strictly with verified denominators:
     - YouTube: `(Likes + Comments) ÷ Views × 100`
     - Instagram: `(Likes + Comments + Shares) ÷ Views × 100`
     - X: `(Likes + Replies + Reposts) ÷ Impressions × 100`
   - Never fabricates missing statistics. If a platform does not expose impressions, the missing denominator is transparently stated.

3. **Dual NLP Sentiment Polarity Audit**:
   - Classifies accessible creator caption text and audience comments into **Positive**, **Neutral**, and **Critical / Negative**.
   - Explicitly distinguishes creator stance from genuine audience reactions.
   - Documents the exact sample size and sampling bounds.

4. **Content Intelligence & Copywriting Audit**:
   - **Hook Clarity**: Assesses character length, question prompts, and curiosity gaps.
   - **Copy Readability**: Computes Flesch Reading Ease scores and sentence complexity tiers.
   - **Call-to-Action (CTA) Detection**: Detects prompts (Bio links, Comment prompts, Subscription, Save/Bookmark, Share).
   - **Keywords & Hashtags**: Extracts frequency-ranked terms and topical clusters.

5. **Grounded AI Recommendations**:
   - Generates 3 to 5 tactical actions derived strictly from the observed data.
   - Every recommendation includes **Suggested Action**, **Supporting Evidence**, **Objective/Goal**, **Confidence Badge** (`High` | `Medium` | `Observational`), and explicit **Limitation Safeguards** (never guarantees virality).

6. **Audit-Ready Data Transparency & Export**:
   - Full disclosure of payload sources, retrieved fields, missing fields, and constraints.
   - One-click export of structured **CSV Spreadsheets** and formatted **PDF Reports** via ReportLab.

7. **Deterministic Demo Mode**:
   - Quick demo samples for YouTube, Instagram, and X marked clearly as **DEMO DATA — NOT LIVE**.
   - Real custom URLs without configured API keys return honest diagnostic messages explaining exact permissions required.

---

## 🧭 Application Pages

| Route | Page | Description |
|---|---|---|
| `/` | **Landing Page** | URL analyzer input with real-time detection, demo presets, and value propositions. |
| `/dashboard` | **Workspace** | Active analysis bar, platform connection health cards, and recent reports table. |
| `/analysis/[id]` | **Report Details** | Complete audit with KPI cards, Recharts, sentiment breakdown, recommendations, and transparency panel. |
| `/history` | **Analysis Archive** | Searchable history with platform filters, CSV downloads, and deletion actions. |
| `/settings` | **API Connections** | Official API credential statuses, permissions guide, backend diagnostics, and preferences. |

---

## 🛠️ Quick Start Guide (Windows & VS Code)

### 1. Prerequisites
- **Node.js**: v18.0.0+ or v20.0.0+
- **Python**: v3.10+ or v3.11+
- **Git**

---

### 2. Backend Setup (FastAPI)

1. Open a terminal in the project root:
   ```powershell
   cd backend
   ```

2. (Optional) Create and activate a Python virtual environment:
   ```powershell
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   ```

3. Install required Python packages:
   ```powershell
   pip install -r requirements.txt
   ```

4. Create your local environment file:
   ```powershell
   copy .env.example .env
   ```

5. Run the backend test suite:
   ```powershell
   python -m pytest tests/
   ```

6. Start the FastAPI server:
   ```powershell
   python -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
   ```
   *FastAPI interactive documentation is available at [http://127.0.0.1:8000/docs](http://127.0.0.1:8000/docs).*

---

### 3. Frontend Setup (Next.js)

1. In a second terminal in the project root:
   ```powershell
   npm install
   ```

2. Create your local frontend environment file:
   ```powershell
   copy .env.example .env.local
   ```
   *(Ensure `TRENDVEX_API_URL=http://127.0.0.1:8000` is set in `.env.local`)*

3. Start the Next.js development server:
   ```powershell
   npm run dev
   ```

4. Open [http://localhost:3000](http://localhost:3000) in your browser.

---

### 4. Production Build Verification

To compile the production bundle:
```powershell
npm run build
npm run start
```

---

## 🔑 Official Platform API Keys Setup

Configure credentials in `backend/.env`:

### 1. YouTube Data API v3
- Go to [Google Cloud Console](https://console.cloud.google.com/) -> **APIs & Services** -> **Library**.
- Search for and enable **YouTube Data API v3**.
- Create an API key under **Credentials**.
- Add to `backend/.env`:
  ```env
  YOUTUBE_API_KEY=AIzaSy...
  ```

### 2. Meta Instagram Graph API
- Create an application on [Meta for Developers](https://developers.facebook.com/).
- Add **Instagram Graph API** product.
- Grant `instagram_basic`, `pages_show_list`, and `instagram_manage_insights` permissions.
- Add to `backend/.env`:
  ```env
  INSTAGRAM_ACCESS_TOKEN=EAAG...
  INSTAGRAM_BUSINESS_ACCOUNT_ID=1784...
  ```

### 3. X (Twitter) API v2
- Sign up at [developer.x.com](https://developer.x.com/).
- Create a project and app to generate a **Bearer Token**.
- Add to `backend/.env`:
  ```env
  X_BEARER_TOKEN=AAAAAAAAAAAAAAAAAAAAA...
  ```

---

## 📄 License

Proprietary © TRENDVEX. All rights reserved.
