package com.trendvex.migrator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Standalone, one-time offline H2-to-MongoDB migration utility.
 *
 * Safety invariants:
 * - Never runs automatically during Spring Boot startup.
 * - Opens H2 strictly read-only (ACCESS_MODE_DATA=r;IFEXISTS=TRUE for file URLs).
 * - Defaults target database to 'trendvex_migration_staging'.
 * - Refuses to target 'trendvex' unless '--allow-production-target' is explicitly passed.
 * - Preserves all 23 entity types, original IDs, relationships, hashes, and JSON payloads.
 * - Produces a verifiable JSON migration manifest with source, migrated, skipped, and failed counts.
 */
public class H2ToMongoMigrator {

    public static final String DEFAULT_STAGING_DB = "trendvex_migration_staging";
    public static final String PRODUCTION_DB = "trendvex";

    public enum ConflictPolicy {
        SKIP_EXISTING,
        UPSERT
    }

    public record TableMapping(String h2Table, String mongoCollection, String h2IdColumn, boolean splitByOtpPurpose) {}

    public static final List<TableMapping> TABLE_MAPPINGS = List.of(
            new TableMapping("app_users", "users", "id", false),
            new TableMapping("user_sessions", "user_sessions", "token_hash", false),
            new TableMapping("auth_otp_tokens", "auth_otps", "id", true),
            new TableMapping("social_accounts", "social_accounts", "platform", false),
            new TableMapping("analysis_jobs", "analysis_jobs", "id", false),
            new TableMapping("analyses", "analyses", "id", false),
            new TableMapping("analysis_runs", "analysis_runs", "id", false),
            new TableMapping("evidence_records", "evidence_records", "id", false),
            new TableMapping("performance_findings", "performance_findings", "id", false),
            new TableMapping("intelligence_recommendations", "intelligence_recommendations", "id", false),
            new TableMapping("metric_snapshots", "metric_snapshots", "id", false),
            new TableMapping("growth_experiments", "growth_experiments", "id", false),
            new TableMapping("experiment_outcomes", "experiment_outcomes", "id", false),
            new TableMapping("research_notes", "research_notes", "id", false),
            new TableMapping("x_competitors", "x_competitors", "handle", false),
            new TableMapping("x_intel_posts", "x_intel_posts", "post_id", false),
            new TableMapping("x_manual_research", "x_manual_research", "id", false),
            new TableMapping("provider_usage_records", "provider_usage_records", "id", false),
            new TableMapping("grok_usage_logs", "grok_usage_logs", "id", false),
            new TableMapping("contact_enquiries", "enquiries", "id", false),
            new TableMapping("email_outbox", "email_outbox", "id", false),
            new TableMapping("email_delivery_attempts", "email_delivery_attempts", "id", false),
            new TableMapping("resend_webhook_events", "resend_webhook_events", "svix_id", false)
    );

    public record EntityMigrationStats(
            String h2Table,
            String mongoCollection,
            long sourceCount,
            long migratedCount,
            long skippedCount,
            long failedCount,
            long destinationCount
    ) {}

