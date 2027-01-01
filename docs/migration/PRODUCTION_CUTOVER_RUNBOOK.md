# TRENDVEX Production Cutover Runbook (H2/JPA -> MongoDB Atlas Only)

> **DO NOT EXECUTE** without human sign-off, a verified production H2 backup, and a verified Atlas `mongodump` backup.

## 1. Verified Production H2 Backup
1. Pause or confirm maintenance window so no new H2 writes occur.
2. Export/copy the production H2 file (`trendvex.mv.db`) from the Render persistent disk (`/var/data/trendvex.mv.db` if attached). Note: Render Free ephemeral instances have no SSH shell and do not persist local disk across restarts.
3. Record SHA-256 checksum and exact row counts across all 23 tables into `docs/migration/MIGRATION_PARITY_REPORT_TEMPLATE.md`.

## 2. Verified Current MongoDB Atlas Backup
1. Run `mongodump --uri="$SPRING_DATA_MONGODB_URI" --db=trendvex --out=./backups/atlas-pre-cutover-$(date +%Y%m%d-%H%M%S)`.
2. Verify the BSON/metadata files exist and can be read (`bsondump` / `mongorestore --dryRun`).

## 3. Source-to-Target Data Parity (Staging First)
1. Run `tools/h2-to-mongo-migrator` targeting `trendvex_migration_staging` (default).
2. Inspect the generated JSON manifest and confirm `total_failed == 0` and full parity across all 23 tables.

## 4. Final Write-Pause Procedure
1. Temporarily enable maintenance mode / pause incoming writes on the Render backend (`OUTBOX_WORKER_ENABLED=false`).
2. Wait for in-flight HTTP requests and outbox jobs to drain (30 seconds).

## 5. Final Delta Migration
1. Take final H2 snapshot after write pause.
2. Run `tools/h2-to-mongo-migrator` with `--target-db=trendvex --allow-production-target --conflict-policy=SKIP_EXISTING`.
3. Verify zero failed records and matching collection counts.

## 6. Render Environment Configuration for MongoDB
Set on Render (Secret File `/etc/secrets/application-secrets.properties` or Render Env Vars):
- `SPRING_DATA_MONGODB_URI=<atlas-srv-uri>`
- `SPRING_DATA_MONGODB_DATABASE=trendvex`
- `SESSION_COOKIE_SECURE=true`
- `OUTBOX_WORKER_ENABLED=false` (until post-cutover verification passes)
- `EMAIL_DELIVERY_ENABLED=true` (only when Apps Script relay is verified)
- Remove obsolete `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`.

## 7. Production Deployment Procedure
1. Review and merge `feature/mongodb-primary-migration` into `main` only after human approval.
2. Trigger Render Docker build & deploy from `main`.
3. Confirm startup logs show `MongoDB Atlas client initialized for database 'trendvex' (credentials redacted)` and `MongoDB Atlas indexes ensured`.

## 8. Health-Check Verification
1. `GET /api/health` returns HTTP `200`.
2. Authenticated admin `GET /api/db/mongo/status` returns `connected: true`, `database_mode: "MONGODB_ONLY"`, `primary_auth_storage: "MONGODB_ATLAS"`.
3. Authenticated admin `POST /api/db/mongo/verify-rw` returns `verified: true`.

## 9. Signup / Login / OTP Tests
1. Verify existing migrated user can log in with existing password.
2. Verify new user signup -> OTP email -> OTP verification -> session cookie -> logout -> session rejected.
3. Verify password reset OTP flow.

## 10. Analytics & Report Tests
1. Verify previously saved `analyses` load with full `sentimentJson`, `contentIntelligenceJson`, `recommendationsJson`, `transparencyJson`, `rawDataJson`.
2. Verify new YouTube/X analysis saves to `analyses` and respects `ownerUserId` isolation.
3. Verify `x_competitors` and `contact_enquiries` work as expected.

## 11. Rollback Procedure
1. If critical regression occurs: re-deploy the previous `main` commit (H2/JPA build) on Render and restore `DATABASE_URL` env vars.
2. Restore Atlas from `mongodump` backup if any unintended writes occurred: `mongorestore --uri="$SPRING_DATA_MONGODB_URI" --db=trendvex --drop ./backups/atlas-pre-cutover-.../trendvex`.

## 12. H2 Retirement Procedure
1. After 7 days of stable MongoDB-only production operation, archive encrypted H2 backup offline and remove the H2 file from `/var/data`.
