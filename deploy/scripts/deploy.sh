#!/usr/bin/env bash
set -euo pipefail
# Safe TRENDVEX VPS deployment (preserves /etc/trendvex secrets & database data)
APP_DIR="/opt/trendvex"
cd "$APP_DIR"

echo "[1/5] Taking pre-deploy database backup..."
/opt/trendvex/deploy/scripts/backup-db.sh || true

echo "[2/5] Building & testing Spring Boot backend..."
cd "$APP_DIR/backend-springboot"
mvn clean test
mvn package -DskipTests

echo "[3/5] Installing & building Next.js production frontend..."
cd "$APP_DIR"
npm ci
npx tsc --noEmit
npm run build

echo "[4/5] Restarting systemd services..."
sudo systemctl restart trendvex-backend
sleep 6
sudo systemctl restart trendvex-frontend

echo "[5/5] Verifying live health checks..."
curl -fsS http://127.0.0.1:8000/api/health
echo ""
curl -fsSI https://trendvex.in/ | head -n 1
echo "TRENDVEX deployment complete."
