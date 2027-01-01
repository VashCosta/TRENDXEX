package com.trendvex.backend.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Primary MongoDB Atlas configuration for TRENDVEX (MongoDB-only architecture).
 *
 * - Reads SPRING_DATA_MONGODB_URI exclusively from backend environment / secret files.
 * - Never logs, prints, or exposes the connection URI or credentials.
 * - Fails production startup cleanly if SPRING_DATA_MONGODB_URI is unset (no H2 fallback).
 */
@Configuration
public class MongoAtlasConfig {

    private static final Logger log = LoggerFactory.getLogger(MongoAtlasConfig.class);

    public record IndexSpec(String collection, String name, String fields, boolean unique, Integer ttlSeconds) {}

    public static final List<IndexSpec> RECOMMENDED_INDEXES = List.of(
            // 1. users (verified accounts)
            new IndexSpec("users", "idx_users_normalized_email_unique", "normalizedEmail (ASC)", true, null),
            new IndexSpec("users", "idx_users_google_sub_sparse", "googleSub (ASC)", false, null),
            // 2. pending_registrations (temporary unverified signups; TTL auto-expires abandoned records)
            new IndexSpec("pending_registrations", "idx_pending_reg_normalized_email_unique", "normalizedEmail (ASC)", true, null),
            new IndexSpec("pending_registrations", "idx_pending_reg_ttl", "expiresAt (ASC)", false, 0),
            // 3. auth_otps (hashed single-use OTPs for REGISTRATION / LOGIN_OTP; TTL auto-cleanup)
            new IndexSpec("auth_otps", "idx_auth_otps_lookup", "normalizedEmail (ASC), purpose (ASC), createdAt (DESC)", false, null),
            new IndexSpec("auth_otps", "idx_auth_otps_ttl", "expiresAt (ASC)", false, 0),
            // 4. password_resets (separate collection for PASSWORD_RESET tokens; TTL auto-cleanup)
            new IndexSpec("password_resets", "idx_password_resets_lookup", "normalizedEmail (ASC), createdAt (DESC)", false, null),
            new IndexSpec("password_resets", "idx_password_resets_ttl", "expiresAt (ASC)", false, 0),
            // 5. social_posts
            new IndexSpec("social_posts", "idx_social_posts_platform_ext_unique", "platform (ASC), external_post_id (ASC)", true, null),
            new IndexSpec("social_posts", "idx_social_posts_owner_retrieved", "owner_user_id (ASC), retrieved_at (DESC)", false, null),
            // 6. analytics_snapshots
            new IndexSpec("analytics_snapshots", "idx_snapshots_owner_platform_captured", "owner_user_id (ASC), platform (ASC), captured_at (DESC)", false, null),
            // 7. ai_insights
            new IndexSpec("ai_insights", "idx_ai_insights_owner_created", "owner_user_id (ASC), created_at (DESC)", false, null),
            new IndexSpec("ai_insights", "idx_ai_insights_analysis_provider", "analysis_id (ASC), provider (ASC)", false, null),
            // 8. enquiries
            new IndexSpec("enquiries", "idx_enquiries_created", "created_at (DESC)", false, null),
            new IndexSpec("enquiries", "idx_enquiries_email_created", "email (ASC), created_at (DESC)", false, null),
            // 9. email_verifications (legacy schema compatibility)
            new IndexSpec("email_verifications", "idx_email_verifications_lookup", "email (ASC), purpose (ASC), created_at (DESC)", false, null),
            new IndexSpec("email_verifications", "idx_email_verifications_ttl", "expires_at (ASC)", false, 0),
            // 10. reports
            new IndexSpec("reports", "idx_reports_owner_generated", "owner_user_id (ASC), generated_at (DESC)", false, null),
            // 11. email_delivery_attempts (masked delivery diagnostics)
            new IndexSpec("email_delivery_attempts", "idx_eda_request_created", "requestId (ASC), createdAt (DESC)", false, null),
            // 12. email_outbox (persistent reliable delivery queue with idempotency)
            new IndexSpec("email_outbox", "idx_email_outbox_idempotency_unique", "idempotencyKey (ASC)", true, null),
            new IndexSpec("email_outbox", "idx_email_outbox_poll", "status (ASC), nextAttemptAt (ASC)", false, null),
            new IndexSpec("email_outbox", "idx_email_outbox_msg_id", "providerMessageId (ASC)", false, null),
            // 13. resend_webhook_events (idempotent Svix event deduplication)
            new IndexSpec("resend_webhook_events", "idx_webhook_svix_id_unique", "svixId (ASC)", true, null),
            // Probe collection (auto-expires after 1h)
            new IndexSpec("mongo_health_checks", "idx_health_ttl", "created_at (ASC)", false, 3600),
            // 14. user_activities (timestamped user activity timeline)
            new IndexSpec("user_activities", "idx_user_activities_user_time", "userId (ASC), occurredAt (DESC)", false, null),
            new IndexSpec("user_activities", "idx_user_activities_time", "occurredAt (DESC)", false, null),
            // 15. user_sessions (opaque tokenHash primary key + user revocation + TTL cleanup)
            new IndexSpec("user_sessions", "idx_user_sessions_user_revoked", "userId (ASC), revoked (ASC)", false, null),
            new IndexSpec("user_sessions", "idx_user_sessions_ttl", "expiresAt (ASC)", false, 0),
            // 16. analyses (full AnalysisRecord documents per owner)
            new IndexSpec("analyses", "idx_analyses_owner_created", "ownerUserId (ASC), createdAt (DESC)", false, null),
            new IndexSpec("analyses", "idx_analyses_created", "createdAt (DESC)", false, null),
            // 17. analysis_jobs, analysis_runs, evidence, findings, recommendations, snapshots, experiments, notes, x_*, usage
            new IndexSpec("analysis_jobs", "idx_analysis_jobs_started", "startedAt (DESC)", false, null),
            new IndexSpec("analysis_runs", "idx_analysis_runs_started", "startedAt (DESC)", false, null),
            new IndexSpec("evidence_records", "idx_evidence_run_code", "analysisRunId (ASC), evidenceCode (ASC)", false, null),
            new IndexSpec("performance_findings", "idx_findings_run_code", "analysisRunId (ASC), findingCode (ASC)", false, null),
            new IndexSpec("intelligence_recommendations", "idx_recs_run_priority", "analysisRunId (ASC), priorityScore (DESC)", false, null),
            new IndexSpec("metric_snapshots", "idx_metric_snapshots_platform_time", "platform (ASC), capturedAt (DESC)", false, null),
            new IndexSpec("growth_experiments", "idx_experiments_created", "createdAt (DESC)", false, null),
            new IndexSpec("experiment_outcomes", "idx_experiment_outcomes_exp_time", "experimentId (ASC), recordedAt (DESC)", false, null),
            new IndexSpec("research_notes", "idx_research_notes_retrieved", "retrievedAt (DESC)", false, null),
            new IndexSpec("x_competitors", "idx_x_competitors_owner_added", "ownerUserId (ASC), addedAt (DESC)", false, null),
            new IndexSpec("x_intel_posts", "idx_x_intel_posts_handle_time", "accountHandle (ASC), retrievedAt (DESC)", false, null),
            new IndexSpec("x_manual_research", "idx_x_manual_research_imported", "importedAt (DESC)", false, null),
            new IndexSpec("provider_usage_records", "idx_provider_usage_created", "createdAt (DESC)", false, null),
            new IndexSpec("grok_usage_logs", "idx_grok_usage_created", "createdAt (DESC)", false, null)
    );

