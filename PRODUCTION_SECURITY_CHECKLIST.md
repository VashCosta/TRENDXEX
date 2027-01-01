# TRENDVEX — Production Security Checklist

## Infrastructure & Network
- [ ] SSH key authentication enabled; root password login disabled (`PasswordAuthentication no`).
- [ ] UFW firewall allows only `22`, `80`, and `443`; backend (`8000`), frontend (`3000`), and DB (`5432`) bound strictly to `127.0.0.1`.
- [ ] `fail2ban` active for SSH brute-force protection.
- [ ] TLS via Let's Encrypt with `certbot.timer` auto-renewal verified (`certbot renew --dry-run`).
- [ ] Nginx HSTS, `X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN`, `Referrer-Policy`, `Permissions-Policy`, and `server_tokens off` active.

## Application & Data Security
- [ ] `/etc/trendvex/backend.env` and `/etc/trendvex/frontend.env` owned by `root:trendvex`, mode `600`.
- [ ] Zero secrets present in Git history or Next.js `NEXT_PUBLIC_*` client bundles.
- [ ] `SESSION_COOKIE_SECURE=true` enabled on HTTPS production.
- [ ] `SOCIAL_AUTH_ENABLED=false` (Google & Instagram login remain disabled for current release).
- [ ] Email OTPs stored as salted SHA-256 hashes (5-min expiry, single-use, 60s resend cooldown, max 5 attempts).
- [ ] Passwords hashed with BCrypt(12); never logged or emailed.
- [ ] Per-user authorization enforced on `/api/analysis/jobs/**`, `/api/analyze-url`, and `/api/analyses/**` (`401`/`403`).
- [ ] Private routes return `X-Robots-Tag: noindex, nofollow` and are excluded from `sitemap.xml`.
- [ ] X billable reads strictly locked off (`X_API_ALLOW_BILLABLE_READS=false`, `X_API_ACCESS_MODE=UNKNOWN`).
- [ ] Grok billable API strictly locked off (`GROK_ENABLED=false`, `GROK_ALLOW_BILLABLE_API=false`).
- [ ] Daily database backups scheduled and test restore verified on a staging copy.
