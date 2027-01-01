package com.trendvex.backend;

import com.trendvex.backend.model.AnalysisRecord;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.AuthOtpToken;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.model.Experiment;
import com.trendvex.backend.model.ExperimentOutcome;
import com.trendvex.backend.model.ProviderUsageRecord;
import com.trendvex.backend.model.ResearchNote;
import com.trendvex.backend.model.ResendWebhookEvent;
import com.trendvex.backend.model.SocialAccount;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.model.XCompetitor;
import com.trendvex.backend.repository.AnalysisRecordRepository;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.AuthOtpTokenRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.repository.ExperimentOutcomeRepository;
import com.trendvex.backend.repository.ExperimentRepository;
import com.trendvex.backend.repository.ProviderUsageRecordRepository;
import com.trendvex.backend.repository.ResearchNoteRepository;
import com.trendvex.backend.repository.ResendWebhookEventRepository;
import com.trendvex.backend.repository.SocialAccountRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.repository.XCompetitorRepository;
import com.trendvex.backend.service.AuthService;
import com.trendvex.backend.service.EmailOutboxWorkerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies MongoDB-only persistence behavior, atomic concurrency guarantees,
 * full payload preservation, session revocation, and user isolation.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MongoMigrationIntegrationAndConcurrencyTest {

    @Autowired private AuthOtpTokenRepository otpRepo;
    @Autowired private EmailOutboxRepository outboxRepo;
    @Autowired private EmailOutboxWorkerService outboxWorker;
    @Autowired private UserSessionRepository sessionRepo;
    @Autowired private AppUserRepository userRepo;
    @Autowired private AnalysisRecordRepository analysisRepo;
    @Autowired private XCompetitorRepository xCompetitorRepo;
    @Autowired private SocialAccountRepository socialAccountRepo;
    @Autowired private ExperimentRepository experimentRepo;
    @Autowired private ExperimentOutcomeRepository outcomeRepo;
    @Autowired private ResearchNoteRepository researchNoteRepo;
    @Autowired private ProviderUsageRecordRepository usageRepo;
    @Autowired private ResendWebhookEventRepository webhookRepo;

    @Test
    void testConcurrentOtpConsumptionAllowsOnlyOneWinner() throws Exception {
        String otpId = "otp-race-" + UUID.randomUUID();
        AuthOtpToken otp = new AuthOtpToken();
        otp.setId(otpId);
        otp.setEmail("race-" + UUID.randomUUID() + "@example.com");
        otp.setPurpose("SIGNUP_VERIFY");
        otp.setOtpHash(AuthService.sha256Hex("123456"));
        otp.setAttempts(0);
        otp.setCreatedAt(Instant.now());
        otp.setExpiresAt(Instant.now().plusSeconds(300));
        otpRepo.save(otp);

        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger(0);

        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit((Callable<Boolean>) () -> {
                ready.countDown();
                go.await();
                Optional<AuthOtpToken> claimed = otpRepo.consumeValidOtpAtomically(otpId, "SIGNUP_VERIFY", Instant.now());
                if (claimed.isPresent()) {
                    winners.incrementAndGet();
                    return true;
                }
                return false;
            }));
        }

        ready.await();
        go.countDown();
        for (Future<Boolean> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, winners.get(), "Exactly one concurrent thread may consume the OTP.");
        AuthOtpToken finalState = otpRepo.findById(otpId).orElseThrow();
        assertNotNull(finalState.getUsedAt());
    }

    @Test
    void testConcurrentEmailOutboxClaimingAllowsOnlyOneWorker() throws Exception {
        String jobId = "outbox-race-" + UUID.randomUUID();
        EmailOutboxItem item = new EmailOutboxItem();
        item.setId(jobId);
        item.setJobType("ENQUIRY_NOTIFICATION");
        item.setRecipientEmail("admin@example.com");
        item.setSubject("Concurrent Test");
        item.setTextBody("Hello");
        item.setHtmlBody("<p>Hello</p>");
        item.setIdempotencyKey("idem-" + jobId);
        item.setStatus("PENDING");
        item.setAttempts(0);
        item.setMaxAttempts(5);
        item.setNextAttemptAt(Instant.now().minusSeconds(5));
        item.setCreatedAt(Instant.now());
        item.setUpdatedAt(Instant.now());
        outboxRepo.save(item);

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger claimedCount = new AtomicInteger(0);

        List<Future<Boolean>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit((Callable<Boolean>) () -> {
                ready.countDown();
                go.await();
                Optional<EmailOutboxItem> claimed = outboxRepo.claimForProcessing(
                        jobId, List.of("PENDING", "RETRY_SCHEDULED"), Instant.now());
                if (claimed.isPresent()) {
                    claimedCount.incrementAndGet();
                    return true;
                }
                return false;
            }));
        }

        ready.await();
        go.countDown();
        for (Future<Boolean> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, claimedCount.get(), "Exactly one worker thread may claim an outbox item.");
        EmailOutboxItem persisted = outboxRepo.findById(jobId).orElseThrow();
        assertEquals("PROCESSING", persisted.getStatus());
        assertEquals(1, persisted.getAttempts());
    }

    @Test
    void testResendWebhookDuplicateSuppressionIsAtomic() {
        String svixId = "svix-" + UUID.randomUUID();
        ResendWebhookEvent first = new ResendWebhookEvent();
        first.setSvixId(svixId);
        first.setEventType("email.delivered");
        first.setAppliedStatus("DELIVERED");
        first.setReceivedAt(Instant.now());

        ResendWebhookEvent duplicate = new ResendWebhookEvent();
        duplicate.setSvixId(svixId);
        duplicate.setEventType("email.delivered");
        duplicate.setAppliedStatus("DELIVERED");
        duplicate.setReceivedAt(Instant.now());

        assertTrue(webhookRepo.insertIfAbsent(first));
        assertFalse(webhookRepo.insertIfAbsent(duplicate));
    }

    @Test
    void testUserSessionRevocationAndAnalysisPayloadPreservation() {
        String userA = "user-a-" + UUID.randomUUID();
        String userB = "user-b-" + UUID.randomUUID();

        AppUser a = new AppUser();
        a.setId(userA);
        a.setEmail(userA + "@example.com");
        a.setFullName("User A");
        a.setEmailVerified(true);
        a.setCreatedAt(Instant.now());
        userRepo.save(a);

        UserSession s1 = new UserSession();
        s1.setTokenHash(AuthService.sha256Hex("tok-1-" + UUID.randomUUID()));
        s1.setUserId(userA);
        s1.setCreatedAt(Instant.now());
        s1.setExpiresAt(Instant.now().plusSeconds(3600));
        s1.setRevoked(false);
        sessionRepo.save(s1);

        assertEquals(1, sessionRepo.findByUserIdAndRevokedFalse(userA).size());
        int revoked = sessionRepo.revokeAllForUser(userA);
        assertEquals(1, revoked);
        assertEquals(0, sessionRepo.findByUserIdAndRevokedFalse(userA).size());

        AnalysisRecord recA = new AnalysisRecord();
        recA.setId("an-" + UUID.randomUUID());
        recA.setOwnerUserId(userA);
        recA.setPlatform("youtube");
        recA.setSubmittedUrl("https://youtube.com/watch?v=abc12345");
        recA.setSentimentJson("{\"positive\":72}");
        recA.setContentIntelligenceJson("{\"topic\":\"AI\"}");
        recA.setRecommendationsJson("[{\"title\":\"Tighten hook\"}]");
        recA.setTransparencyJson("{\"source\":\"LIVE\"}");
        recA.setRawDataJson("{\"views\":1200}");
        recA.setCreatedAt(Instant.now());
        analysisRepo.save(recA);

        List<AnalysisRecord> aList = analysisRepo.findByOwnerUserIdOrderByCreatedAtDesc(userA, PageRequest.of(0, 10));
        List<AnalysisRecord> bList = analysisRepo.findByOwnerUserIdOrderByCreatedAtDesc(userB, PageRequest.of(0, 10));
        assertTrue(aList.stream().anyMatch(r -> r.getId().equals(recA.getId())));
        assertFalse(bList.stream().anyMatch(r -> r.getId().equals(recA.getId())));

        AnalysisRecord loaded = analysisRepo.findById(recA.getId()).orElseThrow();
        assertEquals("{\"positive\":72}", loaded.getSentimentJson());
        assertEquals("{\"topic\":\"AI\"}", loaded.getContentIntelligenceJson());
        assertEquals("[{\"title\":\"Tighten hook\"}]", loaded.getRecommendationsJson());
        assertEquals("{\"source\":\"LIVE\"}", loaded.getTransparencyJson());
        assertEquals("{\"views\":1200}", loaded.getRawDataJson());
    }

    @Test
    void testAdditionalCollectionsPersistAndQueryCleanly() {
        SocialAccount sa = new SocialAccount();
        sa.setPlatform("youtube");
        sa.setAccountHandle("@trendvex");
        sa.setConnectionStatus("connected");
        sa.setLastSyncedAt(Instant.now());
        socialAccountRepo.save(sa);
        assertTrue(socialAccountRepo.findById("youtube").isPresent());

        XCompetitor comp = new XCompetitor();
        comp.setHandle("@rival-" + UUID.randomUUID().toString().substring(0, 6));
        comp.setOwnerUserId("owner-1");
        comp.setAddedAt(Instant.now());
        xCompetitorRepo.save(comp);
        assertTrue(xCompetitorRepo.findById(comp.getHandle()).isPresent());

        Experiment exp = new Experiment();
        exp.setId("exp-" + UUID.randomUUID());
        exp.setProblemCategory("RETENTION");
        exp.setHypothesis("Shorten intro");
        exp.setStatus("ACTIVE");
        exp.setCreatedAt(Instant.now());
        experimentRepo.save(exp);
        assertFalse(experimentRepo.findByProblemCategory("RETENTION").isEmpty());

        ExperimentOutcome outcome = new ExperimentOutcome();
        outcome.setId("out-" + UUID.randomUUID());
        outcome.setExperimentId(exp.getId());
        outcome.setLearningSummary("Retention +12%");
        outcome.setRecordedAt(Instant.now());
        outcomeRepo.save(outcome);
        assertTrue(outcomeRepo.findFirstByExperimentIdOrderByRecordedAtDesc(exp.getId()).isPresent());

        ResearchNote note = new ResearchNote();
        note.setId("note-" + UUID.randomUUID());
        note.setTitle("Hooks");
        note.setRetrievedAt(Instant.now());
        researchNoteRepo.save(note);
        assertFalse(researchNoteRepo.findTop50ByOrderByRetrievedAtDesc().isEmpty());

        ProviderUsageRecord usage = new ProviderUsageRecord();
        usage.setId("usg-" + UUID.randomUUID());
        usage.setProvider("gemini");
        usage.setCreatedAt(Instant.now());
        usageRepo.save(usage);
        assertFalse(usageRepo.findTop50ByOrderByCreatedAtDesc().isEmpty());
    }
}
