# TRENDVEX MongoDB Collection & Index Inventory

**Target Database:** `trendvex` (Staging: `trendvex_migration_staging`)  
**Index Management:** Ensured at startup by `com.trendvex.backend.config.MongoAtlasConfig.ensureIndexesSafely(MongoTemplate)`.  
**Important:** Application-level expiry and ownership checks remain enforced in Java services; MongoDB TTL indexes serve only as background cleanup.

## 1. Migrated Core Collections (23 JPA Entities → 24 MongoDB Collections)

| # | Legacy H2 Table | MongoDB Collection | Primary `_id` | Key Fields Preserved | Indexes |
|---|---|---|---|---|---|
| 1 | `app_users` | `users` | `id` (UUID String) | `email`, `normalizedEmail`, `passwordHash` (BCrypt), `googleSub`, `emailVerified`, `role`, `accountStatus` | `idx_users_normalized_email_unique` (`normalizedEmail` ASC, UNIQUE), `idx_users_google_sub_sparse` (`googleSub` ASC, SPARSE) |
| 2 | `user_sessions` | `user_sessions` | `tokenHash` (SHA-256 hex) | `userId`, `userAgent`, `ipAddress`, `createdAt`, `expiresAt`, `revoked` | `idx_user_sessions_user_revoked` (`userId` ASC, `revoked` ASC), `idx_user_sessions_ttl` (`expiresAt` ASC, TTL 0s) |
| 3a | `auth_otp_tokens` (non-reset) | `auth_otps` | `id` (UUID String) | `email`, `normalizedEmail`, `purpose`, `otpHash`, `attempts`, `createdAt`, `expiresAt`, `usedAt`, `requestIp` | `idx_auth_otps_lookup` (`normalizedEmail` ASC, `purpose` ASC, `createdAt` DESC), `idx_auth_otps_ttl` (`expiresAt` ASC, TTL 0s) |
| 3b | `auth_otp_tokens` (`PASSWORD_RESET`) | `password_resets` | `id` (UUID String) | Same as `auth_otps` | `idx_password_resets_lookup` (`normalizedEmail` ASC, `createdAt` DESC), `idx_password_resets_ttl` (`expiresAt` ASC, TTL 0s) |
| 4 | `social_accounts` | `social_accounts` | `platform` | `handle`, `connected`, `lastSyncedAt` | Primary `_id` index |
| 5 | `analysis_jobs` | `analysis_jobs` | `id` | `platform`, `target`, `status`, `startedAt`, `finishedAt`, `errorMessage` | `idx_analysis_jobs_started` (`startedAt` DESC) |
| 6 | `analyses` | `analyses` | `id` | `ownerUserId`, `platform`, `submittedUrl`, `sentimentJson`, `contentIntelligenceJson`, `recommendationsJson`, `transparencyJson`, `rawDataJson`, `authorUrl`, `thumbnailUrl`, `permalink`, `retrievalStatus`, `createdAt` | `idx_analyses_owner_created` (`ownerUserId` ASC, `createdAt` DESC), `idx_analyses_created` (`createdAt` DESC) |
| 7 | `analysis_runs` | `analysis_runs` | `id` | `platform`, `accountHandle`, `status`, `startedAt`, `completedAt` | `idx_analysis_runs_started` (`startedAt` DESC) |
| 8 | `evidence_records` | `evidence_records` | `id` | `analysisRunId`, `evidenceCode`, `sourceType`, `summary`, `createdAt` | `idx_evidence_run_code` (`analysisRunId` ASC, `evidenceCode` ASC) |
| 9 | `performance_findings` | `performance_findings` | `id` | `analysisRunId`, `findingCode`, `severity`, `summary` | `idx_findings_run_code` (`analysisRunId` ASC, `findingCode` ASC) |
| 10 | `intelligence_recommendations` | `intelligence_recommendations` | `id` | `analysisRunId`, `priorityScore`, `title`, `rationale` | `idx_recs_run_priority` (`analysisRunId` ASC, `priorityScore` DESC) |
| 11 | `metric_snapshots` | `metric_snapshots` | `id` | `platform`, `accountHandle`, `capturedAt`, `metricsJson` | `idx_metric_snapshots_platform_time` (`platform` ASC, `capturedAt` DESC) |
| 12 | `growth_experiments` | `growth_experiments` | `id` | `problemCategory`, `hypothesis`, `status`, `createdAt` | `idx_experiments_created` (`createdAt` DESC) |
| 13 | `experiment_outcomes` | `experiment_outcomes` | `id` | `experimentId`, `resultSummary`, `recordedAt` | `idx_experiment_outcomes_exp_time` (`experimentId` ASC, `recordedAt` DESC) |
| 14 | `research_notes` | `research_notes` | `id` | `topic`, `sourceUrl`, `notes`, `retrievedAt` | `idx_research_notes_retrieved` (`retrievedAt` DESC) |
| 15 | `x_competitors` | `x_competitors` | `handle` | `ownerUserId`, `displayName`, `addedAt` | `idx_x_competitors_owner_added` (`ownerUserId` ASC, `addedAt` DESC) |
| 16 | `x_intel_posts` | `x_intel_posts` | `postId` | `accountHandle`, `ownerUserId`, `text`, `retrievedAt` | `idx_x_intel_posts_handle_time` (`accountHandle` ASC, `retrievedAt` DESC) |
| 17 | `x_manual_research` | `x_manual_research` | `id` | `ownerUserId`, `sourceLabel`, `payloadJson`, `importedAt` | `idx_x_manual_research_imported` (`importedAt` DESC) |
| 18 | `provider_usage_records` | `provider_usage_records` | `id` | `provider`, `operation`, `units`, `createdAt` | `idx_provider_usage_created` (`createdAt` DESC) |
| 19 | `grok_usage_logs` | `grok_usage_logs` | `id` | `model`, `promptTokens`, `completionTokens`, `createdAt` | `idx_grok_usage_created` (`createdAt` DESC) |
| 20 | `contact_enquiries` | `enquiries` | `id` | `name`, `email`, `serviceInterest`, `message`, `submittedIp`, `createdAt` | `idx_enquiries_created` (`createdAt` DESC), `idx_enquiries_email_created` (`email` ASC, `createdAt` DESC) |
| 21 | `email_outbox` | `email_outbox` | `id` | `jobType`, `recipientEmail`, `idempotencyKey`, `status`, `attempts`, `nextAttemptAt`, `providerMessageId`, `relatedEntityType`, `relatedEntityId` | `idx_email_outbox_idempotency_unique` (`idempotencyKey` ASC, UNIQUE), `idx_email_outbox_poll` (`status` ASC, `nextAttemptAt` ASC), `idx_email_outbox_msg_id` (`providerMessageId` ASC, SPARSE), `idx_email_outbox_related` (`relatedEntityType` ASC, `relatedEntityId` ASC, `createdAt` DESC) |
| 22 | `email_delivery_attempts` | `email_delivery_attempts` | `id` | `requestId`, `outboxId`, `status`, `httpStatus`, `createdAt` | `idx_eda_request_created` (`requestId` ASC, `createdAt` DESC) |
| 23 | `resend_webhook_events` | `resend_webhook_events` | `svixId` | `eventType`, `payloadJson`, `receivedAt` | `idx_webhook_svix_id_unique` (`svixId` ASC, UNIQUE) |

## 2. Auxiliary MongoDB Collections

- `pending_registrations`: `idx_pending_reg_normalized_email_unique` (`normalizedEmail` UNIQUE), `idx_pending_reg_ttl` (`expiresAt` TTL 0s).
- `user_activities`: `idx_user_activities_user_time` (`userId` ASC, `occurredAt` DESC), `idx_user_activities_time` (`occurredAt` DESC).
- `mongo_health_checks`: `idx_health_ttl` (`created_at` TTL 3600s).
- `social_posts`, `analytics_snapshots`, `ai_insights`, `email_verifications`, `reports`: existing mirrored/auxiliary collections with owner/time indexes preserved.
