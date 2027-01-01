package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.MongoAtlasConfig;
import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.EmailDeliveryAttempt;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.EmailDeliveryAttemptRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Idempotently syncs existing local H2 users, timestamped sessions/activities,
 * saved social post analyses, enquiries, and email logs into MongoDB Atlas.
 *
 * - Strictly read-only on H2 (never modifies or deletes local records).
 * - Uses deterministic IDs so repeated runs never duplicate MongoDB documents.
 * - Never copies plaintext passwords, OTPs, session tokens, or API secrets.
 */
@Service
public class MongoBackfillService {

    private static final Logger log = LoggerFactory.getLogger(MongoBackfillService.class);

    private final MongoAtlasConfig mongoConfig;
    private final MongoAuthStoreService mongoAuthStore;
    private final AppUserRepository userRepo;
    private final UserSessionRepository sessionRepo;
    private final AnalysisRecordRepository analysisRepo;
    private final ContactEnquiryRepository enquiryRepo;
    private final EmailOutboxRepository outboxRepo;
    private final EmailDeliveryAttemptRepository attemptRepo;
    private final ObjectMapper objectMapper;

    public MongoBackfillService(
            MongoAtlasConfig mongoConfig,
            MongoAuthStoreService mongoAuthStore,
            AppUserRepository userRepo,
            UserSessionRepository sessionRepo,
            AnalysisRecordRepository analysisRepo,
            ContactEnquiryRepository enquiryRepo,
            EmailOutboxRepository outboxRepo,
            EmailDeliveryAttemptRepository attemptRepo,
            ObjectMapper objectMapper
    ) {
        this.mongoConfig = mongoConfig;
        this.mongoAuthStore = mongoAuthStore;
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
        this.analysisRepo = analysisRepo;
        this.enquiryRepo = enquiryRepo;
        this.outboxRepo = outboxRepo;
        this.attemptRepo = attemptRepo;
        this.objectMapper = objectMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void autoSyncOnStartup() {
        if (!mongoAuthStore.isAvailable()) {
            return;
        }
        try {
            Map<String, Object> result = syncAllFromLocalDb();
            log.info("MongoDB Atlas startup sync complete: {}", result);
        } catch (Exception ex) {
            log.warn("MongoDB Atlas startup sync skipped (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public Map<String, Object> syncAllFromLocalDb() {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!mongoAuthStore.isAvailable()) {
            out.put("synced", false);
            out.put("message", "MongoDB Atlas is not connected.");
            return out;
        }

        List<AppUser> users = userRepo.findAll();
        List<UserSession> sessions = new java.util.ArrayList<>(sessionRepo.findAll());
        List<AnalysisRecord> analyses = analysisRepo.findAll();
        List<ContactEnquiry> enquiries = enquiryRepo.findAll();
        List<EmailOutboxItem> outboxItems = outboxRepo.findAll();
        List<EmailDeliveryAttempt> attempts = attemptRepo.findAll();

        // Map userId -> user email + latest login timestamp from sessions
        Map<String, String> userEmailById = new HashMap<>();
        for (AppUser u : users) {
            if (u.getEmail() != null) {
                userEmailById.put(u.getId(), u.getEmail().trim().toLowerCase(Locale.ROOT));
            }
        }
        Map<String, Instant> latestLoginByUserId = new HashMap<>();
        for (UserSession s : sessions) {
            if (s.getUserId() == null || s.getCreatedAt() == null) continue;
            latestLoginByUserId.merge(s.getUserId(), s.getCreatedAt(),
                    (a, b) -> a.isAfter(b) ? a : b);
        }

        int usersSynced = 0;
        int activitiesSynced = 0;

        for (AppUser u : users) {
            Instant lastLogin = latestLoginByUserId.get(u.getId());
            mongoAuthStore.upsertUserSnapshot(u, lastLogin);
            usersSynced++;

            String normEmail = u.getEmail() != null ? u.getEmail().trim().toLowerCase(Locale.ROOT) : null;
            mongoAuthStore.recordActivity(
                    "reg-" + u.getId(),
                    u.getId(),
                    normEmail,
                    "USER_REGISTERED",
                    "Account created via " + (u.getAuthProvider() != null ? u.getAuthProvider() : "EMAIL"),
                    null,
                    Map.of("email_verified", u.isEmailVerified(), "role", u.getRole()),
                    u.getCreatedAt()
            );
            activitiesSynced++;
        }

        // Sync login sessions as timestamped LOGIN activity events (NEVER store tokenHash)
        int sessionsLogged = 0;
        sessions.sort(Comparator.comparing(UserSession::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        for (UserSession s : sessions) {
            String suffix = s.getTokenHash() != null && s.getTokenHash().length() >= 16
                    ? s.getTokenHash().substring(0, 16)
                    : String.valueOf(sessionsLogged);
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("revoked", s.isRevoked());
            if (s.getExpiresAt() != null) {
                meta.put("expires_at", s.getExpiresAt().toString());
            }
            mongoAuthStore.recordActivity(
                    "session-" + suffix,
                    s.getUserId(),
                    userEmailById.get(s.getUserId()),
                    "LOGIN",
                    "User signed in",
                    s.getUserAgent(),
                    meta,
                    s.getCreatedAt()
            );
            sessionsLogged++;
            activitiesSynced++;
        }

        // Sync saved social post analyses
        int postsSynced = 0;
        for (AnalysisRecord r : analyses) {
            Map<String, Object> metrics = parseMetricsSafe(r.getMetricsJson());
            mongoAuthStore.saveSocialPost(r, metrics);
            postsSynced++;

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("platform", r.getPlatform());
            meta.put("content_type", r.getContentType());
            meta.put("url", r.getNormalizedUrl());
            meta.put("analysis_id", r.getId());
            mongoAuthStore.recordActivity(
                    "analysis-" + r.getId(),
                    r.getOwnerUserId(),
                    r.getOwnerUserId() != null ? userEmailById.get(r.getOwnerUserId()) : null,
                    "ANALYSIS_CREATED",
                    "Analysed " + r.getPlatform() + " " + r.getContentType(),
                    null,
                    meta,
                    r.getCreatedAt()
            );
            activitiesSynced++;
        }

        // Sync website enquiries
        int enquiriesSynced = 0;
        for (ContactEnquiry e : enquiries) {
            mongoAuthStore.saveEnquiry(e);
            enquiriesSynced++;

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("enquiry_id", e.getId());
            meta.put("subject", e.getSubject());
            meta.put("email_delivery_status", e.getEmailDeliveryStatus());
            mongoAuthStore.recordActivity(
                    "enquiry-" + e.getId(),
                    null,
                    e.getEmail() != null ? e.getEmail().trim().toLowerCase(Locale.ROOT) : null,
                    "ENQUIRY_SUBMITTED",
                    "Submitted contact enquiry: " + (e.getSubject() != null ? e.getSubject() : "General"),
                    null,
                    meta,
                    e.getCreatedAt()
            );
            activitiesSynced++;
        }

        int outboxSynced = 0;
        for (EmailOutboxItem item : outboxItems) {
            mongoAuthStore.saveOutboxItem(item);
            outboxSynced++;
        }

        int attemptsSynced = 0;
        for (EmailDeliveryAttempt attempt : attempts) {
            mongoAuthStore.saveDeliveryAttempt(attempt);
            attemptsSynced++;
        }

        out.put("synced", true);
        out.put("database", mongoConfig.getDatabaseName());
        out.put("users_synced", usersSynced);
        out.put("sessions_logged", sessionsLogged);
        out.put("social_posts_synced", postsSynced);
        out.put("enquiries_synced", enquiriesSynced);
        out.put("activities_synced", activitiesSynced);
        out.put("outbox_synced", outboxSynced);
        out.put("delivery_attempts_synced", attemptsSynced);
        out.put("collection_counts", getCollectionCounts());
        return out;
    }

    public Map<String, Long> getCollectionCounts() {
        Map<String, Long> counts = new TreeMap<>();
        MongoTemplate mt = mongoConfig.getMongoTemplate();
        if (mt == null) return counts;
        try {
            for (String name : mt.getCollectionNames()) {
                counts.put(name, mt.getDb().getCollection(name).countDocuments());
            }
        } catch (Exception ex) {
            log.warn("Failed to read MongoDB collection counts (errorType={})", ex.getClass().getSimpleName());
        }
        return counts;
    }

    private Map<String, Object> parseMetricsSafe(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