    public static void main(String[] args) throws Exception {
        String h2Url = null;
        String h2User = "sa";
        String h2Password = "";
        String mongoUri = System.getenv("SPRING_DATA_MONGODB_URI");
        String targetDb = DEFAULT_STAGING_DB;
        ConflictPolicy conflictPolicy = ConflictPolicy.SKIP_EXISTING;
        boolean allowProd = false;
        Path manifestOut = Path.of("migration-manifest-" + Instant.now().toEpochMilli() + ".json");

        for (String arg : args) {
            if (arg.startsWith("--h2-url=")) h2Url = arg.substring("--h2-url=".length());
            else if (arg.startsWith("--h2-user=")) h2User = arg.substring("--h2-user=".length());
            else if (arg.startsWith("--h2-password=")) h2Password = arg.substring("--h2-password=".length());
            else if (arg.startsWith("--mongo-uri=")) mongoUri = arg.substring("--mongo-uri=".length());
            else if (arg.startsWith("--target-db=")) targetDb = arg.substring("--target-db=".length());
            else if (arg.startsWith("--conflict-policy=")) {
                conflictPolicy = ConflictPolicy.valueOf(arg.substring("--conflict-policy=".length()).trim().toUpperCase(Locale.ROOT));
            } else if ("--allow-production-target".equals(arg)) {
                allowProd = true;
            } else if (arg.startsWith("--manifest-out=")) {
                manifestOut = Path.of(arg.substring("--manifest-out=".length()));
            }
        }

        if (h2Url == null || h2Url.isBlank()) {
            throw new IllegalArgumentException("Missing required --h2-url=jdbc:h2:file:/path/to/backup/trendvex");
        }
        if (mongoUri == null || mongoUri.isBlank()) {
            throw new IllegalArgumentException("Missing MongoDB URI (pass --mongo-uri=... or set SPRING_DATA_MONGODB_URI)");
        }
        if (PRODUCTION_DB.equalsIgnoreCase(targetDb.trim()) && !allowProd) {
            throw new IllegalStateException("Refusing to write directly to production database '" + PRODUCTION_DB
                    + "' without --allow-production-target. Default staging DB is '" + DEFAULT_STAGING_DB + "'.");
        }

        String readOnlyUrl = enforceReadOnlyH2Url(h2Url);
        try (Connection conn = DriverManager.getConnection(readOnlyUrl, h2User, h2Password);
             MongoClient client = MongoClients.create(mongoUri.trim())) {
            MongoDatabase db = client.getDatabase(targetDb.trim());
            Map<String, Object> manifest = migrate(conn, db, conflictPolicy, targetDb.trim());
            ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
            Files.writeString(manifestOut, mapper.writeValueAsString(manifest));
            System.out.println("Migration complete. Manifest written to: " + manifestOut.toAbsolutePath());
        }
    }

    public static String enforceReadOnlyH2Url(String h2Url) {
        String trimmed = h2Url.trim();
        if (trimmed.startsWith("jdbc:h2:file:") && !trimmed.contains("ACCESS_MODE_DATA=")) {
            return trimmed + ";ACCESS_MODE_DATA=r;IFEXISTS=TRUE";
        }
        return trimmed;
    }

    public static Map<String, Object> migrate(
            Connection h2Conn,
            MongoDatabase mongoDb,
            ConflictPolicy conflictPolicy,
            String targetDbName
    ) throws Exception {
        List<EntityMigrationStats> statsList = new ArrayList<>();
        long totalSource = 0;
        long totalMigrated = 0;
        long totalSkipped = 0;
        long totalFailed = 0;

        for (TableMapping tm : TABLE_MAPPINGS) {
            if (!tableExists(h2Conn, tm.h2Table())) {
                statsList.add(new EntityMigrationStats(tm.h2Table(), tm.mongoCollection(), 0, 0, 0, 0,
                        mongoDb.getCollection(tm.mongoCollection()).countDocuments()));
                continue;
            }
            EntityMigrationStats st = migrateTable(h2Conn, mongoDb, tm, conflictPolicy);
            statsList.add(st);
            totalSource += st.sourceCount();
            totalMigrated += st.migratedCount();
            totalSkipped += st.skippedCount();
            totalFailed += st.failedCount();
        }

        Map<String, Object> manifest = new LinkedHashMap<>();
        manifest.put("migrated_at", Instant.now().toString());
        manifest.put("target_database", targetDbName);
        manifest.put("conflict_policy", conflictPolicy.name());
        manifest.put("entity_types_checked", TABLE_MAPPINGS.size());
        manifest.put("total_source_records", totalSource);
        manifest.put("total_migrated", totalMigrated);
        manifest.put("total_skipped", totalSkipped);
        manifest.put("total_failed", totalFailed);
        manifest.put("tables", statsList);
        return manifest;
    }

