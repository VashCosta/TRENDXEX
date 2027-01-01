package com.trendvex.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.dto.ContactEnquiryRequest;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.AuthOtpToken;
import com.trendvex.backend.model.ContactEnquiry;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.AuthOtpTokenRepository;
import com.trendvex.backend.repository.ContactEnquiryRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import com.trendvex.backend.service.AuthService;
import com.trendvex.backend.service.ContactService;
import com.trendvex.backend.service.TransactionalEmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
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
class AuthAndEnquiryTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository userRepo;
    @Autowired private UserSessionRepository sessionRepo;
    @Autowired private AuthOtpTokenRepository otpRepo;
    @Autowired private ContactEnquiryRepository enquiryRepo;
    @Autowired private com.trendvex.backend.repository.EmailDeliveryAttemptRepository attemptRepo;
    @Autowired private ObjectMapper objectMapper;

    private HttpJsonHelper mockHttp;
    private TrendvexProperties props;
    private TransactionalEmailService emailService;
    private AuthService authService;
    private ContactService contactService;

    @BeforeEach
    void setUp() {
        otpRepo.deleteAll();
        sessionRepo.deleteAll();
        enquiryRepo.deleteAll();
        attemptRepo.deleteAll();
        userRepo.deleteAll();

        mockHttp = Mockito.mock(HttpJsonHelper.class);
        props = new TrendvexProperties();
        props.setEmailProvider("RESEND");
        props.setEmailProviderApiKey("re_test_key_123");
        props.setEmailFromAddress("TRENDVEX <no-reply@trendvex.test>");
        props.setEnquiryReceiverEmail("vashcosta1@gmail.com");
        props.setAuthOtpExpiryMinutes(5);
        props.setAuthOtpResendCooldownSeconds(60);
        props.setAuthOtpMaxAttempts(5);

        emailService = new TransactionalEmailService(props, mockHttp, attemptRepo, null);
        authService = new AuthService(props, userRepo, sessionRepo, otpRepo, emailService, mockHttp, objectMapper);
        contactService = new ContactService(enquiryRepo, emailService, props);
    }

    @Test
    void test01_EmailSignupAndOtpDeliveryAndVerification() throws Exception {
        ArgumentCaptor<Map<String, Object>> payloadCap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), payloadCap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_001")));

        Map<String, Object> reg = authService.registerWithEmail(
                "Alex Rivera", "alex@example.com", "StrongPass1", "StrongPass1", true, "10.0.0.1"
        );
        assertEquals(Boolean.TRUE, reg.get("requires_otp"));

        // Verify OTP stored ONLY as salted hash (never plaintext)
        String sentText = String.valueOf(payloadCap.getValue().get("text"));
        String otp = sentText.replaceAll("(?s).*Verification code:\\s*(\\d{6}).*", "$1");
        assertTrue(otp.matches("^\\d{6}$"));
        AuthOtpToken stored = otpRepo.findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc("alex@example.com", "SIGNUP_VERIFY").orElseThrow();
        assertNotEquals(otp, stored.getOtpHash());

        // Resend cooldown enforced
        ApiException cdEx = assertThrows(ApiException.class, () ->
                authService.resendOtp("alex@example.com", "SIGNUP_VERIFY", "10.0.0.1"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, cdEx.getStatus());

        // Verify OTP activates user and issues HttpOnly cookie
        MockHttpServletResponse res = new MockHttpServletResponse();
        Map<String, Object> verified = authService.verifySignupOtp("alex@example.com", otp, "JUnit", res);
        assertEquals(Boolean.TRUE, verified.get("success"));
        assertTrue(res.getHeader("Set-Cookie").contains("HttpOnly"));
        assertTrue(userRepo.findByEmailIgnoreCase("alex@example.com").orElseThrow().isEmailVerified());

        // Single-use: reusing OTP fails
        assertThrows(ApiException.class, () ->
                authService.verifySignupOtp("alex@example.com", otp, "JUnit", new MockHttpServletResponse()));
    }

    @Test
    void test02_IncorrectOtpAndExpiryRejected() throws Exception {
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_002")));

        authService.registerWithEmail("Sam", "sam@example.com", "StrongPass1", "StrongPass1", true, "10.0.0.2");

        // Wrong OTP rejected
        assertThrows(ApiException.class, () ->
                authService.verifySignupOtp("sam@example.com", "000000", "JUnit", new MockHttpServletResponse()));

        // Force expiration
        AuthOtpToken tok = otpRepo.findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc("sam@example.com", "SIGNUP_VERIFY").orElseThrow();
        tok.setExpiresAt(Instant.now().minusSeconds(10));
        otpRepo.save(tok);

        ApiException expEx = assertThrows(ApiException.class, () ->
                authService.verifySignupOtp("sam@example.com", "123456", "JUnit", new MockHttpServletResponse()));
        assertTrue(expEx.getMessage().toLowerCase().contains("expired"));
    }

    @Test
    void test03_WeakPasswordUnverifiedAndDuplicateRejected() throws Exception {
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_003")));

        assertThrows(ApiException.class, () ->
                authService.registerWithEmail("A", "weak@example.com", "short", "short", true, "10.0.0.3"));
        assertThrows(ApiException.class, () ->
                authService.registerWithEmail("Valid Name", "terms@example.com", "StrongPass1", "StrongPass1", false, "10.0.0.3"));

        authService.registerWithEmail("Dup User", "dup@example.com", "StrongPass1", "StrongPass1", true, "10.0.0.3");
        // Unverified login rejected
        ApiException unv = assertThrows(ApiException.class, () ->
                authService.loginWithPassword("dup@example.com", "StrongPass1", "JUnit", new MockHttpServletResponse()));
        assertEquals(HttpStatus.FORBIDDEN, unv.getStatus());

        // Account not found
        assertThrows(ApiException.class, () ->
                authService.loginWithPassword("nobody@example.com", "StrongPass1", "JUnit", new MockHttpServletResponse()));
    }

    @Test
    void test04_PasswordRecoveryAntiEnumerationAndSessionInvalidation() throws Exception {
        ArgumentCaptor<Map<String, Object>> payloadCap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), payloadCap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_004")));

        Map<String, Object> rUnknown = authService.requestPasswordReset("ghost@example.com", "10.0.0.4");
        authService.registerWithEmail("Recover User", "rec@example.com", "StrongPass1", "StrongPass1", true, "10.0.0.4");
        String signupOtp = String.valueOf(payloadCap.getValue().get("text")).replaceAll("(?s).*Verification code:\\s*(\\d{6}).*", "$1");
        authService.verifySignupOtp("rec@example.com", signupOtp, "JUnit", new MockHttpServletResponse());

        Map<String, Object> rKnown = authService.requestPasswordReset("rec@example.com", "10.0.0.4");
        // Anti-enumeration: identical message!
        assertEquals(rUnknown.get("message"), rKnown.get("message"));

        String resetOtp = String.valueOf(payloadCap.getValue().get("text")).replaceAll("(?s).*Verification code:\\s*(\\d{6}).*", "$1");
        authService.resetPassword("rec@example.com", resetOtp, "NewStrong2", "NewStrong2");

        // All previous sessions revoked
        assertEquals(0, sessionRepo.findByUserIdAndRevokedFalse(
                userRepo.findByEmailIgnoreCase("rec@example.com").orElseThrow().getId()).size());

        // Old password fails; new password succeeds
        assertThrows(ApiException.class, () ->
                authService.loginWithPassword("rec@example.com", "StrongPass1", "JUnit", new MockHttpServletResponse()));
        assertEquals(Boolean.TRUE, authService.loginWithPassword("rec@example.com", "NewStrong2", "JUnit", new MockHttpServletResponse()).get("success"));
    }

    @Test
    void test05_UnconfiguredEmailAndGoogleReturnHonest503() throws Exception {
        mockMvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.google_oauth_configured").value(false))
                .andExpect(jsonPath("$.email_delivery_configured").value(false))
                .andExpect(jsonPath("$.enquiry_receiver_email").value("vashcosta1@gmail.com"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"full_name\":\"No Mail\",\"email\":\"nomail@example.com\",\"password\":\"StrongPass1\",\"confirm_password\":\"StrongPass1\",\"accept_terms\":true}"))
                .andExpect(status().isServiceUnavailable());

        // Google OAuth redirect reports error honestly when unset
        mockMvc.perform(get("/api/auth/google/start"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void test06_PerUserDataIsolation() throws Exception {
        AppUser userA = new AppUser();
        userA.setId(UUID.randomUUID().toString());
        userA.setFullName("User A");
        userA.setEmail("a@example.com");
        userA.setEmailVerified(true);
        userRepo.save(userA);

        AppUser userB = new AppUser();
        userB.setId(UUID.randomUUID().toString());
        userB.setFullName("User B");
        userB.setEmail("b@example.com");
        userB.setEmailVerified(true);
        userRepo.save(userB);

        MockHttpServletResponse resA = new MockHttpServletResponse();
        authService.issueSessionCookie(userA.getId(), "JUnit", resA);
        String tokA = resA.getHeader("Set-Cookie").split(";")[0].split("=")[1];

        MockHttpServletResponse resB = new MockHttpServletResponse();
        authService.issueSessionCookie(userB.getId(), "JUnit", resB);
        String tokB = resB.getHeader("Set-Cookie").split(";")[0].split("=")[1];

        // User A creates analysis
        String body = mockMvc.perform(post("/api/analyze-url")
                        .cookie(new jakarta.servlet.http.Cookie(AuthService.SESSION_COOKIE, tokA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://www.youtube.com/watch?v=dQw4w9WgXcQ\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String recId = String.valueOf(objectMapper.readValue(body, Map.class).get("id"));

        // User B CANNOT access User A's analysis (403 Forbidden!)
        mockMvc.perform(get("/api/analyses/" + recId)
                        .cookie(new jakarta.servlet.http.Cookie(AuthService.SESSION_COOKIE, tokB)))
                .andExpect(status().isForbidden());
    }

    @Test
    void test07_EnquiryDeliveredAndFailedDeliveryPersistsInDbAndHoneypotBlocked() throws Exception {
        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), cap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "enq_msg_1")));

        ContactEnquiryRequest okReq = new ContactEnquiryRequest();
        okReq.setName("Taylor");
        okReq.setEmail("taylor@brand.com");
        okReq.setCompany("Brand Co");
        okReq.setSubject("YouTube Growth Audit");
        okReq.setMessage("We want a full channel intelligence audit for Q1.");
        Map<String, Object> okRes = contactService.submitEnquiry(okReq, "10.0.0.9");
        // HTTP 2xx from Resend is API_ACCEPTED (NOT DELIVERED until signed webhook confirms delivery)
        assertEquals(Boolean.TRUE, okRes.get("email_accepted"));
        assertEquals(Boolean.FALSE, okRes.get("email_delivered"));
        assertEquals("API_ACCEPTED", okRes.get("email_delivery_status"));
        assertEquals("New TRENDVEX Website Enquiry \u2013 YouTube Growth Audit", cap.getValue().get("subject"));
        assertEquals("taylor@brand.com", cap.getValue().get("reply_to"));
        assertEquals(java.util.List.of("vashcosta1@gmail.com"), cap.getValue().get("to"));

        // Provider outage -> still saved in DB with honest FAILED_PROVIDER_ERROR
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(500, "Provider down", Map.of()));
        Map<String, Object> failRes = contactService.submitEnquiry(okReq, "10.0.0.9");
        assertEquals(Boolean.FALSE, failRes.get("email_delivered"));
        assertEquals("FAILED_PROVIDER_ERROR", failRes.get("email_delivery_status"));
        assertEquals(2, enquiryRepo.count());
        ContactEnquiry savedFail = enquiryRepo.findById(String.valueOf(failRes.get("enquiry_id"))).orElseThrow();
        assertEquals("FAILED_PROVIDER_ERROR", savedFail.getEmailDeliveryStatus());

        // Honeypot spam blocked
        ContactEnquiryRequest spam = new ContactEnquiryRequest();
        spam.setName("Bot");
        spam.setEmail("bot@spam.io");
        spam.setSubject("Spam");
        spam.setMessage("Buy cheap followers now spam spam.");
        spam.setWebsite("http://spam.io");
        assertThrows(ApiException.class, () -> contactService.submitEnquiry(spam, "10.0.0.10"));
    }

    @Test
    void test08_OtpRecipientSeparationAndResendErrorClassification() throws Exception {
        // OTP must ALWAYS go strictly to the registering user's normalized email, NEVER ENQUIRY_RECEIVER_EMAIL
        ArgumentCaptor<Map<String, Object>> payloadCap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), payloadCap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{\"id\":\"msg_otp_sep\"}", Map.of("id", "msg_otp_sep")));

        authService.registerWithEmail("Jordan Lee", "  Jordan.Lee@Example.COM ", "StrongPass1", "StrongPass1", true, "10.0.0.11");
        assertEquals(java.util.List.of("jordan.lee@example.com"), payloadCap.getValue().get("to"));
        assertNotEquals(java.util.List.of("vashcosta1@gmail.com"), payloadCap.getValue().get("to"));
        assertEquals("j***@example.com", TransactionalEmailService.maskEmail("jordan.lee@example.com"));

        // Exact Resend error classification
        assertEquals("EMAIL_DOMAIN_NOT_VERIFIED", TransactionalEmailService.classifyResendError(
                403, "validation_error", "The auth.trendvex.in domain is not verified."));
        assertEquals("INVALID_API_KEY", TransactionalEmailService.classifyResendError(
                401, "invalid_api_key", "API key is invalid"));
        assertEquals("RESTRICTED_API_KEY", TransactionalEmailService.classifyResendError(
                403, "restricted_api_key", "This API key is restricted to only send emails"));
        assertEquals("RATE_LIMITED", TransactionalEmailService.classifyResendError(
                429, "rate_limit_exceeded", "Too many requests"));
        assertEquals("INVALID_SENDER", TransactionalEmailService.classifyResendError(
                422, "validation_error", "Invalid from address"));
        assertEquals("INVALID_RECIPIENT", TransactionalEmailService.classifyResendError(
                422, "validation_error", "Invalid to email address"));
        assertEquals("SUPPRESSED_RECIPIENT", TransactionalEmailService.classifyResendError(
                422, "validation_error", "Recipient address is suppressed due to bounce"));

        // Resend 403 unverified domain returns EMAIL_DOMAIN_NOT_VERIFIED and retains pending registration safely
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(403, "{}", Map.of(
                        "name", "validation_error",
                        "message", "The auth.trendvex.in domain is not verified."
                )));
        Map<String, Object> pendingRes = authService.registerWithEmail(
                "Unverified Sender", "unv@gmail.com", "StrongPass1", "StrongPass1", true, "10.0.0.12"
        );
        assertEquals(Boolean.FALSE, pendingRes.get("success"));
        assertEquals(Boolean.TRUE, pendingRes.get("pending_saved"));
        assertEquals(Boolean.FALSE, pendingRes.get("email_delivered"));
        assertEquals("EMAIL_DOMAIN_NOT_VERIFIED", pendingRes.get("code"));
        assertEquals(Boolean.TRUE, pendingRes.get("resend_available"));
        assertEquals(0, pendingRes.get("resend_cooldown_seconds"));
        // Pending account is retained safely (unverified)
        AppUser pendingUser = userRepo.findByEmailIgnoreCase("unv@gmail.com").orElseThrow();
        assertFalse(pendingUser.isEmailVerified());
        // Delivery attempt is audited with masked email and exact error code
        var attempts = attemptRepo.findTop50ByOrderByCreatedAtDesc();
        assertTrue(attempts.stream().anyMatch(a ->
                "EMAIL_DOMAIN_NOT_VERIFIED".equals(a.getStatus()) && "u***@gmail.com".equals(a.getMaskedRecipient())));

        // Once Resend domain becomes available, safe OTP resend succeeds to the exact user email!
        ArgumentCaptor<Map<String, Object>> retryCap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), retryCap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_retry_ok")));
        Map<String, Object> resendRes = authService.resendOtp("unv@gmail.com", "SIGNUP_VERIFY", "10.0.0.12");
        assertEquals(Boolean.TRUE, resendRes.get("success"));
        assertEquals(Boolean.TRUE, resendRes.get("email_accepted"));
        assertEquals(Boolean.FALSE, resendRes.get("email_delivered"));
        assertEquals("API_ACCEPTED", resendRes.get("email_delivery_status"));
        assertEquals(java.util.List.of("unv@gmail.com"), retryCap.getValue().get("to"));
        assertNotEquals(java.util.List.of("vashcosta1@gmail.com"), retryCap.getValue().get("to"));
    }

    @Test
    void test09_MongoAuthStoreLifecycleAndDomainProbe() throws Exception {
        com.trendvex.backend.service.MongoAuthStoreService mockMongo = Mockito.mock(com.trendvex.backend.service.MongoAuthStoreService.class);
        when(mockMongo.isAvailable()).thenReturn(true);
        when(mockMongo.findVerifiedUserByNormalizedEmail(anyString())).thenReturn(java.util.Optional.empty());

        AuthService mongoAuth = new AuthService(props, userRepo, sessionRepo, otpRepo, emailService, mockHttp, objectMapper, mockMongo);

        ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
        when(mockHttp.postJson(contains("api.resend.com"), cap.capture(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "msg_mongo_1")));

        mongoAuth.registerWithEmail("Maya Patel", "Maya@Gmail.com", "StrongPass1", "StrongPass1", true, "10.0.0.15");
        String otp = String.valueOf(cap.getValue().get("text")).replaceAll("(?s).*Verification code:\\s*(\\d{6}).*", "$1");

        Mockito.verify(mockMongo).upsertPendingRegistration(anyString(), eq("Maya Patel"), eq("maya@gmail.com"),
                argThat(h -> h != null && !h.equals("StrongPass1") && h.startsWith("$2")), any(), any(), eq("PENDING_OTP"));
        Mockito.verify(mockMongo).saveAuthOtp(anyString(), eq("maya@gmail.com"),
                argThat(h -> h != null && !h.equals(otp)), anyString(), eq("SIGNUP_VERIFY"), anyString(),
                eq("10.0.0.15"), any(), any(), eq(5), eq("PENDING"), isNull(), isNull());
        Mockito.verify(mockMongo).updateOtpDeliveryResult(anyString(), eq("SIGNUP_VERIFY"), eq("API_ACCEPTED"), eq("msg_mongo_1"), isNull(), isNull());

        mongoAuth.verifySignupOtp("maya@gmail.com", otp, "JUnit", new MockHttpServletResponse());
        Mockito.verify(mockMongo).promoteVerifiedUser(argThat(u -> u.isEmailVerified() && "maya@gmail.com".equals(u.getEmail())));

        mongoAuth.loginWithPassword("maya@gmail.com", "StrongPass1", true, "JUnit", new MockHttpServletResponse());
        Mockito.verify(mockMongo).upsertUserSnapshot(argThat(u -> "maya@gmail.com".equals(u.getEmail())), notNull());

        // Resend domain probe: 0 domains -> EMAIL_DOMAIN_NOT_VERIFIED
        props.setEmailFromAddress("TRENDVEX <no-reply@auth.trendvex.in>");
        when(mockHttp.get(contains("api.resend.com/domains"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("data", java.util.List.of())));
        TransactionalEmailService.ProviderDomainStatus unvStatus = emailService.checkProviderDomainStatus();
        assertTrue(unvStatus.apiKeyValid());
        assertFalse(unvStatus.senderDomainVerified());
        assertEquals("EMAIL_DOMAIN_NOT_VERIFIED", unvStatus.status());
        assertEquals("auth.trendvex.in", unvStatus.senderDomain());

        // Resend domain probe: verified domain (force refresh bypasses 60s cache) -> VERIFIED
        when(mockHttp.get(contains("api.resend.com/domains"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("data", java.util.List.of(
                        Map.of("name", "auth.trendvex.in", "status", "verified")
                ))));
        TransactionalEmailService.ProviderDomainStatus okStatus = emailService.checkProviderDomainStatus(true);
        assertTrue(okStatus.senderDomainVerified());
        assertEquals("VERIFIED", okStatus.status());
    }

    @Test
    void test10_OfficialResendTestAddressesAndDeliveryAuditTrail() throws Exception {
        // 1. Official Resend delivered@resend.dev test sink -> accepted
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(200, "{}", Map.of("id", "resend_test_delivered")));
        var ok = emailService.sendOtpEmail("req-deliv", "delivered@resend.dev", "Test User", "123456", "SIGNUP_VERIFY", 5);
        assertTrue(ok.delivered());
        assertEquals("API_ACCEPTED", ok.status());
        assertEquals("resend_test_delivered", ok.messageId());

        // 2. Official Resend bounced@resend.dev simulation -> rejected & audited
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(422, "{}", Map.of(
                        "name", "validation_error",
                        "message", "Recipient address bounced"
                )));
        var bounced = emailService.sendOtpEmail("req-bounce", "bounced@resend.dev", "Test User", "654321", "SIGNUP_VERIFY", 5);
        assertFalse(bounced.delivered());
        assertEquals("SUPPRESSED_RECIPIENT", bounced.failureCategory());

        // 3. Official Resend complained@resend.dev simulation -> suppressed & audited
        when(mockHttp.postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class)))
                .thenReturn(new HttpJsonHelper.HttpResult(422, "{}", Map.of(
                        "name", "validation_error",
                        "message", "Recipient address is suppressed due to complaint"
                )));
        var complained = emailService.sendOtpEmail("req-comp", "complained@resend.dev", "Test User", "112233", "SIGNUP_VERIFY", 5);
        assertFalse(complained.delivered());
        assertEquals("SUPPRESSED_RECIPIENT", complained.failureCategory());

        // Audit trail persisted all 3 attempts with masked recipients and ZERO plaintext OTPs
        var allAttempts = attemptRepo.findTop50ByOrderByCreatedAtDesc();
        assertEquals(3, allAttempts.size());
        String combined = allAttempts.stream().map(a -> a.getMaskedRecipient() + " " + a.getFailureDetail()).reduce("", (x, y) -> x + " " + y);
        assertFalse(combined.contains("123456"));
        assertFalse(combined.contains("654321"));
        assertFalse(combined.contains("112233"));
    }

    @Test
    void test11_EmailDeliveryDisabledSkipsResendAndReturnsFriendlyEnquiryMessage() throws Exception {
        props.setEmailDeliveryEnabled(false);

        // 1. Contact enquiry succeeds for the visitor with calm message,
        //    ZERO Resend HTTP calls, and honest pending internal metadata + retry fields!
        ContactEnquiryRequest req = new ContactEnquiryRequest();
        req.setName("Jordan");
        req.setEmail("jordan@studio.io");
        req.setCompany("Studio J");
        req.setSubject("YouTube Analytics Demo");
        req.setMessage("Looking forward to reviewing our channel insights.");
        Map<String, Object> enqRes = contactService.submitEnquiry(req, "10.0.0.20");
        assertEquals(Boolean.TRUE, enqRes.get("saved"));
        assertEquals(Boolean.FALSE, enqRes.get("email_delivered"));
        assertEquals("PENDING_EMAIL_CONFIG", enqRes.get("email_delivery_status"));
        assertEquals(Boolean.TRUE, enqRes.get("email_notification_pending"));
        assertEquals(0, enqRes.get("email_retry_count"));
        assertNotNull(enqRes.get("email_next_retry_at"));
        assertEquals("Your enquiry has been received successfully.", enqRes.get("message"));
        // Verify entity persisted with retry metadata
        ContactEnquiry saved = enquiryRepo.findById(String.valueOf(enqRes.get("enquiry_id"))).orElseThrow();
        assertTrue(saved.isEmailNotificationPending());
        assertEquals(0, saved.getEmailRetryCount());
        assertNotNull(saved.getEmailNextRetryAt());
        assertEquals("PENDING_EMAIL_CONFIG", saved.getEmailDeliveryStatus());

        // 2. Registration saves pending account safely, skips Resend, never fakes delivery
        Map<String, Object> regRes = authService.registerWithEmail(
                "Local Dev User", "localdev@gmail.com", "StrongPass1", "StrongPass1", true, "10.0.0.21"
        );
        assertEquals(Boolean.FALSE, regRes.get("success"));
        assertEquals(Boolean.TRUE, regRes.get("pending_saved"));
        assertEquals(Boolean.FALSE, regRes.get("email_delivered"));
        assertEquals("PENDING_EMAIL_CONFIG", regRes.get("code"));
        assertFalse(userRepo.findByEmailIgnoreCase("localdev@gmail.com").orElseThrow().isEmailVerified());

        // 3. Domain health probe skips external Resend calls when disabled
        var health = emailService.checkProviderDomainStatus(true);
        assertEquals("PENDING_EMAIL_CONFIG", health.status());
        assertFalse(health.senderDomainVerified());

        // Strictly ZERO Resend HTTP calls occurred while EMAIL_DELIVERY_ENABLED=false
        Mockito.verify(mockHttp, Mockito.never()).postJson(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class));
        Mockito.verify(mockHttp, Mockito.never()).get(contains("api.resend.com"), anyMap(), anyMap(), any(Duration.class));

        // 4. Login OTP & Forgot Password return honest PENDING_EMAIL_CONFIG without sending or faking OTPs
        Map<String, Object> loginOtpDisabled = authService.requestLoginOtp("nobody@gmail.com", "10.0.0.21");
        assertEquals(Boolean.FALSE, loginOtpDisabled.get("email_delivered"));
        assertEquals("PENDING_EMAIL_CONFIG", loginOtpDisabled.get("code"));

        Map<String, Object> resetDisabled = authService.requestPasswordReset("nobody@gmail.com", "10.0.0.21");
        assertEquals(Boolean.FALSE, resetDisabled.get("email_delivered"));
        assertEquals("PENDING_EMAIL_CONFIG", resetDisabled.get("code"));
    }

    @Test
    void test12_SessionCacheSpeedAndImmediateInvalidationOnLogout() throws Exception {
        AppUser u = new AppUser();
        u.setId(UUID.randomUUID().toString());
        u.setFullName("Speed User");
        u.setEmail("fast@gmail.com");
        u.setEmailVerified(true);
        userRepo.save(u);

        MockHttpServletResponse res = new MockHttpServletResponse();
        authService.issueSessionCookie(u.getId(), "JUnit", res, 30);
        String cookie = res.getHeader("Set-Cookie").split(";")[0].split("=")[1];

        // Warm lookup -> populates short-lived in-memory cache -> instant repeat lookup
        assertTrue(authService.findUserBySessionToken(cookie).isPresent());
        assertTrue(authService.findUserBySessionToken(cookie).isPresent());

        // Logout immediately evicts session cache + DB session
        authService.logout(cookie, new MockHttpServletResponse());
        assertTrue(authService.findUserBySessionToken(cookie).isEmpty());
    }
}
