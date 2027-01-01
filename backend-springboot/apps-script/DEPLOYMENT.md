# TRENDVEX — Google Apps Script Email Relay Deployment Guide

Use this guide to deploy [Code.gs](./Code.gs) as a private backend email relay using Google Apps Script `MailApp`.  
**No custom domain is required.** This is intended for low-volume development and initial testing.

> **Important:** Standard personal Gmail accounts have a `MailApp` daily recipient quota (typically 100 emails/day; Google Workspace accounts have higher limits). Every relay response is recorded as **`RELAY_ACCEPTED`** (not `DELIVERED`) until inbox arrival is actually verified.

---

## Step 1 — Create the Google Apps Script Project
1. Sign in to the Gmail account that will send TRENDVEX emails.
2. Open [https://script.google.com/](https://script.google.com/).
3. Click **New project**.
4. Rename the project to **`TRENDVEX Mail Relay`**.

## Step 2 — Add `Code.gs`
1. Open the default `Code.gs` file in the Apps Script editor.
2. Replace its entire contents with the contents of `backend-springboot/apps-script/Code.gs`.
3. Click **Save** (`Ctrl+S`).

## Step 3 — Configure `TRENDVEX_RELAY_SECRET` in Script Properties
1. Generate a strong random secret locally (for example in PowerShell):
   ```powershell
   $bytes = New-Object byte[] 32
   [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   ```
2. In Apps Script, open **Project Settings** (gear icon on the left).
3. Scroll to **Script Properties** and click **Add script property**:
   - **Property:** `TRENDVEX_RELAY_SECRET`
   - **Value:** *(paste your generated secret)*
4. Click **Save script properties**.
5. **Never** commit this secret to GitHub or expose it in the Next.js frontend.

## Step 4 — Authorize `MailApp`
1. Return to the **Editor** view (`< >` icon).
2. In the top toolbar function dropdown, select **`authorizeMailApp`**.
3. Click **Run**.
4. Complete the Google authorization prompt:
   - Choose your Gmail account.
   - If you see *"Google hasn't verified this app"*, click **Advanced** → **Go to TRENDVEX Mail Relay (unsafe)** (this is your own private script).
   - Click **Allow** to grant `MailApp` permission to send email.
5. Check the Execution Log — it should print `MailApp authorized. Remaining daily quota: ...`.

## Step 5 — Deploy as a Web App
1. Click **Deploy** (top right) → **New deployment**.
2. Click the gear icon next to **Select type** → choose **Web app**.
3. Configure:
   - **Description:** `TRENDVEX Email Relay v1`
   - **Execute as:** **`Me`** (your Gmail account owner)
   - **Who has access:** **`Anyone`** *(allows the Spring Boot backend to invoke the relay anonymously; requests are strictly authenticated by `TRENDVEX_RELAY_SECRET`)*
   > *Note: If your Google Workspace organization blocks "Anyone" access, you will need a personal Gmail account or a Workspace admin exception.*
4. Click **Deploy**.
5. Copy the resulting **Web app URL** — it ends with **`/exec`** (for example: `https://script.google.com/macros/s/AKfycb.../exec`).

## Step 6 — Configure the Spring Boot Backend Environment
Set these variables in `backend-springboot/.env` (backend-only, never in `.env.local` or frontend code):

```env
EMAIL_PROVIDER=APPS_SCRIPT
EMAIL_DELIVERY_ENABLED=true
GOOGLE_APPS_SCRIPT_MAIL_URL=https://script.google.com/macros/s/YOUR_DEPLOYMENT_ID/exec
GOOGLE_APPS_SCRIPT_RELAY_SECRET=YOUR_SAME_TRENDVEX_RELAY_SECRET
ENQUIRY_RECEIVER_EMAIL=vashcosta1@gmail.com
EMAIL_SEND_ENQUIRY_ACK=false
AUTH_REQUIRE_EMAIL_OTP=true
```

*(Keep `AUTH_REQUIRE_EMAIL_OTP=false` until you verify live OTP arrival in a second inbox, then flip it to `true`.)*

Restart the Spring Boot backend after saving `.env`.

## Step 7 — Verify the Relay Health Check
Open or call your deployed URL with `?action=health`:
```powershell
Invoke-RestMethod "https://script.google.com/macros/s/YOUR_DEPLOYMENT_ID/exec?action=health"
```
Expected response (reveals no secret or private email):
```json
{
  "ok": true,
  "service": "TRENDVEX MailApp Relay",
  "status": "READY",
  "configured": true,
  "remainingDailyQuota": 100
}
```

And from your running TRENDVEX backend:
```powershell
Invoke-RestMethod "http://127.0.0.1:8000/api/auth/email-health"
```

## Updating `Code.gs` Later
Whenever you edit `Code.gs`, go to **Deploy → Manage deployments → Edit (pencil) → Version: New version → Deploy** so the `/exec` URL runs the updated code.
