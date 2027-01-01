# GoDaddy DNS Setup for `trendvex.in`

Log in to **GoDaddy → Domain Portfolio → `trendvex.in` → DNS → DNS Records**.

Replace `<YOUR_GODADDY_VPS_IP>` with your actual VPS public IPv4 address.

| Type | Name | Value | TTL | Purpose |
|---|---|---|---|---|
| `A` | `@` | `<YOUR_GODADDY_VPS_IP>` | `600` (or Default) | Points apex domain `trendvex.in` to VPS |
| `CNAME` | `www` | `trendvex.in` | `1 Hour` | Routes `www.trendvex.in` to Nginx (301 → apex) |
| `TXT` | `@` | *(paste token from Google Search Console)* | `1 Hour` | Google Search Console domain verification |
| `TXT` | `@` | *(paste SPF/DKIM records from Resend)* | `1 Hour` | Verified sender domain for OTP & enquiry emails |

## Verification After Saving DNS
```bash
nslookup trendvex.in
nslookup www.trendvex.in
```
Wait for DNS propagation (usually 5–30 minutes) before running `certbot certonly --webroot ...` on the VPS.
