package com.trendvex.backend.service;

import com.trendvex.backend.config.MongoAtlasConfig;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.mongo.AuthOtpDocument;
import com.trendvex.backend.model.mongo.EnquiryDocument;
import com.trendvex.backend.model.mongo.PasswordResetDocument;
import com.trendvex.backend.model.mongo.PendingRegistrationDocument;
import com.trendvex.backend.model.mongo.UserActivityDocument;
import com.trendvex.backend.model.mongo.UserDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * MongoDB Atlas persistence layer for TRENDVEX authentication collections:
 * - users (verified accounts only, unique normalizedEmail)
 * - pending_registrations (unverified signups until OTP succeeds)
 * - auth_otps (REGISTRATION & LOGIN_OTP hashed single-use OTPs)
 * - password_resets (separate collection for PASSWORD_RESET tokens)
 * - enquiries (independent website contact enquiries)
 *
 * Works seamlessly alongside the existing JPA/H2 setup when SPRING_DATA_MONGODB_URI is unset.
 * Never logs plaintext passwords, OTPs, or credentials.
 */
@Service
public class MongoAuthStoreService {

    private static final Logger log = LoggerFactory.getLogger(MongoAuthStoreService.class);

    private final MongoAtlasConfig config;
    private final MongoTemplate overrideTemplate;

    @org.springframework.beans.factory.annotation.Autowired
    public MongoAuthStoreService(MongoAtlasConfig config) {
        this.config = config;
        this.overrideTemplate = null;
    }

    public MongoAuthStoreService(MongoAtlasConfig config, MongoTemplate overrideTemplate) {
        this.config = config;
        this.overrideTemplate = overrideTemplate;
    }

    public boolean isAvailable() {
        return activeTemplate() != null;
    }

    private MongoTemplate activeTemplate() {
        if (overrideTemplate != null) return overrideTemplate;
        return config != null && config.isConfigured() ? config.getMongoTemplate() : null;
    }

