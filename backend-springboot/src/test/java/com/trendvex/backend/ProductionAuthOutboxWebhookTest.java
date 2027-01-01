package com.trendvex.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.controller.ResendWebhookController;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.model.EmailOutboxItem;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.EmailOutboxRepository;
import com.trendvex.backend.repository.ResendWebhookEventRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.service.AuthService;
import com.trendvex.backend.service.EmailOutboxWorkerService;
import com.trendvex.backend.service.TransactionalEmailService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductionAuthOutboxWebhookTest {

    private static final String TEST_WEBHOOK_SECRET = "whsec_test_secret_1234567890";

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;
    @Autowired private UserSessionRepository sessionRepo;
    @Autowired private ContactEnquiryRepository enquiryRepo;
    @Autowired private EmailOutboxRepository outboxRepo;
    @Autowired private ResendWebhookEventRepository webhookRepo;
    @Autowired private AuthService authService;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        webhookRepo.deleteAll();
        outboxRepo.deleteAll();
        enquiryRepo.deleteAll();
        sessionRepo.deleteAll();
        userRepo.deleteAll();
    }

    @Test
    void test01_OutboxIdempotencyBackoffDeadLetterAndManualRetry() throws Exception {
        HttpJsonHelper mockHttp = Mockito.mock(HttpJsonHelper.class);
        TrendvexProperties props = new TrendvexProperties();
        props.setEmailDeliveryEnabled(true);
        props.setEmailProvider("RESEND");
        props.setEmailProviderApiKey("re_test_key");
        props.setEmailFromAddress("TRENDVEX <no-reply@auth.trendvex.in>");
        TransactionalEmailService emailSvc = new TransactionalEmailService(props, mockHttp);
        EmailOutboxWorkerService worker = new EmailOutboxWorkerService(outboxRepo, enquiryRepo, emailSvc, null, props);

        ContactEnquiry enq = new ContactEnquiry();
        enq.setId("enq-dl-1");
        enq.setName("Alice");
        enq.setEmail("alice@brand.com");
        enq.setSubject("Enterprise Inquiry");
        enq.setServiceInterest("Enterprise Inquiry");
        enq.setMessage("Testing durable outbox retry and dead-letter.");
        enq.setReceiverEmail("vashcosta1@gmail.com");
        enq.setCreatedAt(Instant.now());
        enquiryRepo.save(enq);

        // Idempotent enqueue
        EmailOutboxItem first = worker.enqueue("idem-enq-dl-1", "ENQUIRY_NOTIFICATION", "ENQUIRY", enq.getId(),
                "vashcosta1@gmail.com", "alice@brand.com", "Subj", "<p>Hi</p>", "Hi");
        EmailOutboxItem dup = worker.enqueue("idem-enq-dl-1", "ENQUIRY_NOTIFICATION", "ENQUIRY", enq.getId(),
                "vashcosta1@gmail.com", "alice@brand.com", "Subj", "<p>Hi</p>", "Hi");
        assertEquals(first.getId(), dup.getId());
        assertEquals(1, outboxRepo.count());

        // 5 consecutive provider failures -> transitions FAILED -> DEAD_LETTER
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(500, "{}", Map.of("name", "server_error", "message", "Temporary outage")));

        for (int i = 1; i <= 4; i++) {
            EmailOutboxItem after = worker.processSingleJob(first.getId()).orElseThrow();
            assertEquals(EmailOutboxItem.STATUS_FAILED, after.getStatus());
            assertEquals(i, after.getAttempts());
            assertNotNull(after.getNextAttemptAt());
        }
        EmailOutboxItem dl = worker.processSingleJob(first.getId()).orElseThrow();
        assertEquals(EmailOutboxItem.STATUS_DEAD_LETTER, dl.getStatus());
        assertEquals(5, dl.getAttempts());

        // Manual retry after provider recovers -> transitions to API_ACCEPTED (never DELIVERED directly)
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "re_msg_recovered_99")));
        EmailOutboxItem retried = worker.manualRetryForEnquiry(enq.getId()).orElseThrow();
        assertEquals(EmailOutboxItem.STATUS_API_ACCEPTED, retried.getStatus());
        assertEquals("re_msg_recovered_99", retried.getProviderMessageId());

        ContactEnquiry updated = enquiryRepo.findById(enq.getId()).orElseThrow();
        assertEquals(EmailOutboxItem.STATUS_API_ACCEPTED, updated.getEmailDeliveryStatus());
        assertTrue(updated.isEmailNotificationPending());
    }

    @Test
    void test02_SignedResendWebhookVerificationLifecycleAndIdempotency() throws Exception {
        ContactEnquiry enq = new ContactEnquiry();
        enq.setId("enq-wh-1");
        enq.setName("Bob");
        enq.setEmail("bob@studio.com");
        enq.setSubject("Webhook Test");
        enq.setServiceInterest("Webhook Test");
        enq.setMessage("Checking Resend webhook signature verification.");
        enq.setReceiverEmail("vashcosta1@gmail.com");
        enq.setEmailDeliveryStatus(EmailOutboxItem.STATUS_API_ACCEPTED);
        enq.setEmailProviderMessageId("re_msg_wh_123");
        enq.setEmailNotificationPending(true);
        enq.setCreatedAt(Instant.now());
        enquiryRepo.save(enq);

        EmailOutboxItem item = new EmailOutboxItem();
        item.setId("out-wh-1");
        item.setIdempotencyKey("idem-wh-1");
        item.setJobType("ENQUIRY_NOTIFICATION");
        item.setRelatedEntityType("ENQUIRY");
        item.setRelatedEntityId(enq.getId());
        item.setRecipientEmail("vashcosta1@gmail.com");
        item.setSubject("Webhook Test");
        item.setHtmlBody("<p>Test</p>");
        item.setTextBody("Test");
        item.setStatus(EmailOutboxItem.STATUS_API_ACCEPTED);
        item.setProviderMessageId("re_msg_wh_123");
        outboxRepo.save(item);

        String body = objectMapper.writeValueAsString(Map.of(
                "type", "email.delivered",
                "data", Map.of("email_id", "re_msg_wh_123")
        ));
        String ts = String.valueOf(Instant.now().getEpochSecond());

        // 1. Missing signature -> 401
        mockMvc.perform(post("/api/webhooks/resend").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        // 2. Forged signature -> 401
        mockMvc.perform(post("/api/webhooks/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("svix-id", "msg_bad")
                        .header("svix-timestamp", ts)
                        .header("svix-signature", "v1,ZmFrZQ==")
                        .content(body))
                .andExpect(status().isUnauthorized());

        // 3. Valid signed email.delivered -> 200 and promotes API_ACCEPTED -> DELIVERED
        String validSig = signSvix(TEST_WEBHOOK_SECRET, "msg_ok_1", ts, body);
        mockMvc.perform(post("/api/webhooks/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("svix-id", "msg_ok_1")
                        .header("svix-timestamp", ts)
                        .header("svix-signature", validSig)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(false))
                .andExpect(jsonPath("$.applied_status").value("DELIVERED"));

        assertEquals(EmailOutboxItem.STATUS_DELIVERED, outboxRepo.findById("out-wh-1").orElseThrow().getStatus());
        assertEquals(EmailOutboxItem.STATUS_DELIVERED, enquiryRepo.findById("enq-wh-1").orElseThrow().getEmailDeliveryStatus());
        assertFalse(enquiryRepo.findById("enq-wh-1").orElseThrow().isEmailNotificationPending());

        // 4. Duplicate svix-id -> 200 idempotent
        mockMvc.perform(post("/api/webhooks/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("svix-id", "msg_ok_1")
                        .header("svix-timestamp", ts)
                        .header("svix-signature", validSig)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));

        // 5. Signed email.bounced -> BOUNCED
        String bounceBody = objectMapper.writeValueAsString(Map.of(
                "type", "email.bounced",
                "data", Map.of("email_id", "re_msg_wh_123")
        ));
        String bounceSig = signSvix(TEST_WEBHOOK_SECRET, "msg_bounce_2", ts, bounceBody);
        mockMvc.perform(post("/api/webhooks/resend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("svix-id", "msg_bounce_2")
                        .header("svix-timestamp", ts)
                        .header("svix-signature", bounceSig)
                        .content(bounceBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applied_status").value("BOUNCED"));
        assertEquals(EmailOutboxItem.STATUS_BOUNCED, outboxRepo.findById("out-wh-1").orElseThrow().getStatus());
    }

    @Test
    void test03_AdminEnquiriesStrictlyEnforces401And403AndAllowsAdmin() throws Exception {
        ContactEnquiry enq = new ContactEnquiry();
        enq.setId("enq-adm-1");
        enq.setName("Carol");
        enq.setEmail("carol@corp.io");
        enq.setSubject("Private Enquiry");
        enq.setServiceInterest("Private Enquiry");
        enq.setMessage("Confidential customer enquiry.");
        enq.setReceiverEmail("vashcosta1@gmail.com");
        enq.setEmailDeliveryStatus("PENDING");
        enq.setCreatedAt(Instant.now());
        enquiryRepo.save(enq);

        // 1. Unauthenticated -> 401
        mockMvc.perform(get("/api/admin/enquiries"))
                .andExpect(status().isUnauthorized());

        // 2. Ordinary user -> 403 Forbidden
        AppUser regular = new AppUser();
        regular.setId(UUID.randomUUID().toString());
        regular.setFullName("Ordinary User");
        regular.setEmail("user@example.com");
        regular.setEmailVerified(true);
        regular.setRole("USER");
        userRepo.save(regular);
        MockHttpServletResponse rRes = new MockHttpServletResponse();
        authService.issueSessionCookie(regular.getId(), "JUnit", rRes);
        String userTok = rRes.getHeader("Set-Cookie").split(";")[0].split("=")[1];

        mockMvc.perform(get("/api/admin/enquiries")
                        .cookie(new Cookie(AuthService.SESSION_COOKIE, userTok)))
                .andExpect(status().isForbidden());

        // 3. Admin user -> 200 OK with full list & summary
        AppUser admin = new AppUser();
        admin.setId(UUID.randomUUID().toString());
        admin.setFullName("TRENDVEX Admin");
        admin.setEmail("admin@trendvex.in");
        admin.setEmailVerified(true);
        admin.setRole("ADMIN");
        userRepo.save(admin);
        MockHttpServletResponse aRes = new MockHttpServletResponse();
        authService.issueSessionCookie(admin.getId(), "JUnit", aRes);
        String adminTok = aRes.getHeader("Set-Cookie").split(";")[0].split("=")[1];

        mockMvc.perform(get("/api/admin/enquiries?search=carol")
                        .cookie(new Cookie(AuthService.SESSION_COOKIE, adminTok)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.filtered_count").value(1))
                .andExpect(jsonPath("$.enquiries[0].email").value("carol@corp.io"));
    }

    private String signSvix(String secret, String svixId, String ts, String body) throws Exception {
        String cleanSecret = secret.startsWith("whsec_") ? secret.substring(6) : secret;
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(cleanSecret);
        } catch (IllegalArgumentException e) {
            keyBytes = cleanSecret.getBytes(StandardCharsets.UTF_8);
        }
        String signed = svixId + "." + ts + "." + body;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(keyBytes, "HmacSHA256"));
        return "v1," + Base64.getEncoder().encodeToString(mac.doFinal(signed.getBytes(StandardCharsets.UTF_8)));
    }
}