    private static EntityMigrationStats migrateTable(
            Connection conn,
            MongoDatabase mongoDb,
            TableMapping tm,
            ConflictPolicy policy
    ) throws Exception {
        long sourceCount = 0;
        long migrated = 0;
        long skipped = 0;
        long failed = 0;

        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM " + tm.h2Table());
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int cols = meta.getColumnCount();

            while (rs.next()) {
                sourceCount++;
                try {
                    Document doc = mapRowToMongoDocument(rs, meta, cols, tm);
                    String targetCollection = tm.mongoCollection();
                    if (tm.splitByOtpPurpose() && "PASSWORD_RESET".equalsIgnoreCase(doc.getString("purpose"))) {
                        targetCollection = "password_resets";
                    }
                    MongoCollection<Document> col = mongoDb.getCollection(targetCollection);
                    Object id = doc.get("_id");
                    boolean exists = id != null && col.countDocuments(Filters.eq("_id", id)) > 0;

                    if (exists && policy == ConflictPolicy.SKIP_EXISTING) {
                        skipped++;
                        continue;
                    }
                    if (policy == ConflictPolicy.UPSERT) {
                        col.replaceOne(Filters.eq("_id", id), doc, new ReplaceOptions().upsert(true));
                    } else {
                        col.insertOne(doc);
                    }
                    migrated++;
                } catch (Exception rowEx) {
                    failed++;
                }
            }
        }
        long destCount = mongoDb.getCollection(tm.mongoCollection()).countDocuments();
        if (tm.splitByOtpPurpose()) {
            destCount += mongoDb.getCollection("password_resets").countDocuments();
        }
        return new EntityMigrationStats(tm.h2Table(), tm.mongoCollection(), sourceCount, migrated, skipped, failed, destCount);
    }

    static Document mapRowToMongoDocument(
            ResultSet rs,
            ResultSetMetaData meta,
            int cols,
            TableMapping tm
    ) throws Exception {
        Document doc = new Document();
        for (int i = 1; i <= cols; i++) {
            String colName = meta.getColumnLabel(i).toLowerCase(Locale.ROOT);
            Object val = rs.getObject(i);
            if (val instanceof Timestamp ts) {
                val = Date.from(ts.toInstant());
            } else if (val instanceof java.sql.Clob clob) {
                val = clob.getSubString(1, (int) clob.length());
            }

            if (colName.equals(tm.h2IdColumn())) {
                doc.put("_id", val != null ? String.valueOf(val) : null);
                continue;
            }
            doc.put(toMongoFieldName(tm.h2Table(), colName), val);
        }

        // Normalize fields required by MongoDB unique & lookup indexes
        if ("app_users".equals(tm.h2Table())) {
            String email = doc.getString("email");
            doc.put("normalizedEmail", email != null ? email.trim().toLowerCase(Locale.ROOT) : null);
            boolean verified = Boolean.TRUE.equals(doc.getBoolean("emailVerified"));
            doc.put("accountStatus", doc.get("deletionRequestedAt") != null
                    ? "PENDING_DELETION"
                    : (verified ? "ACTIVE" : "PENDING_VERIFICATION"));
        } else if ("auth_otp_tokens".equals(tm.h2Table())) {
            String email = doc.getString("email");
            doc.put("normalizedEmail", email != null ? email.trim().toLowerCase(Locale.ROOT) : null);
        }
        return doc;
    }

    private static String toMongoFieldName(String table, String colName) {
        if ("auth_otp_tokens".equals(table) && "used_at".equals(colName)) {
            return "consumedAt";
        }
        if ("email_outbox".equals(table) || "email_delivery_attempts".equals(table)
                || "resend_webhook_events".equals(table) || "app_users".equals(table)
                || "user_sessions".equals(table) || "auth_otp_tokens".equals(table)
                || "analyses".equals(table) || "analysis_jobs".equals(table)
                || "analysis_runs".equals(table) || "evidence_records".equals(table)
                || "performance_findings".equals(table) || "intelligence_recommendations".equals(table)
                || "metric_snapshots".equals(table) || "growth_experiments".equals(table)
                || "experiment_outcomes".equals(table) || "research_notes".equals(table)
                || "x_competitors".equals(table) || "x_intel_posts".equals(table)
                || "x_manual_research".equals(table) || "provider_usage_records".equals(table)
                || "grok_usage_logs".equals(table) || "social_accounts".equals(table)) {
            // Preserve exact snake_case fields for enquiries; convert camelCase for Mongo entities
            return snakeToCamel(colName);
        }
        // enquiries keeps snake_case fields matching EnquiryDocument / ContactEnquiry @Field
        return colName;
    }

    private static String snakeToCamel(String s) {
        if ("is_demo".equals(s)) return "demo";
        StringBuilder sb = new StringBuilder();
        boolean nextUpper = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '_') {
                nextUpper = true;
            } else if (nextUpper) {
                sb.append(Character.toUpperCase(ch));
                nextUpper = false;
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static boolean tableExists(Connection conn, String tableName) {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName.toUpperCase(Locale.ROOT), null)) {
            if (rs.next()) return true;
        } catch (Exception ignored) {
        }
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, null)) {
            return rs.next();
        } catch (Exception ignored) {
            return false;
        }
    }
}