    @Value("${spring.data.mongodb.uri:}")
    private String mongoUri;

    @Value("${spring.data.mongodb.database:trendvex}")
    private String mongoDatabase;

    private volatile MongoClient mongoClient;
    private volatile MongoTemplate mongoTemplate;

    public boolean isConfigured() {
        return StringUtils.hasText(mongoUri);
    }

    /**
     * Returns only the connection scheme ("mongodb+srv", "mongodb", or "unset").
     * Never exposes credentials, hostnames, query parameters, or the full URI.
     */
    public String getConnectionScheme() {
        if (!isConfigured()) return "unset";
        String trimmed = mongoUri.trim().toLowerCase();
        if (trimmed.startsWith("mongodb+srv://")) return "mongodb+srv";
        if (trimmed.startsWith("mongodb://")) return "mongodb";
        return "unknown";
    }

    public String getDatabaseName() {
        return StringUtils.hasText(mongoDatabase) ? mongoDatabase.trim() : "trendvex";
    }

    public MongoTemplate getMongoTemplate() {
        return mongoTemplate;
    }

    private final Environment environment;

    @org.springframework.beans.factory.annotation.Autowired
    public MongoAtlasConfig(Environment environment) {
        this.environment = environment;
    }

    public MongoAtlasConfig() {
        this.environment = null;
    }

