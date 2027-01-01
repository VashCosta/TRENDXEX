# TRENDVEX Migration Parity Report Template

**Environment:** `trendvex_migration_staging` (DO NOT run parity writes against production `trendvex`)  
**Executed By:** `<operator>`  
**Timestamp (UTC):** `<ISO-8601>`  
**H2 Backup SHA-256:** `<sha256>`  
**Atlas Pre-Migration Snapshot ID / mongodump Path:** `<path-or-id>`  

## Collection-by-Collection Count & Integrity Parity

| # | Source H2 Table | Target Mongo Collection | Source Count | Migrated Count | Skipped Count | Failed Count | Target Count | ID & Payload Spot-Check | Status |
|---|---|---|---|---|---|---|---|---|---|
| 1 | `app_users` | `users` | | | | | | BCrypt hash & `normalizedEmail` verified | |
| 2 | `user_sessions` | `user_sessions` | | | | | | `tokenHash` & `revoked` verified | |
| 3 | `auth_otp_tokens` | `auth_otps` + `password_resets` | | | | | | `otpHash` & `purpose` split verified | |
| 4 | `social_accounts` | `social_accounts` | | | | | | | |
| 5 | `analysis_jobs` | `analysis_jobs` | | | | | | | |
| 6 | `analyses` | `analyses` | | | | | | `sentimentJson`, `rawDataJson`, `ownerUserId` verified | |
| 7 | `analysis_runs` | `analysis_runs` | | | | | | | |
| 8 | `evidence_records` | `evidence_records` | | | | | | | |
| 9 | `performance_findings` | `performance_findings` | | | | | | | |
| 10 | `intelligence_recommendations` | `intelligence_recommendations` | | | | | | | |
| 11 | `metric_snapshots` | `metric_snapshots` | | | | | | | |
| 12 | `growth_experiments` | `growth_experiments` | | | | | | | |
| 13 | `experiment_outcomes` | `experiment_outcomes` | | | | | | | |
| 14 | `research_notes` | `research_notes` | | | | | | | |
| 15 | `x_competitors` | `x_competitors` | | | | | | `ownerUserId` verified | |
| 16 | `x_intel_posts` | `x_intel_posts` | | | | | | | |
| 17 | `x_manual_research` | `x_manual_research` | | | | | | | |
| 18 | `provider_usage_records` | `provider_usage_records` | | | | | | | |
| 19 | `grok_usage_logs` | `grok_usage_logs` | | | | | | | |
| 20 | `contact_enquiries` | `enquiries` | | | | | | `serviceInterest`, `submittedIp` verified | |
| 21 | `email_outbox` | `email_outbox` | | | | | | `idempotencyKey` unique index verified | |
| 22 | `email_delivery_attempts` | `email_delivery_attempts` | | | | | | | |
| 23 | `resend_webhook_events` | `resend_webhook_events` | | | | | | `svixId` unique index verified | |

## Staging Verification Checklist

- [ ] All 23 source tables have `failedCount == 0`
- [ ] Staging `users` login works with migrated BCrypt password hash
- [ ] Staging `analyses` reports return complete JSON payloads and enforce `ownerUserId` isolation
- [ ] Unique and TTL indexes verified via `db.getCollection(name).getIndexes()`
- [ ] Zero plaintext secrets or hashes present in migration logs or manifest
