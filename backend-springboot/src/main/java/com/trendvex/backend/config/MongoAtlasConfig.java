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
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Conditional MongoDB Atlas configuration for TRENDVEX.
 *
 * - Reads SPRING_DATA_MONGODB_URI exclusively from backend environment.
 * - Never logs, prints, or exposes the connection URI or credentials.
 * - Preserves existing JPA/H2 database and authentication without migration or deletion.
 * - Safely skips MongoDB initialization when SPRING_DATA_MONGODB_URI is unset.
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
            new IndexSpec("user_activities", "idx_user_activities_time", "occurredAt (DESC)", false, null)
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

    @PostConstruct
    public void init() {
        if (!isConfigured()) {
            log.info("MongoDB Atlas not initialized (SPRING_DATA_MONGODB_URI is unset). Existing JPA/H2 storage remains active.");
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
