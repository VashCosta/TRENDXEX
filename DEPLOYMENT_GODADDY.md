# TRENDVEX.IN — GoDaddy Ubuntu Linux VPS Deployment Guide

## Detected Production Architecture
- **Canonical Domain:** `https://trendvex.in`
- **Frontend:** Next.js `16.5.3` (App Router, Turbopack), React `19.3.0`, Node.js `24.x`, bound privately to `127.0.0.1:3000`
- **Backend:** Java `17`, Spring Boot `3.4.3`, Apache Maven `3.9.x`, bound privately to `127.0.0.1:8000`
- **Database:** PostgreSQL (recommended for VPS production via `DATABASE_URL`) — JDBC driver already bundled in `backend-springboot/pom.xml` (or persistent H2 at `/opt/trendvex/backend-springboot/data/trendvex`)
- **Reverse Proxy & TLS:** Nginx + Let's Encrypt Certbot (`deploy/nginx/trendvex.in.conf`)
- **Process Supervision:** systemd (`deploy/systemd/trendvex-backend.service`, `deploy/systemd/trendvex-frontend.service`)

> **Placeholder notice:** Replace `<YOUR_GODADDY_VPS_IP>` with your actual GoDaddy VPS IPv4 address. Do not commit secrets or VPS IPs into Git.

---

## 1. Prepare Ubuntu VPS
```bash
ssh root@<YOUR_GODADDY_VPS_IP>
apt update && apt upgrade -y
apt install -y openjdk-17-jdk maven nginx certbot python3-certbot-nginx postgresql postgresql-contrib ufw fail2ban curl git

# Install Node.js 24 LTS
curl -fsSL https://deb.nodesource.com/setup_24.x | bash -
apt install -y nodejs

# Create dedicated non-root service user
useradd -r -m -d /opt/trendvex -s /bin/bash trendvex
mkdir -p /etc/trendvex /var/www/certbot /var/backups/trendvex
```

## 2. Firewall (UFW)
Allow only SSH, HTTP, and HTTPS — keep ports `3000`, `8000`, and `5432` strictly private:
```bash
ufw default deny incoming
ufw default allow outgoing
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw enable
```

## 3. PostgreSQL Setup
```bash
sudo -u postgres psql -c "CREATE USER trendvex_app WITH PASSWORD 'CHANGE_ME_STRONG_DB_PASSWORD';"
sudo -u postgres psql -c "CREATE DATABASE trendvex OWNER trendvex_app;"
```

## 4. Clone & Configure Environments
```bash
sudo -u trendvex git clone <YOUR_PRIVATE_REPO_URL> /opt/trendvex
cp /opt/trendvex/.env.production.example /etc/trendvex/backend.env
cp /opt/trendvex/.env.production.example /etc/trendvex/frontend.env
chmod 600 /etc/trendvex/backend.env /etc/trendvex/frontend.env
chown root:trendvex /etc/trendvex/backend.env /etc/trendvex/frontend.env
```
Edit `/etc/trendvex/backend.env` and fill in your real credentials (`DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `EMAIL_PROVIDER_API_KEY`, `EMAIL_FROM_ADDRESS`, `YOUTUBE_API_KEY`, `GEMINI_API_KEY`, `X_BEARER_TOKEN`). Keep `SESSION_COOKIE_SECURE=true` and `SOCIAL_AUTH_ENABLED=false`.

## 5. Build Backend & Frontend
```bash
# Backend
sudo -u trendvex bash -c "cd /opt/trendvex/backend-springboot && mvn clean test && mvn package -DskipTests"

# Frontend
sudo -u trendvex bash -c "cd /opt/trendvex && npm ci && npx tsc --noEmit && npm run build"
```

## 6. Install systemd Services
```bash
cp /opt/trendvex/deploy/systemd/trendvex-backend.service /etc/systemd/system/
cp /opt/trendvex/deploy/systemd/trendvex-frontend.service /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now trendvex-backend trendvex-frontend
systemctl status trendvex-backend trendvex-frontend
```

## 7. Configure Nginx & Let's Encrypt HTTPS
```bash
cp /opt/trendvex/deploy/nginx/trendvex.in.conf /etc/nginx/sites-available/trendvex.in
ln -sf /etc/nginx/sites-available/trendvex.in /etc/nginx/sites-enabled/trendvex.in
rm -f /etc/nginx/sites-enabled/default

# Obtain SSL certificate first (after GoDaddy DNS A records propagate)
certbot certonly --webroot -w /var/www/certbot -d trendvex.in -d www.trendvex.in
nginx -t && systemctl reload nginx

# Verify auto-renewal timer
systemctl status certbot.timer
certbot renew --dry-run
```

## 8. Daily Backups & Updates
```bash
# Add cron job for daily 02:30 UTC backup
(crontab -l 2>/dev/null; echo "30 2 * * * /opt/trendvex/deploy/scripts/backup-db.sh >> /var/log/trendvex-backup.log 2>&1") | crontab -

# Future updates (preserves DB & /etc/trendvex secrets)
bash /opt/trendvex/deploy/scripts/deploy.sh
```

## 9. Rollback Procedure
1. `git -C /opt/trendvex checkout <PREVIOUS_TAG_OR_COMMIT>`
2. Rebuild backend (`mvn package -DskipTests`) and frontend (`npm run build`)
3. `systemctl restart trendvex-backend trendvex-frontend`
4. If schema rollback is required, restore latest dump from `/var/backups/trendvex/` with `pg_restore -c -d trendvex <dump>`.
