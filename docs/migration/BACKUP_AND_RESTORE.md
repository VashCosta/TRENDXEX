# TRENDVEX — Database Backup & Restoration Guide

## 1. Local H2 Backup Status (Verified)
- **Local H2 Database Path:** `backend-springboot/data/trendvex.mv.db` (`2,342,912` bytes, last modified `2027-01-01 15:50:39`).
- **Production H2 Status (Blocker):** Render Free instances have an ephemeral filesystem and no SSH shell access. Unless a paid Render Persistent Disk was mounted at `/var/data` and exported separately, **no genuine production H2 export exists locally**. Do **not** assume the local `backend-springboot/data/trendvex.mv.db` file contains production user records.

### Local / Exported H2 Backup Procedure (Read-Only Safe)
Before running any migration utility:
1. Stop any local Spring Boot process accessing `trendvex.mv.db`.
2. Copy the database file to a timestamped backup directory outside the repo or in `backups/` (never commit `.mv.db` or backups to Git):
   ```powershell
   $ts = Get-Date -Format "yyyyMMdd-HHmmss"
   New-Item -ItemType Directory -Force "backups\h2-$ts" | Out-Null
   Copy-Item "backend-springboot\data\trendvex.mv.db" "backups\h2-$ts\trendvex.mv.db"
   Get-FileHash "backups\h2-$ts\trendvex.mv.db" -Algorithm SHA256
   ```
3. Always point `tools/h2-to-mongo-migrator` at the **copied** H2 file with `;ACCESS_MODE_DATA=r;IFEXISTS=TRUE` so the source is opened strictly read-only.

---

## 2. MongoDB Atlas Backup (`mongodump` / `mongorestore`)
> **Tooling Check:** `mongodump`, `mongorestore`, and `mongosh` are **not installed** on the local Windows build host. Run these commands from an operator workstation or CI runner with MongoDB Database Tools installed.

### Backup Existing `trendvex` Atlas Database
```bash
TS=$(date +%Y%m%d-%H%M%S)
mkdir -p "./backups/atlas-$TS"
mongodump \
  --uri="$SPRING_DATA_MONGODB_URI" \
  --db="trendvex" \
  --out="./backups/atlas-$TS"
```

### Verify Backup Readability (BSON + Metadata JSON)
```bash
ls -lh "./backups/atlas-$TS/trendvex"
bsondump "./backups/atlas-$TS/trendvex/users.bson" | head -n 5
```
Confirm both `.bson` data files and `.metadata.json` (which preserves unique, compound, and TTL indexes) exist for every collection.

### Restore Procedure (Into Staging or Rollback)
- Restore into **staging** (`trendvex_migration_staging`) for verification:
  ```bash
  mongorestore \
    --uri="$SPRING_DATA_MONGODB_URI" \
    --nsFrom="trendvex.*" \
    --nsTo="trendvex_migration_staging.*" \
    "./backups/atlas-$TS/trendvex"
  ```
- Emergency rollback of `trendvex` (only after operator approval and write-pause):
  ```bash
  mongorestore \
    --uri="$SPRING_DATA_MONGODB_URI" \
    --db="trendvex" \
    --drop \
    "./backups/atlas-$TS/trendvex"
  ```