    @Bean
    @ConditionalOnMissingBean(MongoOperations.class)
    public MongoOperations mongoOperations() {
        boolean isTestProfile = environment != null
                && Arrays.asList(environment.getActiveProfiles()).contains("test");
        if (!isConfigured()) {
            if (!isTestProfile) {
                throw new IllegalStateException(
                        "SPRING_DATA_MONGODB_URI is required: TRENDVEX uses MongoDB Atlas as its sole database and H2 fallback has been removed.");
            }
            return null;
        }
        initClientIfNeeded();
        if (this.mongoTemplate == null && !isTestProfile) {
            throw new IllegalStateException(
                    "MongoDB Atlas initialization failed. Verify SPRING_DATA_MONGODB_URI and Atlas network access.");
        }
        return this.mongoTemplate;
    }

    @PostConstruct
    public void init() {
        boolean isTestProfile = environment != null
                && Arrays.asList(environment.getActiveProfiles()).contains("test");
        if (!isConfigured()) {
            if (!isTestProfile) {
                throw new IllegalStateException(
                        "SPRING_DATA_MONGODB_URI is required: TRENDVEX uses MongoDB Atlas as its sole database and H2 fallback has been removed.");
            }
            log.info("MongoDB Atlas test profile active with unset URI (isolated test MongoOperations expected).");
            return;
        }
        initClientIfNeeded();
    }

    private synchronized void initClientIfNeeded() {
        if (this.mongoTemplate != null || !isConfigured()) {
            return;
        }
        try {
            ConnectionString cs = new ConnectionString(mongoUri.trim());
            MongoClientSettings settings = MongoClientSettings.builder()
                    .applyConnectionString(cs)
                    .applyToClusterSettings(b -> b.serverSelectionTimeout(10, TimeUnit.SECONDS))
                    .applyToSocketSettings(b -> b
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(15, TimeUnit.SECONDS))
                    .build();
            this.mongoClient = MongoClients.create(settings);
            String dbName = resolveEffectiveDb(cs);
            this.mongoTemplate = new MongoTemplate(this.mongoClient, dbName);
            log.info("MongoDB Atlas client initialized for database '{}' (credentials redacted).", dbName);
            ensureIndexesSafely(this.mongoTemplate);
        } catch (Exception ex) {
            log.error("Failed to initialize MongoDB Atlas client (errorType={}). Check SPRING_DATA_MONGODB_URI format.", ex.getClass().getSimpleName());
            this.mongoTemplate = null;
        }
    }

    @PreDestroy
    public void close() {
        if (this.mongoClient != null) {
            try {
                this.mongoClient.close();
            } catch (Exception ignored) {
            }
        }
    }

