package com.trendvex.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ContactEnquiryRequest;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.AuthOtpTokenRepository;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.EmailDeliveryAttemptRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.service.AuthService;
import com.trendvex.backend.service.ContactService;
import com.trendvex.backend.service.EmailOutboxWorkerService;
import com.trendvex.backend.service.MongoAuthStoreService;
import com.trendvex.backend.service.TransactionalEmailService;
import com.trendvex.backend.service.email.GoogleAppsScriptEmailProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class GoogleAppsScriptEmailProviderTest {

    private static final String TEST_RELAY_URL = "https://script.google.com/macros/s/TEST_DEPLOYMENT_ID/exec";
    private static final String TEST_RELAY_SECRET = "test-relay-secret-value-xyz";

    @Autowired private AppUserRepository userRepo;
    @Autowired private UserSessionRepository sessionRepo;
    @Autowired private AuthOtpTokenRepository otpRepo;
    @Autowired private ContactEnquiryRepository enquiryRepo;
    @Autowired private EmailOutboxRepository outboxRepo;
    @Autowired private EmailDeliveryAttemptRepository attemptRepo;
    @Autowired private ObjectMapper objectMapper;

    private HttpJsonHelper mockHttp;
    private TrendvexProperties props;
    private TransactionalEmailService emailService;
    private EmailOutboxWorkerService outboxWorker;
    private MongoAuthStoreService mockMongo;
    private AuthService authService;
    private ContactService contactService;

    @BeforeEach
    void setUp() {
        outboxRepo.deleteAll();
        otpRepo.deleteAll();
        sessionRepo.deleteAll();
        enquiryRepo.deleteAll();
        attemptRepo.deleteAll();
        userRepo.deleteAll();

        mockHttp = Mockito.mock(HttpJsonHelper.class);
        mockMongo = Mockito.mock(MongoAuthStoreService.class);
        when(mockMongo.isAvailable()).thenReturn(true);
        when(mockMongo.findVerifiedUserByNormalizedEmail(anyString())).thenReturn(Optional.empty());

        props = new TrendvexProperties();
        props.setEmailProvider("APPS_SCRIPT");
        props.setEmailDeliveryEnabled(true);
        props.setGoogleAppsScriptMailUrl(TEST_RELAY_URL);
        props.setGoogleAppsScriptRelaySecret(TEST_RELAY_SECRET);
        props.setEnquiryReceiverEmail("vashcosta1@gmail.com");
        props.setAuthRequireEmailOtp(true);
        props.setAuthOtpExpiryMinutes(5);
        props.setAuthOtpResendCooldownSeconds(60);
        props.setAuthOtpMaxAttempts(5);
        props.setEmailSendEnquiryAck(false);

        emailService = new TransactionalEmailService(props, mockHttp, attemptRepo, mockMongo);
        outboxWorker = new EmailOutboxWorkerService(outboxRepo, enquiryRepo, emailService, mockMongo, props);
        authService = new AuthService(props, userRepo, sessionRepo, otpRepo, emailService, mockHttp, objectMapper, mockMongo);
        contactService = new ContactService(enquiryRepo, emailService, props, mockMongo, outboxWorker);
    }

    @Test
    void test01_RegistrationOtpUsesAppsScriptRelayReturnsRelayAcceptedAndVerifiesInMongo() throws Exception {
        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(eq(TEST_RELAY_URL), cap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", true,
                        "status", "RELAY_ACCEPTED",
                        "messageId", "gas-otp-001",
                        "remainingDailyQuota", 98
                )));

        Map<String, Object> reg = authService.registerWithEmail(
                "Priya Nair", "Priya.Nair@Example.com", "StrongPass1", "StrongPass1", true, "10.0.0.1"
        );
        assertEquals(Boolean.TRUE, reg.get("success"));
        assertEquals(Boolean.TRUE, reg.get("email_accepted"));
        // Strictly NEVER report DELIVERED on relay acceptance alone
        assertEquals(Boolean.FALSE, reg.get("email_delivered"));
        assertEquals(GoogleAppsScriptEmailProvider.STATUS_RELAY_ACCEPTED, reg.get("email_delivery_status"));

        Map<String, Object> payload = cap.getValue();
        assertEquals(TEST_RELAY_SECRET, payload.get("secret"));
        // Recipient MUST be the registering user, NEVER fixed enquiry receiver
        assertEquals("priya.nair@example.com", payload.get("to"));
        assertNotEquals("vashcosta1@gmail.com", payload.get("to"));
        assertNotNull(payload.get("subject"));
        assertNotNull(payload.get("textBody"));
        assertNotNull(payload.get("htmlBody"));
        assertTrue(payload.containsKey("replyTo"));

        String otp = String.valueOf(payload.get("textBody")).replaceAll("(?s).*Verification code:\\s*(\\d{6}).*", "$1");
        assertTrue(otp.matches("^\\d{6}$"));

        // Verify OTP activates user and promotes verified record to MongoDB
        Map<String, Object> verified = authService.verifySignupOtp("priya.nair@example.com", otp, "JUnit", new MockHttpServletResponse());
        assertEquals(Boolean.TRUE, verified.get("success"));
        assertTrue(userRepo.findByEmailIgnoreCase("priya.nair@example.com").orElseThrow().isEmailVerified());
        Mockito.verify(mockMongo).promoteVerifiedUser(argThat(u -> u.isEmailVerified() && "priya.nair@example.com".equals(u.getEmail())));
    }

    @Test
    void test02_EnquiryPersistsFirstSendsToAdminWithReplyToAndOptionalAck() throws Exception {
        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(eq(TEST_RELAY_URL), cap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", true,
                        "status", "RELAY_ACCEPTED",
                        "messageId", "gas-enq-001",
                        "remainingDailyQuota", 95
                )));

        ContactEnquiryRequest req = new ContactEnquiryRequest();
        req.setName("Rahul Verma");
        req.setEmail("rahul@agency.in");
        req.setCompany("Agency R");
        req.setSubject("Social Analytics Consultation");
        req.setMessage("Interested in YouTube and X intelligence reports.");

        Map<String, Object> res = contactService.submitEnquiry(req, "10.0.0.2");
        assertEquals(Boolean.TRUE, res.get("saved"));
        assertEquals(Boolean.TRUE, res.get("email_accepted"));
        assertEquals(Boolean.FALSE, res.get("email_delivered"));
        assertEquals("RELAY_ACCEPTED", res.get("email_delivery_status"));
        assertEquals(1, outboxRepo.count());

        Map<String, Object> sent = cap.getValue();
        assertEquals("vashcosta1@gmail.com", sent.get("to"));
        assertEquals("rahul@agency.in", sent.get("replyTo"));
        assertEquals(TEST_RELAY_SECRET, sent.get("secret"));

        // Optional customer acknowledgement disabled by default -> only 1 relay call
        Mockito.verify(mockHttp, Mockito.times(1)).postJson(eq(TEST_RELAY_URL), anyMap(), anyMap(), any(Duration.class));

        // Now enable optional customer acknowledgement -> sends admin notif + customer ack (2 more calls)
        props.setEmailSendEnquiryAck(true);
        contactService.submitEnquiry(req, "10.0.0.2");
        assertEquals(3, outboxRepo.count());
        assertTrue(outboxRepo.findAll().stream().anyMatch(j ->
                "ENQUIRY_ACK".equals(j.getJobType()) && "rahul@agency.in".equals(j.getRecipientEmail())));
    }

    @Test
    void test03_WrongRelaySecretClassifiedAndNeverLeaksSecret() throws Exception {
        when(mockHttp.postJson(eq(TEST_RELAY_URL), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", false,
                        "code", "UNAUTHORIZED",
                        "error", "Unauthorized relay request."
                )));

        var res = emailService.sendOtpEmail("req-bad-sec", "user@example.com", "Test", "123456", "SIGNUP_VERIFY", 5);
        assertFalse(res.delivered());
        assertEquals("INVALID_RELAY_SECRET", res.failureCategory());
        assertFalse(res.detail().contains(TEST_RELAY_SECRET));
        assertFalse(String.valueOf(res.providerErrorMessage()).contains(TEST_RELAY_SECRET));
    }

    @Test
    void test04_QuotaExhaustionAndFailedDeliveryRetryToDeadLetterThenRecover() throws Exception {
        ContactEnquiry enq = new ContactEnquiry();
        enq.setId("enq-quota-1");
        enq.setName("Neha");
        enq.setEmail("neha@brand.com");
        enq.setSubject("Quota Test");
        enq.setServiceInterest("Quota Test");
        enq.setMessage("Testing quota exhaustion and bounded retries.");
        enq.setReceiverEmail("vashcosta1@gmail.com");
        enquiryRepo.save(enq);

        EmailOutboxItem job = outboxWorker.enqueue(
                "idem-quota-1", "ENQUIRY_NOTIFICATION", "ENQUIRY", enq.getId(),
                "vashcosta1@gmail.com", "neha@brand.com", "Quota Test", "<p>Hi</p>", "Hi"
        );

        when(mockHttp.postJson(eq(TEST_RELAY_URL), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", false,
                        "code", "QUOTA_EXCEEDED",
                        "error", "MailApp daily sending quota is exhausted.",
                        "remainingDailyQuota", 0
                )));

        for (int i = 1; i <= 4; i++) {
            EmailOutboxItem after = outboxWorker.processSingleJob(job.getId()).orElseThrow();
            assertEquals(EmailOutboxItem.STATUS_FAILED, after.getStatus());
            assertEquals("QUOTA_EXCEEDED", after.getLastErrorCode());
            assertEquals(i, after.getAttempts());
            assertNotNull(after.getNextAttemptAt());
        }
        EmailOutboxItem dead = outboxWorker.processSingleJob(job.getId()).orElseThrow();
        assertEquals(EmailOutboxItem.STATUS_DEAD_LETTER, dead.getStatus());

        // Quota resets -> manual retry succeeds into RELAY_ACCEPTED (never DELIVERED)
        when(mockHttp.postJson(eq(TEST_RELAY_URL), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", true,
                        "status", "RELAY_ACCEPTED",
                        "messageId", "gas-retry-ok",
                        "remainingDailyQuota", 100
                )));
        EmailOutboxItem recovered = outboxWorker.manualRetryForEnquiry(enq.getId()).orElseThrow();
        assertEquals(EmailOutboxItem.STATUS_RELAY_ACCEPTED, recovered.getStatus());
        assertEquals("gas-retry-ok", recovered.getProviderMessageId());

        // Duplicate drain must NOT resend a RELAY_ACCEPTED job
        Mockito.clearInvocations(mockHttp);
        assertEquals(0, outboxWorker.drainDueJobs());
        Mockito.verify(mockHttp, Mockito.never()).postJson(anyString(), anyMap(), anyMap(), any(Duration.class));
    }

    @Test
    void test05_NonJsonGoogleLoginPageAndHealthCheckHandledSafely() throws Exception {
        // Simulates Web App mistakenly deployed with access != "Anyone"
        when(mockHttp.postJson(eq(TEST_RELAY_URL), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "<html><title>Sign in - Google Accounts</title></html>", Map.of()));
        var htmlErr = emailService.sendOtpEmail("req-html", "u@example.com", "U", "123456", "SIGNUP_VERIFY", 5);
        assertFalse(htmlErr.delivered());
        assertEquals("RELAY_ACCESS_DENIED", htmlErr.failureCategory());

        // Health check returns quota without exposing secret or URL
        when(mockHttp.get(eq(TEST_RELAY_URL), eq(Map.of("action", "health")), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of(
                        "ok", true,
                        "service", "TRENDVEX MailApp Relay",
                        "status", "READY",
                        "configured", true,
                        "remainingDailyQuota", 97
                )));
        var health = emailService.checkHealth(true);
        assertTrue(health.configured());
        assertTrue(health.healthy());
        assertTrue(health.ready());
        assertEquals("READY", health.status());
        assertEquals(97, health.remainingDailyQuota());
        assertFalse(health.detail().contains(TEST_RELAY_SECRET));
    }

    @Test
    void test06_MissingEnvOrDisabledSkipsRelayAndPasswordResetUsesRelay() throws Exception {
        props.setGoogleAppsScriptMailUrl("");
        assertFalse(emailService.isConfigured());
        var notCfg = emailService.sendOtpEmail("req-nocfg", "u@example.com", "U", "123456", "SIGNUP_VERIFY", 5);
        assertEquals("FAILED_NOT_CONFIGURED", notCfg.status());

        // Restore config & verify PASSWORD_RESET routes through Apps Script relay
        props.setGoogleAppsScriptMailUrl(TEST_RELAY_URL);
        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(eq(TEST_RELAY_URL), cap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("ok", true, "status", "RELAY_ACCEPTED", "messageId", "gas-rst-1", "remainingDailyQuota", 96)));
        authService.registerWithEmail("Reset User", "reset@example.com", "StrongPass1", "StrongPass1", true, "10.0.0.8");
        authService.requestPasswordReset("reset@example.com", "10.0.0.8");
        assertEquals("reset@example.com", cap.getValue().get("to"));
        assertTrue(String.valueOf(cap.getValue().get("subject")).toLowerCase().contains("reset"));
        Mockito.verify(mockHttp, Mockito.never()).postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class));
    }
}
