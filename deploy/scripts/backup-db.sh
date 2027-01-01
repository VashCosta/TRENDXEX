#!/usr/bin/env bash
set -euo pipefail
# Daily TRENDVEX backup script (PostgreSQL + persistent H2 snapshot)
BACKUP_DIR="/var/backups/trendvex"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
KEEP_DAYS=14

mkdir -p "$BACKUP_DIR"
chmod 700 "$BACKUP_DIR"

if [[ -n "${DATABASE_URL:-}" && "$DATABASE_URL" == jdbc:postgresql://* ]]; then
  PG_NAME="$(echo "$DATABASE_URL" | sed -E 's|jdbc:postgresql://[^/]+/([^?]+).*|\1|')"
  PGHOST="127.0.0.1" PGUSER="${DATABASE_USERNAME:-trendvex_app}" PGPASSWORD="${DATABASE_PASSWORD:-}" \
    pg_dump -Fc "$PG_NAME" > "$BACKUP_DIR/pg_${PG_NAME}_${STAMP}.dump"
  echo "PostgreSQL backup saved: pg_${PG_NAME}_${STAMP}.dump"
fi

if [[ -d "/opt/trendvex/backend-springboot/data" ]]; then
  tar -czf "$BACKUP_DIR/h2_data_${STAMP}.tar.gz" -C /opt/trendvex/backend-springboot data
  echo "H2 data snapshot saved: h2_data_${STAMP}.tar.gz"
fi

find "$BACKUP_DIR" -type f -mtime +"$KEEP_DAYS" -delete
