package com.trendvex.backend.service;

import com.trendvex.backend.config.MongoAtlasConfig;
import com.trendvex.backend.model.MongoHealthDocument;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reports MongoDB Atlas connection status, indexes, and safe write/read/delete probe results.
 * Never exposes connection URIs, hostnames, usernames, or passwords.
 */
@Service
public class MongoStatusService {

    private final MongoAtlasConfig config;
    private final MongoTemplate overrideTemplate;

    @org.springframework.beans.factory.annotation.Autowired
    public MongoStatusService(MongoAtlasConfig config) {
        this.config = config;
        this.overrideTemplate = null;
    }

    public MongoStatusService(MongoAtlasConfig config, MongoTemplate overrideTemplate) {
        this.config = config;
        this.overrideTemplate = overrideTemplate;
    }

    private MongoTemplate activeTemplate() {
        return overrideTemplate != null ? overrideTemplate : config.getMongoTemplate();
    }

    public Map<String, Object> getStatus() {
        Map<String, Object> out = new LinkedHashMap<>();
        boolean configured = config.isConfigured();
        out.put("configured", configured);
        out.put("connection_type", config.getConnectionScheme());
        out.put("database", config.getDatabaseName());
        out.put("primary_auth_storage", "MONGODB_ATLAS");
        out.put("database_mode", "MONGODB_ONLY");
        out.put("indexes_defined", MongoAtlasConfig.RECOMMENDED_INDEXES.size());
        out.put("indexes", MongoAtlasConfig.RECOMMENDED_INDEXES.stream().map(i -> Map.of(
                "collection", i.collection(),
                "name", i.name(),
                "fields", i.fields(),
                "unique", i.unique()
        )).toList());

        MongoTemplate mongoTemplate = activeTemplate();
        if (!configured || mongoTemplate == null) {
            out.put("connected", false);
            out.put("connection_state", "DISCONNECTED");
            out.put("status", configured ? "CLIENT_INIT_FAILED" : "NOT_CONFIGURED");
            out.put("message", configured
                    ? "SPRING_DATA_MONGODB_URI is set, but the MongoDB client could not initialize. Verify URI format."
                    : "SPRING_DATA_MONGODB_URI is not set. Set it in backend-springboot/.env (or server env) to connect MongoDB Atlas.");
            return out;
        }

        try {
            Document ping = mongoTemplate.getDb().runCommand(new Document("ping", 1));
            boolean ok = ping != null && ping.get("ok") instanceof Number n && n.doubleValue() >= 1.0;
            out.put("connected", ok);
            out.put("connection_state", ok ? "CONNECTED" : "DISCONNECTED");
            out.put("status", ok ? "CONNECTED" : "PING_FAILED");
            out.put("collections_count", listCollectionNamesSafe().size());
            out.put("message", ok
                    ? "Connected to MongoDB Atlas successfully."
                    : "MongoDB Atlas ping returned an unexpected response.");
        } catch (Exception ex) {
            out.put("connected", false);
            out.put("connection_state", "DISCONNECTED");
            out.put("status", "CONNECTION_ERROR");
            out.put("error_type", ex.getClass().getSimpleName());
            out.put("message", sanitizeError(ex));
        }
        return out;
    }

    public Map<String, Object> verifyReadWrite() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("database", config.getDatabaseName());
        out.put("diagnostic_collection", "mongo_health_checks");

        MongoTemplate mongoTemplate = activeTemplate();
        if (!config.isConfigured() || mongoTemplate == null) {
            out.put("verified", false);
            out.put("status", "NOT_CONFIGURED");
            out.put("message", "SPRING_DATA_MONGODB_URI is not configured yet.");
            return out;
        }

        String id = "probe-" + UUID.randomUUID().toString().substring(0, 8);
        try {
            // Ensure indexes first
            config.ensureIndexesSafely(mongoTemplate);

            // 1. Write temporary probe document
            MongoHealthDocument doc = new MongoHealthDocument(id, "trendvex-rw-check", Instant.now());
            mongoTemplate.save(doc);

            // 2. Read back by ID
            MongoHealthDocument found = mongoTemplate.findById(id, MongoHealthDocument.class);
            boolean readOk = found != null && "trendvex-rw-check".equals(found.getProbe());

            // 3. Clean up temporary probe document (zero leftover junk)
            if (found != null) {
                mongoTemplate.remove(found);
            }

            out.put("verified", readOk);
            out.put("write_ok", true);
            out.put("read_ok", readOk);
            out.put("delete_ok", found != null);
            out.put("status", readOk ? "VERIFIED" : "READ_MISMATCH");
            out.put("message", readOk
                    ? "MongoDB Atlas write, read, and delete probe succeeded."
                    : "Write succeeded, but probe document was not read back cleanly.");
        } catch (Exception ex) {
            out.put("verified", false);
            out.put("status", "ERROR");
            out.put("error_type", ex.getClass().getSimpleName());
            out.put("message", sanitizeError(ex));
        }
        return out;
    }

    public Map<String, Long> getCollectionCounts() {
        Map<String, Long> counts = new java.util.TreeMap<>();
        MongoTemplate mongoTemplate = activeTemplate();
        if (mongoTemplate == null) return counts;
        try {
            for (String name : mongoTemplate.getCollectionNames()) {
                counts.put(name, mongoTemplate.getDb().getCollection(name).countDocuments());
            }
        } catch (Exception ex) {
            // Best-effort counts without leaking credentials
        }
        return counts;
    }

    private List<String> listCollectionNamesSafe() {
        MongoTemplate mongoTemplate = activeTemplate();
        if (mongoTemplate == null) return List.of();
        try {
            return mongoTemplate.getCollectionNames().stream().sorted().toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private String sanitizeError(Exception ex) {
        String name = ex.getClass().getSimpleName();
        if (name.contains("Timeout")) {
            return "Connection timed out. Verify your VPS/local IP is allowlisted in MongoDB Atlas Network Access.";
        }
        if (name.contains("Security") || name.contains("Auth")) {
            return "Authentication failed. Verify database username, password (URL-encoded if needed), and user role in MongoDB Atlas.";
        }
        return "MongoDB operation failed (" + name + "). Check Atlas Network Access, DNS SRV resolution, and credentials.";
    }
}