    public void ensureIndexesSafely(MongoTemplate template) {
        if (template == null) return;
        try {
            // 1. users (verified accounts)
            IndexOperations usersIdx = template.indexOps("users");
            usersIdx.ensureIndex(new Index().on("normalizedEmail", Sort.Direction.ASC).named("idx_users_normalized_email_unique").unique());
            usersIdx.ensureIndex(new Index().on("googleSub", Sort.Direction.ASC).named("idx_users_google_sub_sparse").sparse());

            // 2. pending_registrations (unique email + TTL cleanup)
            IndexOperations pendingIdx = template.indexOps("pending_registrations");
            pendingIdx.ensureIndex(new Index().on("normalizedEmail", Sort.Direction.ASC).named("idx_pending_reg_normalized_email_unique").unique());
            pendingIdx.ensureIndex(new Index().on("expiresAt", Sort.Direction.ASC).named("idx_pending_reg_ttl").expire(Duration.ZERO));

            // 3. auth_otps (lookup + TTL cleanup; application-level expiry still enforced)
            IndexOperations authOtpIdx = template.indexOps("auth_otps");
            authOtpIdx.ensureIndex(new Index().on("normalizedEmail", Sort.Direction.ASC).on("purpose", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC).named("idx_auth_otps_lookup"));
            authOtpIdx.ensureIndex(new Index().on("expiresAt", Sort.Direction.ASC).named("idx_auth_otps_ttl").expire(Duration.ZERO));

            // 4. password_resets (separate collection for password recovery)
            IndexOperations resetIdx = template.indexOps("password_resets");
            resetIdx.ensureIndex(new Index().on("normalizedEmail", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC).named("idx_password_resets_lookup"));
            resetIdx.ensureIndex(new Index().on("expiresAt", Sort.Direction.ASC).named("idx_password_resets_ttl").expire(Duration.ZERO));

            // 2. social_posts
            IndexOperations postsIdx = template.indexOps("social_posts");
            postsIdx.ensureIndex(new Index().on("platform", Sort.Direction.ASC).on("external_post_id", Sort.Direction.ASC).named("idx_social_posts_platform_ext_unique").unique());
            postsIdx.ensureIndex(new Index().on("owner_user_id", Sort.Direction.ASC).on("retrieved_at", Sort.Direction.DESC).named("idx_social_posts_owner_retrieved"));

            // 3. analytics_snapshots
            IndexOperations snapIdx = template.indexOps("analytics_snapshots");
            snapIdx.ensureIndex(new Index().on("owner_user_id", Sort.Direction.ASC).on("platform", Sort.Direction.ASC).on("captured_at", Sort.Direction.DESC).named("idx_snapshots_owner_platform_captured"));

            // 4. ai_insights
            IndexOperations insightsIdx = template.indexOps("ai_insights");
            insightsIdx.ensureIndex(new Index().on("owner_user_id", Sort.Direction.ASC).on("created_at", Sort.Direction.DESC).named("idx_ai_insights_owner_created"));
            insightsIdx.ensureIndex(new Index().on("analysis_id", Sort.Direction.ASC).on("provider", Sort.Direction.ASC).named("idx_ai_insights_analysis_provider"));

            // 5. enquiries
            IndexOperations enqIdx = template.indexOps("enquiries");
            enqIdx.ensureIndex(new Index().on("created_at", Sort.Direction.DESC).named("idx_enquiries_created"));
            enqIdx.ensureIndex(new Index().on("email", Sort.Direction.ASC).on("created_at", Sort.Direction.DESC).named("idx_enquiries_email_created"));

            // 6. email_verifications (TTL auto-deletes expired OTPs)
            IndexOperations otpIdx = template.indexOps("email_verifications");
            otpIdx.ensureIndex(new Index().on("email", Sort.Direction.ASC).on("purpose", Sort.Direction.ASC).on("created_at", Sort.Direction.DESC).named("idx_email_verifications_lookup"));
            otpIdx.ensureIndex(new Index().on("expires_at", Sort.Direction.ASC).named("idx_email_verifications_ttl").expire(Duration.ZERO));

            // 7. reports
            IndexOperations reportsIdx = template.indexOps("reports");
            reportsIdx.ensureIndex(new Index().on("owner_user_id", Sort.Direction.ASC).on("generated_at", Sort.Direction.DESC).named("idx_reports_owner_generated"));

            // 8. email_delivery_attempts
            IndexOperations edaIdx = template.indexOps("email_delivery_attempts");
            edaIdx.ensureIndex(new Index().on("requestId", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC).named("idx_eda_request_created"));

            // 9. email_outbox
            IndexOperations outboxIdx = template.indexOps("email_outbox");
            outboxIdx.ensureIndex(new Index().on("idempotencyKey", Sort.Direction.ASC).named("idx_email_outbox_idempotency_unique").unique());
            outboxIdx.ensureIndex(new Index().on("status", Sort.Direction.ASC).on("nextAttemptAt", Sort.Direction.ASC).named("idx_email_outbox_poll"));
            outboxIdx.ensureIndex(new Index().on("providerMessageId", Sort.Direction.ASC).named("idx_email_outbox_msg_id").sparse());

            // 10. resend_webhook_events
            IndexOperations whIdx = template.indexOps("resend_webhook_events");
            whIdx.ensureIndex(new Index().on("svixId", Sort.Direction.ASC).named("idx_webhook_svix_id_unique").unique());

            // Probe collection
            IndexOperations healthIdx = template.indexOps("mongo_health_checks");
            healthIdx.ensureIndex(new Index().on("created_at", Sort.Direction.ASC).named("idx_health_ttl").expire(Duration.ofSeconds(3600)));

            // 14. user_activities (timestamped user activity timeline)
            IndexOperations actIdx = template.indexOps("user_activities");
            actIdx.ensureIndex(new Index().on("userId", Sort.Direction.ASC).on("occurredAt", Sort.Direction.DESC).named("idx_user_activities_user_time"));
            actIdx.ensureIndex(new Index().on("occurredAt", Sort.Direction.DESC).named("idx_user_activities_time"));

            // 15. user_sessions (user lookup + TTL cleanup)
            IndexOperations sessIdx = template.indexOps("user_sessions");
            sessIdx.ensureIndex(new Index().on("userId", Sort.Direction.ASC).on("revoked", Sort.Direction.ASC).named("idx_user_sessions_user_revoked"));
            sessIdx.ensureIndex(new Index().on("expiresAt", Sort.Direction.ASC).named("idx_user_sessions_ttl").expire(Duration.ZERO));

            // 16. analyses
            IndexOperations analysesIdx = template.indexOps("analyses");
            analysesIdx.ensureIndex(new Index().on("ownerUserId", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC).named("idx_analyses_owner_created"));
            analysesIdx.ensureIndex(new Index().on("createdAt", Sort.Direction.DESC).named("idx_analyses_created"));

            // 17. intelligence, experiments, X intel & usage indexes
            template.indexOps("analysis_jobs").ensureIndex(new Index().on("startedAt", Sort.Direction.DESC).named("idx_analysis_jobs_started"));
            template.indexOps("analysis_runs").ensureIndex(new Index().on("startedAt", Sort.Direction.DESC).named("idx_analysis_runs_started"));
            template.indexOps("evidence_records").ensureIndex(new Index().on("analysisRunId", Sort.Direction.ASC).on("evidenceCode", Sort.Direction.ASC).named("idx_evidence_run_code"));
            template.indexOps("performance_findings").ensureIndex(new Index().on("analysisRunId", Sort.Direction.ASC).on("findingCode", Sort.Direction.ASC).named("idx_findings_run_code"));
            template.indexOps("intelligence_recommendations").ensureIndex(new Index().on("analysisRunId", Sort.Direction.ASC).on("priorityScore", Sort.Direction.DESC).named("idx_recs_run_priority"));
            template.indexOps("metric_snapshots").ensureIndex(new Index().on("platform", Sort.Direction.ASC).on("capturedAt", Sort.Direction.DESC).named("idx_metric_snapshots_platform_time"));
            template.indexOps("growth_experiments").ensureIndex(new Index().on("createdAt", Sort.Direction.DESC).named("idx_experiments_created"));
            template.indexOps("experiment_outcomes").ensureIndex(new Index().on("experimentId", Sort.Direction.ASC).on("recordedAt", Sort.Direction.DESC).named("idx_experiment_outcomes_exp_time"));
            template.indexOps("research_notes").ensureIndex(new Index().on("retrievedAt", Sort.Direction.DESC).named("idx_research_notes_retrieved"));
            template.indexOps("x_competitors").ensureIndex(new Index().on("ownerUserId", Sort.Direction.ASC).on("addedAt", Sort.Direction.DESC).named("idx_x_competitors_owner_added"));
            template.indexOps("x_intel_posts").ensureIndex(new Index().on("accountHandle", Sort.Direction.ASC).on("retrievedAt", Sort.Direction.DESC).named("idx_x_intel_posts_handle_time"));
            template.indexOps("x_manual_research").ensureIndex(new Index().on("importedAt", Sort.Direction.DESC).named("idx_x_manual_research_imported"));
            template.indexOps("provider_usage_records").ensureIndex(new Index().on("createdAt", Sort.Direction.DESC).named("idx_provider_usage_created"));
            template.indexOps("grok_usage_logs").ensureIndex(new Index().on("createdAt", Sort.Direction.DESC).named("idx_grok_usage_created"));
            template.indexOps("email_outbox").ensureIndex(new Index().on("relatedEntityType", Sort.Direction.ASC).on("relatedEntityId", Sort.Direction.ASC).on("createdAt", Sort.Direction.DESC).named("idx_email_outbox_related"));

            log.info("MongoDB Atlas indexes ensured on database '{}'.", template.getDb().getName());
        } catch (Exception ex) {
            log.warn("MongoDB Atlas index creation deferred (errorType={}). Verify Atlas IP allowlist and credentials.", ex.getClass().getSimpleName());
        }
    }

    private String resolveEffectiveDb(ConnectionString cs) {
        if (StringUtils.hasText(mongoDatabase)) {
            return mongoDatabase.trim();
        }
        return StringUtils.hasText(cs.getDatabase()) ? cs.getDatabase() : "trendvex";
    }
}