    public Optional<UserDocument> findVerifiedUserByNormalizedEmail(String normalizedEmail) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || normalizedEmail == null || normalizedEmail.isBlank()) return Optional.empty();
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            return Optional.ofNullable(mt.findOne(q, UserDocument.class));
        } catch (Exception ex) {
            log.error("MongoDB users lookup failed (errorType={})", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public void upsertPendingRegistration(
            String registrationId,
            String fullName,
            String normalizedEmail,
            String passwordHash,
            Instant createdAt,
            Instant expiresAt,
            String status
    ) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            PendingRegistrationDocument existing = mt.findOne(q, PendingRegistrationDocument.class);
            PendingRegistrationDocument doc = existing != null ? existing : new PendingRegistrationDocument();
            if (existing == null) {
                doc.setRegistrationId(registrationId);
            }
            doc.setFullName(fullName);
            doc.setNormalizedEmail(normalizedEmail);
            doc.setPasswordHash(passwordHash);
            doc.setCreatedAt(createdAt);
            doc.setExpiresAt(expiresAt);
            doc.setVerificationStatus(status);
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB pending_registrations write failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void updatePendingRegistrationStatus(String normalizedEmail, String status) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            Update u = new Update().set("verificationStatus", status);
            mt.updateFirst(q, u, PendingRegistrationDocument.class);
        } catch (Exception ex) {
            log.error("MongoDB pending_registrations status update failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public Optional<PendingRegistrationDocument> findPendingRegistration(String normalizedEmail) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return Optional.empty();
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            return Optional.ofNullable(mt.findOne(q, PendingRegistrationDocument.class));
        } catch (Exception ex) {
            log.error("MongoDB pending_registrations lookup failed (errorType={})", ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    public void saveAuthOtp(
            String id,
            String normalizedEmail,
            String otpHash,
            String salt,
            String purpose,
            String registrationId,
            String requestIp,
            Instant createdAt,
            Instant expiresAt,
            int maxAttempts,
            String deliveryStatus,
            String providerMessageId,
            String failureReason
    ) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            if ("PASSWORD_RESET".equals(purpose)) {
                // Separate collection — never mix password recovery with registration OTPs
                Query prev = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail).and("consumedAt").is(null));
                mt.updateMulti(prev, new Update().set("consumedAt", createdAt), PasswordResetDocument.class);

                PasswordResetDocument pr = new PasswordResetDocument();
                pr.setId(id);
                pr.setNormalizedEmail(normalizedEmail);
                pr.setOtpHash(otpHash);
                pr.setSalt(salt);
                pr.setRequestIp(requestIp);
                pr.setCreatedAt(createdAt);
                pr.setExpiresAt(expiresAt);
                pr.setAttempts(0);
                pr.setMaxAttempts(maxAttempts);
                pr.setDeliveryStatus(deliveryStatus);
                pr.setProviderMessageId(providerMessageId);
                pr.setFailureReason(failureReason);
                mt.save(pr);
            } else {
                String canonicalPurpose = "SIGNUP_VERIFY".equals(purpose) ? "REGISTRATION" : purpose;
                Query prev = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail)
                        .and("purpose").is(canonicalPurpose)
                        .and("consumedAt").is(null));
                mt.updateMulti(prev, new Update().set("consumedAt", createdAt), AuthOtpDocument.class);

                AuthOtpDocument otpDoc = new AuthOtpDocument();
                otpDoc.setId(id);
                otpDoc.setNormalizedEmail(normalizedEmail);
                otpDoc.setOtpHash(otpHash);
                otpDoc.setSalt(salt);
                otpDoc.setPurpose(canonicalPurpose);
                otpDoc.setRegistrationId(registrationId);
                otpDoc.setRequestIp(requestIp);
                otpDoc.setCreatedAt(createdAt);
                otpDoc.setExpiresAt(expiresAt);
                otpDoc.setAttempts(0);
                otpDoc.setMaxAttempts(maxAttempts);
                otpDoc.setDeliveryStatus(deliveryStatus);
                otpDoc.setProviderMessageId(providerMessageId);
                otpDoc.setFailureReason(failureReason);
                mt.save(otpDoc);
            }
        } catch (Exception ex) {
            log.error("MongoDB OTP write failed (purpose={}, errorType={})", purpose, ex.getClass().getSimpleName());
        }
    }

    public void updateOtpDeliveryResult(
            String id,
            String purpose,
            String deliveryStatus,
            String providerMessageId,
            String failureReason,
            Instant consumedAtIfFailed
    ) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("_id").is(id));
            Update u = new Update()
                    .set("deliveryStatus", deliveryStatus)
                    .set("providerMessageId", providerMessageId)
                    .set("failureReason", failureReason);
            if (consumedAtIfFailed != null) {
                u.set("consumedAt", consumedAtIfFailed);
            }
            if ("PASSWORD_RESET".equals(purpose)) {
                mt.updateFirst(q, u, PasswordResetDocument.class);
            } else {
                mt.updateFirst(q, u, AuthOtpDocument.class);
            }
        } catch (Exception ex) {
            log.error("MongoDB OTP delivery update failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void recordOtpVerificationOutcome(String id, String purpose, int attempts, Instant consumedAt) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("_id").is(id));
            Update u = new Update().set("attempts", attempts);
            if (consumedAt != null) {
                u.set("consumedAt", consumedAt);
            }
            if ("PASSWORD_RESET".equals(purpose)) {
                mt.updateFirst(q, u, PasswordResetDocument.class);
            } else {
                mt.updateFirst(q, u, AuthOtpDocument.class);
            }
        } catch (Exception ex) {
            log.error("MongoDB OTP attempt update failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void promoteVerifiedUser(AppUser user) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || user == null || !user.isEmailVerified()) return;
        try {
            String norm = user.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
            Query q = Query.query(Criteria.where("normalizedEmail").is(norm));
            UserDocument existing = mt.findOne(q, UserDocument.class);
            UserDocument doc = existing != null ? existing : new UserDocument();
            doc.setId(existing != null ? existing.getId() : user.getId());
            doc.setFullName(user.getFullName());
            doc.setEmail(user.getEmail());
            doc.setNormalizedEmail(norm);
            doc.setPasswordHash(user.getPasswordHash());
            doc.setAvatarUrl(user.getAvatarUrl());
            doc.setAuthProvider(user.getAuthProvider() != null ? user.getAuthProvider() : "EMAIL");
            doc.setGoogleSub(user.getGoogleSub());
            doc.setEmailVerified(true);
            doc.setAccountStatus(user.getDeletionRequestedAt() != null ? "PENDING_DELETION" : "ACTIVE");
            doc.setRole(user.getRole());
            doc.setCreatedAt(existing != null && existing.getCreatedAt() != null ? existing.getCreatedAt() : user.getCreatedAt());
            doc.setUpdatedAt(Instant.now());
            mt.save(doc);

            // Remove promoted pending registration cleanly
            mt.remove(Query.query(Criteria.where("normalizedEmail").is(norm)), PendingRegistrationDocument.class);
        } catch (Exception ex) {
            log.error("MongoDB users promotion failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void recordLastLogin(String normalizedEmail, Instant loginAt) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            mt.updateFirst(q, new Update().set("lastLoginAt", loginAt).set("updatedAt", loginAt), UserDocument.class);
        } catch (Exception ex) {
            log.error("MongoDB lastLoginAt update failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    /**
     * Upserts any user record (verified or pending) into MongoDB 'users' without deleting local H2 data.
     * Preserves the earliest createdAt and latest lastLoginAt timestamp.
     */
    public void upsertUserSnapshot(AppUser user, Instant lastLoginAt) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || user == null || user.getEmail() == null || user.getEmail().isBlank()) return;
        try {
            String norm = user.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
            Query q = Query.query(Criteria.where("normalizedEmail").is(norm));
            UserDocument existing = mt.findOne(q, UserDocument.class);
            UserDocument doc = existing != null ? existing : new UserDocument();
            doc.setId(existing != null ? existing.getId() : user.getId());
            doc.setFullName(user.getFullName());
            doc.setEmail(user.getEmail());
            doc.setNormalizedEmail(norm);
            doc.setPasswordHash(user.getPasswordHash());
            doc.setAvatarUrl(user.getAvatarUrl());
            doc.setAuthProvider(user.getAuthProvider() != null ? user.getAuthProvider() : "EMAIL");
            doc.setGoogleSub(user.getGoogleSub());
            doc.setEmailVerified(user.isEmailVerified());
            String status = user.getDeletionRequestedAt() != null
                    ? "PENDING_DELETION"
                    : (user.isEmailVerified() ? "ACTIVE" : "PENDING_VERIFICATION");
            doc.setAccountStatus(status);
            doc.setRole(user.getRole());
            doc.setCreatedAt(existing != null && existing.getCreatedAt() != null ? existing.getCreatedAt() : user.getCreatedAt());
            doc.setUpdatedAt(user.getUpdatedAt() != null ? user.getUpdatedAt() : Instant.now());
            if (lastLoginAt != null) {
                Instant prev = existing != null ? existing.getLastLoginAt() : null;
                doc.setLastLoginAt(prev == null || lastLoginAt.isAfter(prev) ? lastLoginAt : prev);
            }
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB users snapshot upsert failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    /**
     * Records a timestamped user activity document in 'user_activities' (idempotent when deterministic id is supplied).
     */
    public void recordActivity(
            String id,
            String userId,
            String normalizedEmail,
            String eventType,
            String description,
            String userAgent,
            java.util.Map<String, Object> metadata,
            Instant occurredAt
    ) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            UserActivityDocument doc = new UserActivityDocument();
            doc.setId(id != null && !id.isBlank() ? id : java.util.UUID.randomUUID().toString());
            doc.setUserId(userId);
            doc.setNormalizedEmail(normalizedEmail != null ? normalizedEmail.trim().toLowerCase(java.util.Locale.ROOT) : null);
            doc.setEventType(eventType);
            doc.setDescription(description);
            if (userAgent != null && userAgent.length() > 260) {
                doc.setUserAgent(userAgent.substring(0, 260));
            } else {
                doc.setUserAgent(userAgent);
            }
            doc.setMetadata(metadata);
            Instant ts = occurredAt != null ? occurredAt : Instant.now();
            doc.setOccurredAt(ts);
            doc.setCreatedAt(Instant.now());
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB user_activities write failed (eventType={}, errorType={})", eventType, ex.getClass().getSimpleName());
        }
    }

    public void recordActivity(
            String userId,
            String normalizedEmail,
            String eventType,
            String description,
            String userAgent,
            java.util.Map<String, Object> metadata
    ) {
        recordActivity(null, userId, normalizedEmail, eventType, description, userAgent, metadata, Instant.now());
    }

    public void updateUserPasswordHash(String normalizedEmail, String passwordHash, String authProvider) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return;
        try {
            Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail));
            Update u = new Update().set("passwordHash", passwordHash).set("updatedAt", Instant.now());
            if (authProvider != null) {
                u.set("authProvider", authProvider);
            }
            mt.updateFirst(q, u, UserDocument.class);
        } catch (Exception ex) {
            log.error("MongoDB password update failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void saveEnquiry(ContactEnquiry enquiry) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || enquiry == null) return;
        try {
            EnquiryDocument doc = new EnquiryDocument();
            doc.setId(enquiry.getId());
            doc.setName(enquiry.getName());
            doc.setEmail(enquiry.getEmail());
            doc.setCompany(enquiry.getCompany());
            doc.setSubject(enquiry.getSubject());
            doc.setMessage(enquiry.getMessage());
            doc.setReceiverEmail(enquiry.getReceiverEmail());
            doc.setEmailDeliveryStatus(enquiry.getEmailDeliveryStatus());
            doc.setEmailNotificationPending(enquiry.isEmailNotificationPending());
            doc.setEmailRetryCount(enquiry.getEmailRetryCount());
            doc.setEmailNextRetryAt(enquiry.getEmailNextRetryAt());
            doc.setEmailProviderMessageId(enquiry.getEmailProviderMessageId());
            doc.setEmailFailureDetail(enquiry.getEmailDeliveryDetail());
            doc.setCreatedAt(enquiry.getCreatedAt());
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB enquiry mirror write failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void saveDeliveryAttempt(com.trendvex.backend.model.EmailDeliveryAttempt attempt) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || attempt == null) return;
        try {
            com.trendvex.backend.model.mongo.EmailDeliveryAttemptDocument doc = new com.trendvex.backend.model.mongo.EmailDeliveryAttemptDocument();
            doc.setId(attempt.getId());
            doc.setRequestId(attempt.getRequestId());
            doc.setPurpose(attempt.getPurpose());
            doc.setMaskedRecipient(attempt.getMaskedRecipient());
            doc.setSenderDomain(attempt.getSenderDomain());
            doc.setStatus(attempt.getStatus());
            doc.setErrorCode(attempt.getErrorCode());
            doc.setHttpStatus(attempt.getHttpStatus());
            doc.setProviderMessageId(attempt.getProviderMessageId());
            doc.setFailureDetail(attempt.getFailureDetail());
            doc.setCreatedAt(attempt.getCreatedAt());
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB email_delivery_attempts write failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void saveOutboxItem(com.trendvex.backend.model.EmailOutboxItem item) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || item == null) return;
        try {
            com.trendvex.backend.model.mongo.EmailOutboxDocument doc = new com.trendvex.backend.model.mongo.EmailOutboxDocument();
            doc.setId(item.getId());
            doc.setIdempotencyKey(item.getIdempotencyKey());
            doc.setJobType(item.getJobType());
            doc.setRelatedEntityType(item.getRelatedEntityType());
            doc.setRelatedEntityId(item.getRelatedEntityId());
            doc.setRecipientEmail(item.getRecipientEmail());
            doc.setReplyToEmail(item.getReplyToEmail());
            doc.setSubject(item.getSubject());
            doc.setHtmlBody(item.getHtmlBody());
            doc.setTextBody(item.getTextBody());
            doc.setStatus(item.getStatus());
            doc.setAttempts(item.getAttempts());
            doc.setMaxAttempts(item.getMaxAttempts());
            doc.setNextAttemptAt(item.getNextAttemptAt());
            doc.setProviderMessageId(item.getProviderMessageId());
            doc.setLastErrorCode(item.getLastErrorCode());
            doc.setLastErrorMessage(item.getLastErrorMessage());
            doc.setLastHttpStatus(item.getLastHttpStatus());
            doc.setApiAcceptedAt(item.getApiAcceptedAt());
            doc.setDeliveredAt(item.getDeliveredAt());
            doc.setBouncedAt(item.getBouncedAt());
            doc.setLastAttemptAt(item.getLastAttemptAt());
            doc.setCreatedAt(item.getCreatedAt());
            doc.setUpdatedAt(item.getUpdatedAt());
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB email_outbox mirror write failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public void saveSocialPost(com.trendvex.backend.model.AnalysisRecord record, java.util.Map<String, Object> metrics) {
        MongoTemplate mt = activeTemplate();
        if (mt == null || record == null) return;
        try {
            String extId = (record.getContentId() != null && !record.getContentId().isBlank())
                    ? record.getContentId()
                    : record.getId();
            Query existingQ = Query.query(Criteria.where("platform").is(record.getPlatform())
                    .and("external_post_id").is(extId));
            com.trendvex.backend.model.mongo.SocialPostDocument existing =
                    mt.findOne(existingQ, com.trendvex.backend.model.mongo.SocialPostDocument.class);
            com.trendvex.backend.model.mongo.SocialPostDocument doc =
                    existing != null ? existing : new com.trendvex.backend.model.mongo.SocialPostDocument();
            doc.setId(existing != null ? existing.getId() : record.getId());
            doc.setOwnerUserId(record.getOwnerUserId());
            doc.setPlatform(record.getPlatform());
            doc.setExternalPostId(extId);
            doc.setAccountHandle(record.getCreator());
            doc.setAuthorName(record.getCreator());
            doc.setText(record.getTitle());
            doc.setUrl(record.getNormalizedUrl());
            doc.setMetrics(metrics);
            doc.setProvenance(record.isDemo() ? "DEMO" : ("live_success".equals(record.getRetrievalStatus()) ? "API_REPORTED" : "PUBLIC_METADATA"));
            doc.setPublishedAt(record.getPublishedAt());
            doc.setRetrievedAt(record.getCreatedAt() != null ? record.getCreatedAt() : Instant.now());
            mt.save(doc);
        } catch (Exception ex) {
            log.error("MongoDB social_posts write failed (errorType={})", ex.getClass().getSimpleName());
        }
    }

    public Optional<AuthOtpDocument> findLatestActiveAuthOtp(String normalizedEmail, String purpose) {
        MongoTemplate mt = activeTemplate();
        if (mt == null) return Optional.empty();
        String canonicalPurpose = "SIGNUP_VERIFY".equals(purpose) ? "REGISTRATION" : purpose;
        Query q = Query.query(Criteria.where("normalizedEmail").is(normalizedEmail)
                        .and("purpose").is(canonicalPurpose)
                        .and("consumedAt").is(null))
                .with(Sort.by(Sort.Direction.DESC, "createdAt"))
                .limit(1);
        return Optional.ofNullable(mt.findOne(q, AuthOtpDocument.class));
    }
}
