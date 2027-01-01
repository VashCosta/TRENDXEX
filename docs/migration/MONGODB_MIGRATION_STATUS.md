# TRENDVEX H2-to-MongoDB Atlas Migration Status

**Branch:** `feature/mongodb-primary-migration`  
**Target Architecture:** Next.js 16 (Vercel) + Spring Boot 3.4.3 / Java 17 (Render) + MongoDB Atlas (`trendvex`) ONLY  
**Runtime H2/JPA Status:** Removed from `backend-springboot` (`spring-boot-starter-data-jpa`, `h2`, `postgresql`, `spring.datasource.*`, `spring.jpa.*`, and `MongoBackfillService` removed).

## Completed

- All 23 JPA entities converted to `@Document` models under `com.trendvex.backend.model`.
- All 23 repository interfaces backed by `MongoOperations` implementations in `com.trendvex.backend.repository.mongo`.
- Atomic MongoDB operations implemented for:
  - `AuthOtpTokenRepository.consumeValidOtpAtomically` & `incrementAttemptsAtomically`
  - `EmailOutboxRepository.claimForProcessing`
  - `ResendWebhookEventRepository.insertIfAbsent`
  - `UserSessionRepository.revokeAllForUser`
- Fail-fast startup guard in `MongoAtlasConfig`: outside `@Profile("test")`, missing `SPRING_DATA_MONGODB_URI` throws `IllegalStateException` (no H2 fallback).
- Standalone offline H2-to-MongoDB migrator implemented in `tools/h2-to-mongo-migrator` (strictly read-only H2, defaults to `trendvex_migration_staging`).
- Backup/restore guide, collection/index inventory, parity template, and production cutover runbook created in `docs/migration/`.
- Unit, integration, and concurrency tests added (`MongoMigrationIntegrationAndConcurrencyTest`, `H2ToMongoMigratorTest`).

## Honest Blockers & Remaining External Steps

1. **No production H2 export available locally:** Render Free uses an ephemeral filesystem without SSH; no verified production `trendvex.mv.db` export exists in this workspace (only local `backend-springboot/data/trendvex.mv.db`).
2. **Local CLI tools absent:** `mongodump`, `mongorestore`, `mongosh`, and `docker` are not installed on this Windows workstation, so live Atlas `mongodump` and live staging migration against a remote Atlas cluster were not executed here.
3. **Production cutover not executed:** Branch remains `feature/mongodb-primary-migration`; `main`, Render, and Vercel production settings were not modified.
