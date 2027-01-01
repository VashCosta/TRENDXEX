package com.trendvex.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.model.AuthOtpToken;
import com.trendvex.backend.model.UserSession;
import com.trendvex.backend.provider.HttpJsonHelper;
import com.trendvex.backend.repository.AppUserRepository;
import com.trendvex.backend.repository.AuthOtpTokenRepository;
import com.trendvex.backend.repository.UserSessionRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class AuthService {

    public static final String SESSION_COOKIE = "trendvex_session";
    public static final String OAUTH_STATE_COOKIE = "trendvex_oauth_state";
    private static final long SESSION_TTL_DAYS = 14L;
    private static final int MAX_OTP_PER_HOUR = 6;
    private static final int MAX_OTP_PER_IP_HOUR = 15;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final long SESSION_CACHE_TTL_MS = 15_000L;
    private static final int MAX_SESSION_CACHE_ENTRIES = 1000;

    private record CachedSessionUser(AppUser user, Instant sessionExpiresAt, long cachedAtMs) {}

    private final TrendvexProperties properties;
    private final AppUserRepository userRepo;
    private final UserSessionRepository sessionRepo;
    private final AuthOtpTokenRepository otpRepo;
    private final TransactionalEmailService emailService;
    private final HttpJsonHelper httpJsonHelper;
    private final ObjectMapper objectMapper;
    private final MongoAuthStoreService mongoAuthStore;
    private final ConcurrentHashMap<String, CachedSessionUser> sessionCache = new ConcurrentHashMap<>();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
    private final SecureRandom secureRandom = new SecureRandom();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public AuthService(
            TrendvexProperties properties,
            AppUserRepository userRepo,
            UserSessionRepository sessionRepo,
            AuthOtpTokenRepository otpRepo,
            TransactionalEmailService emailService,
            HttpJsonHelper httpJsonHelper,
            ObjectMapper objectMapper
    ) {
        this(properties, userRepo, sessionRepo, otpRepo, emailService, httpJsonHelper, objectMapper, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public AuthService(
            TrendvexProperties properties,
            AppUserRepository userRepo,
            UserSessionRepository sessionRepo,
            AuthOtpTokenRepository otpRepo,
            TransactionalEmailService emailService,
            HttpJsonHelper httpJsonHelper,
            ObjectMapper objectMapper,
            MongoAuthStoreService mongoAuthStore
    ) {
        this.properties = properties;
        this.userRepo = userRepo;
        this.sessionRepo = sessionRepo;
        this.otpRepo = otpRepo;
        this.emailService = emailService;
        this.httpJsonHelper = httpJsonHelper;
        this.objectMapper = objectMapper;
        this.mongoAuthStore = mongoAuthStore;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void warmUpAuthPipeline() {
        try {
            userRepo.count();
            passwordEncoder.matches("w", passwordEncoder.encode("w"));
        } catch (Exception ignored) {
            // Non-fatal warmup
        }
    }

    public Map<String, Object> getPublicConfig() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("social_auth_enabled", properties.isSocialAuthEnabled());
        out.put("google_oauth_configured", false);
        out.put("instagram_auth_enabled", false);
        out.put("email_delivery_enabled", emailService.isEmailDeliveryEnabled());
        out.put("email_delivery_configured", emailService.isConfigured());
        out.put("email_provider", emailService.getActiveProviderName());
        out.put("require_email_otp", properties.isAuthRequireEmailOtp());
        out.put("mongo_connected", mongoAuthStore != null && mongoAuthStore.isAvailable());
        out.put("enquiry_receiver_email", properties.getEnquiryReceiverEmail());
        out.put("otp_expiry_minutes", properties.getAuthOtpExpiryMinutes());
        out.put("otp_resend_cooldown_seconds", properties.getAuthOtpResendCooldownSeconds());
        return out;
    }

    public com.trendvex.backend.service.email.EmailProvider.EmailHealthStatus checkEmailProviderHealth() {
        return emailService.checkHealth();
    }

    public boolean isGoogleOAuthConfigured() {
        return properties.isSocialAuthEnabled()
                && !properties.getGoogleClientId().isEmpty()
                && !properties.getGoogleClientSecret().isEmpty();
    }

    public Map<String, Object> toUserDto(AppUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("full_name", u.getFullName());
        m.put("email", u.getEmail());
        m.put("avatar_url", u.getAvatarUrl());
        m.put("auth_provider", u.getAuthProvider());
        m.put("email_verified", u.isEmailVerified());
        m.put("role", u.getRole());
        m.put("is_admin", "ADMIN".equalsIgnoreCase(u.getRole()) || properties.isAdminEmail(u.getEmail()));
        m.put("has_password", u.getPasswordHash() != null && !u.getPasswordHash().isBlank());
        m.put("deletion_requested_at", u.getDeletionRequestedAt() != null ? u.getDeletionRequestedAt().toString() : null);
        m.put("created_at", u.getCreatedAt() != null ? u.getCreatedAt().toString() : null);
        return m;
    }

    @Transactional
    public Map<String, Object> registerWithEmail(
            String fullName,
            String emailRaw,
            String password,
            String confirmPassword,
            boolean acceptTerms,
            String clientIp
    ) {
        return registerWithEmail(fullName, emailRaw, password, confirmPassword, acceptTerms, clientIp, null, null);
    }

    @Transactional
    public Map<String, Object> registerWithEmail(
            String fullName,
            String emailRaw,
            String password,
            String confirmPassword,
            boolean acceptTerms,
            String clientIp,
            String userAgent,
            HttpServletResponse response
    ) {
        String name = fullName == null ? "" : fullName.trim();
        String email = normalizeEmail(emailRaw);
        if (name.length() < 2 || name.length() > 150) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter your full name (2–150 characters).");
        }
        if (!isValidEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid email address.");
        }
        if (!acceptTerms) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please accept the Terms of Service and Privacy Policy.");
        }
        validatePasswordStrength(password, confirmPassword);

        boolean requireOtp = properties.isAuthRequireEmailOtp();
        if (requireOtp && emailService.isEmailDeliveryEnabled() && !emailService.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email verification is not configured on this server yet (" + emailService.getActiveProviderName()
                            + "). Please set the backend email relay environment variables.");
        }

        if (mongoAuthStore != null && mongoAuthStore.isAvailable()
                && mongoAuthStore.findVerifiedUserByNormalizedEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "An account with this email is already registered. Please sign in instead.");
        }

        Optional<AppUser> existingOpt = userRepo.findByEmailIgnoreCase(email);
        AppUser user;
        String registrationId = UUID.randomUUID().toString();
        String passwordHash = passwordEncoder.encode(password);
        Instant now = Instant.now();
        if (existingOpt.isPresent()) {
            user = existingOpt.get();
            if (user.isEmailVerified()) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "An account with this email is already registered. Please sign in instead.");
            }
            registrationId = user.getId();
            user.setFullName(name);
            user.setPasswordHash(passwordHash);
            user.setTermsAcceptedAt(now);
            user.setUpdatedAt(now);
            userRepo.save(user);
        } else {
            user = new AppUser();
            user.setId(registrationId);
            user.setFullName(name);
            user.setEmail(email);
            user.setPasswordHash(passwordHash);
            user.setAuthProvider("EMAIL");
            user.setEmailVerified(false);
            user.setTermsAcceptedAt(now);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            userRepo.save(user);
        }

        if (!requireOtp) {
            if (response != null) {
                issueSessionCookie(user.getId(), userAgent, response, 30L);
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("success", true);
            out.put("requires_otp", false);
            out.put("registration_id", registrationId);
            out.put("email", email);
            out.put("user", toUserDto(user));
            out.put("message", "Account created successfully.");
            return out;
        }

        if (mongoAuthStore != null) {
            mongoAuthStore.upsertUserSnapshot(user, null);
            mongoAuthStore.recordActivity(
                    user.getId(),
                    email,
                    "USER_REGISTERED",
                    "New account registration submitted",
                    userAgent,
                    Map.of("auth_provider", user.getAuthProvider(), "requires_otp", requireOtp)
            );
            mongoAuthStore.upsertPendingRegistration(
                    registrationId, name, email, passwordHash,
                    now, now.plus(Duration.ofHours(24)), "PENDING_OTP"
            );
        }

        TransactionalEmailService.EmailDeliveryResult delivery;
        try {
            delivery = sendOtp(user, "SIGNUP_VERIFY", clientIp, registrationId);
        } catch (ApiException ex) {
            if (mongoAuthStore != null) {
                mongoAuthStore.updatePendingRegistrationStatus(email, "DELIVERY_FAILED");
            }
            throw ex;
        }

        if (!delivery.delivered()) {
            if (TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG.equals(delivery.status())) {
                if (mongoAuthStore != null) {
                    mongoAuthStore.updatePendingRegistrationStatus(email, "PENDING_EMAIL_CONFIG");
                }
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("success", false);
                pending.put("pending_saved", true);
                pending.put("requires_otp", true);
                pending.put("email_delivered", false);
                pending.put("code", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
                pending.put("email_delivery_status", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
                pending.put("internal_status_note", "Email notification is pending configuration.");
                pending.put("resend_available", true);
                pending.put("registration_id", registrationId);
                pending.put("email", email);
                pending.put("otp_expiry_minutes", properties.getAuthOtpExpiryMinutes());
                pending.put("resend_cooldown_seconds", 0);
                pending.put("message", "Your registration has been saved securely. Email verification is pending activation — you can request your code once email delivery is enabled.");
                return pending;
            }
            if (TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED.equals(delivery.failureCategory())) {
                if (mongoAuthStore != null) {
                    mongoAuthStore.updatePendingRegistrationStatus(email, "PENDING_EMAIL_VERIFICATION");
                }
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("success", false);
                pending.put("pending_saved", true);
                pending.put("requires_otp", true);
                pending.put("email_delivered", false);
                pending.put("code", TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED);
                pending.put("email_delivery_status", TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED);
                pending.put("resend_available", true);
                pending.put("registration_id", registrationId);
                pending.put("email", email);
                pending.put("otp_expiry_minutes", properties.getAuthOtpExpiryMinutes());
                pending.put("resend_cooldown_seconds", 0);
                pending.put("message", "Your registration is saved safely as pending. Email delivery is paused until '"
                        + emailService.extractSenderDomain() + "' is verified in Resend (EMAIL_DOMAIN_NOT_VERIFIED). "
                        + "You can resend the verification code once DNS verification completes.");
                return pending;
            }
            if (mongoAuthStore != null) {
                mongoAuthStore.updatePendingRegistrationStatus(email, "DELIVERY_FAILED");
            }
            throw new ApiException(
                    "FAILED_NOT_CONFIGURED".equals(delivery.status()) ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY,
                    delivery.detail()
            );
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("pending_saved", true);
        out.put("requires_otp", true);
        out.put("email_accepted", true);
        out.put("email_delivered", "DELIVERED".equals(delivery.status()));
        out.put("email_delivery_status", delivery.status());
        out.put("email_provider_message_id", delivery.messageId());
        out.put("registration_id", registrationId);
        out.put("email", email);
        out.put("otp_expiry_minutes", properties.getAuthOtpExpiryMinutes());
        out.put("resend_cooldown_seconds", properties.getAuthOtpResendCooldownSeconds());
        out.put("message", "A 6-digit verification code has been dispatched to " + email + ". Please check your inbox (and spam folder).");
        return out;
    }

    @Transactional
    public Map<String, Object> verifySignupOtp(String emailRaw, String otpCode, String userAgent, HttpServletResponse response) {
        String email = normalizeEmail(emailRaw);
        verifyOtpInternal(email, "SIGNUP_VERIFY", otpCode);

        AppUser user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found."));
        user.setEmailVerified(true);
        user.setUpdatedAt(Instant.now());
        userRepo.save(user);

        if (mongoAuthStore != null) {
            mongoAuthStore.promoteVerifiedUser(user);
            mongoAuthStore.recordActivity(
                    user.getId(),
                    email,
                    "EMAIL_VERIFIED",
                    "Email verified via OTP",
                    userAgent,
                    Map.of("email_verified", true)
            );
        }

        issueSessionCookie(user.getId(), userAgent, response);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("user", toUserDto(user));
        out.put("message", "Email verified successfully. Welcome to TRENDVEX.");
        return out;
    }

    @Transactional
    public Map<String, Object> resendOtp(String emailRaw, String purposeRaw, String clientIp) {
        String email = normalizeEmail(emailRaw);
        String purpose = normalizePurpose(purposeRaw);
        if (!isValidEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid email address.");
        }
        if (emailService.isEmailDeliveryEnabled() && !emailService.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Transactional email provider is not configured on this server.");
        }
        Optional<AppUser> userOpt = userRepo.findByEmailIgnoreCase(email);
        if (userOpt.isEmpty()) {
            // Avoid user enumeration on PASSWORD_RESET resend
            if ("PASSWORD_RESET".equals(purpose)) {
                return Map.of("success", true, "message", "If an account exists for this email, a new code has been sent.");
            }
            throw new ApiException(HttpStatus.NOT_FOUND, "Account not found.");
        }
        TransactionalEmailService.EmailDeliveryResult delivery = sendOtp(userOpt.get(), purpose, clientIp, userOpt.get().getId());
        if (!delivery.delivered()) {
            if (TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG.equals(delivery.status())) {
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("success", false);
                pending.put("pending_saved", true);
                pending.put("email_delivered", false);
                pending.put("code", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
                pending.put("email_delivery_status", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
                pending.put("internal_status_note", "Email notification is pending configuration.");
                pending.put("resend_available", true);
                pending.put("resend_cooldown_seconds", 0);
                pending.put("message", "Email verification is pending configuration. Your account record remains saved safely.");
                return pending;
            }
            if (TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED.equals(delivery.failureCategory())) {
                if ("SIGNUP_VERIFY".equals(purpose) && mongoAuthStore != null) {
                    mongoAuthStore.updatePendingRegistrationStatus(email, "PENDING_EMAIL_VERIFICATION");
                }
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("success", false);
                pending.put("pending_saved", true);
                pending.put("email_delivered", false);
                pending.put("code", TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED);
                pending.put("email_delivery_status", TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED);
                pending.put("resend_available", true);
                pending.put("resend_cooldown_seconds", 0);
                pending.put("message", "Email sending domain '" + emailService.extractSenderDomain()
                        + "' is not yet verified in Resend (EMAIL_DOMAIN_NOT_VERIFIED). Your pending registration remains saved safely.");
                return pending;
            }
            throw new ApiException(
                    "FAILED_NOT_CONFIGURED".equals(delivery.status()) ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY,
                    delivery.detail()
            );
        }
        if ("SIGNUP_VERIFY".equals(purpose) && mongoAuthStore != null) {
            mongoAuthStore.updatePendingRegistrationStatus(email, "PENDING_OTP");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("email_accepted", true);
        out.put("email_delivered", "DELIVERED".equals(delivery.status()));
        out.put("email_delivery_status", delivery.status());
        out.put("email_provider_message_id", delivery.messageId());
        out.put("resend_cooldown_seconds", properties.getAuthOtpResendCooldownSeconds());
        out.put("message", "A new 6-digit verification code has been dispatched to " + email + ".");
        return out;
    }

    @Transactional
    public Map<String, Object> loginWithPassword(String emailRaw, String password, String userAgent, HttpServletResponse response) {
        return loginWithPassword(emailRaw, password, true, userAgent, response);
    }

    @Transactional
    public Map<String, Object> loginWithPassword(String emailRaw, String password, boolean rememberMe, String userAgent, HttpServletResponse response) {
        String email = normalizeEmail(emailRaw);
        if (!isValidEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid email address.");
        }
        if (password == null || password.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter your password.");
        }

        AppUser user = findUserForAuth(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found for this email address."));

        if (user.getDeletionRequestedAt() != null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has a pending deletion request.");
        }
        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Please use Forgot Password to set an email password for this account.");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect password. Please try again.");
        }
        if (properties.isAuthRequireEmailOtp() && !user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Your email is not verified yet. Please verify the 6-digit code sent to your inbox.");
        }

        if (mongoAuthStore != null) {
            Instant loginNow = Instant.now();
            mongoAuthStore.upsertUserSnapshot(user, loginNow);
            mongoAuthStore.recordActivity(
                    user.getId(),
                    email,
                    "LOGIN",
                    "Signed in with email and password",
                    userAgent,
                    Map.of("remember_me", rememberMe)
            );
        }

        issueSessionCookie(user.getId(), userAgent, response, rememberMe ? 30L : 1L);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("user", toUserDto(user));
        return out;
    }

    @Transactional
    public Map<String, Object> requestLoginOtp(String emailRaw, String clientIp) {
        String email = normalizeEmail(emailRaw);
        if (!isValidEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid email address.");
        }
        if (!emailService.isEmailDeliveryEnabled()) {
            Map<String, Object> pending = new LinkedHashMap<>();
            pending.put("success", false);
            pending.put("email_delivered", false);
            pending.put("code", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
            pending.put("email_delivery_status", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
            pending.put("internal_status_note", "Email notification is pending configuration.");
            pending.put("message", "Email OTP sign-in is pending email activation. Please sign in with Gmail & Password.");
            return pending;
        }
        if (!emailService.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email OTP login is unavailable until the transactional email provider is configured.");
        }
        final String[] pendingCode = {null};
        userRepo.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (user.isEmailVerified() && user.getDeletionRequestedAt() == null) {
                TransactionalEmailService.EmailDeliveryResult d = sendOtp(user, "LOGIN_OTP", clientIp, user.getId());
                if (!d.delivered()) {
                    if (TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG.equals(d.status())) {
                        pendingCode[0] = TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG;
                    } else if (TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED.equals(d.failureCategory())) {
                        pendingCode[0] = TransactionalEmailService.CODE_EMAIL_DOMAIN_NOT_VERIFIED;
                    } else {
                        throw new ApiException(
                                "FAILED_NOT_CONFIGURED".equals(d.status()) ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.BAD_GATEWAY,
                                d.detail()
                        );
                    }
                }
            }
        });
        if (pendingCode[0] != null) {
            boolean disabled = TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG.equals(pendingCode[0]);
            Map<String, Object> pending = new LinkedHashMap<>();
            pending.put("success", false);
            pending.put("email_delivered", false);
            pending.put("code", pendingCode[0]);
            pending.put("email_delivery_status", pendingCode[0]);
            pending.put("internal_status_note", "Email notification is pending configuration.");
            pending.put("message", disabled
                    ? "Email OTP sign-in is pending activation. Please sign in with Gmail & Password."
                    : "Email verification service is pending domain activation. Please sign in with Gmail & Password.");
            return pending;
        }
        return Map.of(
                "success", true,
                "email_accepted", true,
                "email_delivered", false,
                "email_delivery_status", emailService.activeProvider().acceptedStatus(),
                "message", "If a verified account exists for this email, a 6-digit sign-in code has been dispatched."
        );
    }

    @Transactional
    public Map<String, Object> verifyLoginOtp(String emailRaw, String otpCode, String userAgent, HttpServletResponse response) {
        return verifyLoginOtp(emailRaw, otpCode, true, userAgent, response);
    }

    @Transactional
    public Map<String, Object> verifyLoginOtp(String emailRaw, String otpCode, boolean rememberMe, String userAgent, HttpServletResponse response) {
        String email = normalizeEmail(emailRaw);
        verifyOtpInternal(email, "LOGIN_OTP", otpCode);
        AppUser user = findUserForAuth(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account not found."));
        if (user.getDeletionRequestedAt() != null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account has a pending deletion request.");
        }
        if (mongoAuthStore != null) {
            Instant loginNow = Instant.now();
            mongoAuthStore.upsertUserSnapshot(user, loginNow);
            mongoAuthStore.recordActivity(
                    user.getId(),
                    email,
                    "LOGIN_OTP",
                    "Signed in with email OTP",
                    userAgent,
                    Map.of("remember_me", rememberMe)
            );
        }
        issueSessionCookie(user.getId(), userAgent, response, rememberMe ? 30L : 1L);
        return Map.of("success", true, "user", toUserDto(user));
    }

    @Transactional
    public Map<String, Object> requestPasswordReset(String emailRaw, String clientIp) {
        String email = normalizeEmail(emailRaw);
        if (!isValidEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid email address.");
        }
        if (!emailService.isEmailDeliveryEnabled()) {
            Map<String, Object> pending = new LinkedHashMap<>();
            pending.put("success", false);
            pending.put("email_delivered", false);
            pending.put("code", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
            pending.put("email_delivery_status", TransactionalEmailService.CODE_PENDING_EMAIL_CONFIG);
            pending.put("internal_status_note", "Email notification is pending configuration.");
            pending.put("message", "Password recovery emails are paused while email delivery is disabled in local development.");
            return pending;
        }
        if (!emailService.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Password recovery email is unavailable until the backend email provider ("
                            + emailService.getActiveProviderName() + ") is configured.");
        }
        // Anti-enumeration: always return the same neutral message whether or not email exists
        userRepo.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (user.getDeletionRequestedAt() == null) {
                try {
                    TransactionalEmailService.EmailDeliveryResult d = sendOtp(user, "PASSWORD_RESET", clientIp, user.getId());
                    if (!d.delivered()) {
                        log.error("Password reset email delivery failed for {} (code={}, status={})",
                                TransactionalEmailService.maskEmail(email), d.failureCategory(), d.httpStatus());
                    }
                } catch (ApiException ex) {
                    if (ex.getStatus() == HttpStatus.TOO_MANY_REQUESTS) {
                        log.debug("Password reset OTP rate-limited for {}", TransactionalEmailService.maskEmail(email));
                    } else {
                        log.error("Password reset email delivery failed for {} (status={}, reason={})",
                                TransactionalEmailService.maskEmail(email), ex.getStatus().value(), ex.getMessage());
                    }
                }
            }
        });
        return Map.of(
                "success", true,
                "message", "If an account exists for this email, a 6-digit password reset code has been sent."
        );
    }

    @Transactional
    public Map<String, Object> resetPassword(String emailRaw, String otpCode, String newPassword, String confirmPassword) {
        String email = normalizeEmail(emailRaw);
        validatePasswordStrength(newPassword, confirmPassword);
        verifyOtpInternal(email, "PASSWORD_RESET", otpCode);

        AppUser user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unable to reset password for this code."));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        if ("GOOGLE".equals(user.getAuthProvider())) {
            user.setAuthProvider("BOTH");
        }
        user.setEmailVerified(true);
        user.setUpdatedAt(Instant.now());
        userRepo.save(user);

        if (mongoAuthStore != null) {
            mongoAuthStore.updateUserPasswordHash(email, user.getPasswordHash(), user.getAuthProvider());
        }

        sessionRepo.revokeAllForUser(user.getId());
        evictSessionsForUser(user.getId());
        emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());

        return Map.of("success", true, "message", "Your password has been updated. Please sign in with your new password.");
    }

    @Transactional
    public Map<String, Object> changePassword(AppUser user, String currentPassword, String newPassword, String confirmPassword, HttpServletResponse response, String userAgent) {
        if (user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Current password is incorrect.");
            }
        }
        validatePasswordStrength(newPassword, confirmPassword);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        if ("GOOGLE".equals(user.getAuthProvider())) {
            user.setAuthProvider("BOTH");
        }
        user.setUpdatedAt(Instant.now());
        userRepo.save(user);

        if (mongoAuthStore != null) {
            mongoAuthStore.updateUserPasswordHash(normalizeEmail(user.getEmail()), user.getPasswordHash(), user.getAuthProvider());
            mongoAuthStore.recordActivity(
                    user.getId(),
                    normalizeEmail(user.getEmail()),
                    "PASSWORD_CHANGED",
                    "Account password updated",
                    userAgent,
                    Map.of("auth_provider", user.getAuthProvider())
            );
        }

        sessionRepo.revokeAllForUser(user.getId());
        evictSessionsForUser(user.getId());
        issueSessionCookie(user.getId(), userAgent, response);
        emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());

        return Map.of("success", true, "message", "Password updated successfully.");
    }

    @Transactional
    public Map<String, Object> requestAccountDeletion(AppUser user, HttpServletResponse response) {
        user.setDeletionRequestedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        userRepo.save(user);
        sessionRepo.revokeAllForUser(user.getId());
        evictSessionsForUser(user.getId());
        clearSessionCookie(response);
        return Map.of("success", true, "message", "Your account deletion request has been recorded and you have been signed out.");
    }

    @Transactional
    public void logout(String rawSessionToken, HttpServletResponse response) {
        if (rawSessionToken != null && !rawSessionToken.isBlank()) {
            String hash = sha256Hex(rawSessionToken);
            sessionCache.remove(hash);
            sessionRepo.findById(hash).ifPresent(s -> {
                s.setRevoked(true);
                sessionRepo.save(s);
                if (mongoAuthStore != null) {
                    String email = userRepo.findById(s.getUserId())
                            .map(u -> normalizeEmail(u.getEmail()))
                            .orElse(null);
                    mongoAuthStore.recordActivity(
                            s.getUserId(),
                            email,
                            "LOGOUT",
                            "User signed out",
                            s.getUserAgent(),
                            Map.of()
                    );
                }
            });
        }
        clearSessionCookie(response);
    }

    public String buildGoogleAuthorizationUrl(HttpServletResponse response) {
        if (!properties.isSocialAuthEnabled()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google authentication is temporarily disabled. Please sign in with email and password.");
        }
        if (!isGoogleOAuthConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google Sign-In is not configured yet. Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET in the backend environment.");
        }
        String state = randomUrlSafeToken(24);
        ResponseCookie stateCookie = ResponseCookie.from(OAUTH_STATE_COOKIE, state)
                .httpOnly(true)
                .secure(properties.isSessionCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofMinutes(10))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, stateCookie.toString());

        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + enc(properties.getGoogleClientId())
                + "&redirect_uri=" + enc(properties.getGoogleOauthRedirectUri())
                + "&response_type=code"
                + "&scope=" + enc("openid email profile")
                + "&state=" + enc(state)
                + "&access_type=online"
                + "&prompt=select_account";
    }

    @Transactional
    public AppUser handleGoogleCallback(
            String code,
            String state,
            String expectedStateCookie,
            String error,
            String userAgent,
            HttpServletResponse response
    ) {
        // Clear state cookie immediately (single use)
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(OAUTH_STATE_COOKIE, "")
                .httpOnly(true).secure(properties.isSessionCookieSecure()).sameSite("Lax").path("/").maxAge(0).build().toString());

        if (error != null && !error.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Google sign-in was cancelled or denied.");
        }
        if (!isGoogleOAuthConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google OAuth is not configured on this server.");
        }
        if (state == null || expectedStateCookie == null || !constantTimeEquals(state, expectedStateCookie)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid OAuth state parameter. Please try again.");
        }
        if (code == null || code.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing authorization code from Google.");
        }

        try {
            String form = "code=" + enc(code)
                    + "&client_id=" + enc(properties.getGoogleClientId())
                    + "&client_secret=" + enc(properties.getGoogleClientSecret())
                    + "&redirect_uri=" + enc(properties.getGoogleOauthRedirectUri())
                    + "&grant_type=authorization_code";

            HttpRequest tokenReq = HttpRequest.newBuilder()
                    .uri(URI.create("https://oauth2.googleapis.com/token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();

            HttpResponse<String> tokenRes = httpClient.send(tokenReq, HttpResponse.BodyHandlers.ofString());
            if (tokenRes.statusCode() != 200) {
                log.error("Google token exchange failed with HTTP {}", tokenRes.statusCode());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to exchange Google authorization code.");
            }
            Map<String, Object> tokenJson = objectMapper.readValue(tokenRes.body(), new TypeReference<>() {});
            String accessToken = tokenJson.get("access_token") != null ? String.valueOf(tokenJson.get("access_token")) : "";
            if (accessToken.isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Google did not return an access token.");
            }

            HttpJsonHelper.HttpResult userInfoRes = httpJsonHelper.get(
                    "https://openidconnect.googleapis.com/v1/userinfo",
                    Map.of(),
                    Map.of("Authorization", "Bearer " + accessToken),
                    Duration.ofSeconds(10)
            );
            if (userInfoRes.statusCode() != 200 || userInfoRes.json() == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to retrieve Google user profile.");
            }
            Map<String, Object> profile = userInfoRes.json();
            String sub = str(profile.get("sub"));
            String email = normalizeEmail(str(profile.get("email")));
            boolean verified = Boolean.TRUE.equals(profile.get("email_verified"));
            String name = str(profile.get("name"));
            String picture = str(profile.get("picture"));

            if (sub.isBlank() || !isValidEmail(email)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Google profile did not include a valid email.");
            }

            AppUser user = userRepo.findByGoogleSub(sub)
                    .or(() -> userRepo.findByEmailIgnoreCase(email))
                    .orElseGet(() -> {
                        AppUser nu = new AppUser();
                        nu.setId(UUID.randomUUID().toString());
                        nu.setEmail(email);
                        nu.setFullName(name.isBlank() ? email.split("@")[0] : name);
                        nu.setAuthProvider("GOOGLE");
                        nu.setCreatedAt(Instant.now());
                        nu.setTermsAcceptedAt(Instant.now());
                        return nu;
                    });

            if (user.getDeletionRequestedAt() != null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "This account has a pending deletion request.");
            }

            user.setGoogleSub(sub);
            if (!name.isBlank() && (user.getFullName() == null || user.getFullName().isBlank())) {
                user.setFullName(name);
            }
            if (!picture.isBlank()) {
                user.setAvatarUrl(picture);
            }
            if (verified) {
                user.setEmailVerified(true);
            }
            if ("EMAIL".equals(user.getAuthProvider())) {
                user.setAuthProvider("BOTH");
            }
            user.setUpdatedAt(Instant.now());
            userRepo.save(user);

            issueSessionCookie(user.getId(), userAgent, response);
            return user;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Google OAuth error: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Google authentication failed. Please try again.");
        }
    }

    public Optional<AppUser> findUserBySessionToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        String hash = sha256Hex(rawToken);
        long nowMs = System.currentTimeMillis();
        Instant now = Instant.now();

        CachedSessionUser cached = sessionCache.get(hash);
        if (cached != null) {
            if ((nowMs - cached.cachedAtMs()) < SESSION_CACHE_TTL_MS
                    && cached.sessionExpiresAt().isAfter(now)
                    && cached.user().getDeletionRequestedAt() == null) {
                return Optional.of(cached.user());
            }
            sessionCache.remove(hash);
        }

        Optional<UserSession> sessionOpt = sessionRepo.findById(hash);
        if (sessionOpt.isEmpty()) return Optional.empty();
        UserSession s = sessionOpt.get();
        if (s.isRevoked() || s.getExpiresAt().isBefore(now)) {
            return Optional.empty();
        }
        Optional<AppUser> userOpt = userRepo.findById(s.getUserId()).filter(u -> u.getDeletionRequestedAt() == null);
        userOpt.ifPresent(u -> {
            if (sessionCache.size() > MAX_SESSION_CACHE_ENTRIES) {
                sessionCache.clear();
            }
            sessionCache.put(hash, new CachedSessionUser(u, s.getExpiresAt(), nowMs));
        });
        return userOpt;
    }

    private Optional<AppUser> findUserForAuth(String normalizedEmail) {
        Optional<AppUser> local = userRepo.findByEmailIgnoreCase(normalizedEmail);
        if (local.isPresent()) {
            return local;
        }
        if (mongoAuthStore != null && mongoAuthStore.isAvailable()) {
            Optional<com.trendvex.backend.model.mongo.UserDocument> mongoUser =
                    mongoAuthStore.findVerifiedUserByNormalizedEmail(normalizedEmail);
            if (mongoUser.isPresent()) {
                var md = mongoUser.get();
                AppUser hydrated = new AppUser();
                hydrated.setId(md.getId() != null ? md.getId() : UUID.randomUUID().toString());
                hydrated.setFullName(md.getFullName() != null ? md.getFullName() : normalizedEmail.split("@")[0]);
                hydrated.setEmail(normalizedEmail);
                hydrated.setPasswordHash(md.getPasswordHash());
                hydrated.setAvatarUrl(md.getAvatarUrl());
                hydrated.setAuthProvider(md.getAuthProvider() != null ? md.getAuthProvider() : "EMAIL");
                hydrated.setGoogleSub(md.getGoogleSub());
                hydrated.setEmailVerified(md.isEmailVerified());
                hydrated.setCreatedAt(md.getCreatedAt() != null ? md.getCreatedAt() : Instant.now());
                hydrated.setUpdatedAt(Instant.now());
                return Optional.of(userRepo.save(hydrated));
            }
        }
        return Optional.empty();
    }

    private void evictSessionsForUser(String userId) {
        if (userId == null) return;
        sessionCache.entrySet().removeIf(e -> userId.equals(e.getValue().user().getId()));
    }

    public void issueSessionCookie(String userId, String userAgent, HttpServletResponse response) {
        issueSessionCookie(userId, userAgent, response, SESSION_TTL_DAYS);
    }

    public void issueSessionCookie(String userId, String userAgent, HttpServletResponse response, long ttlDays) {
        long safeDays = Math.max(1L, Math.min(ttlDays, 30L));
        String rawToken = randomUrlSafeToken(32);
        UserSession session = new UserSession();
        session.setTokenHash(sha256Hex(rawToken));
        session.setUserId(userId);
        session.setUserAgent(userAgent != null && userAgent.length() > 290 ? userAgent.substring(0, 290) : userAgent);
        session.setCreatedAt(Instant.now());
        session.setExpiresAt(Instant.now().plus(Duration.ofDays(safeDays)));
        session.setRevoked(false);
        sessionRepo.save(session);

        ResponseCookie cookie = ResponseCookie.from(SESSION_COOKIE, rawToken)
                .httpOnly(true)
                .secure(properties.isSessionCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofDays(safeDays))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void clearSessionCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(SESSION_COOKIE, "")
                .httpOnly(true)
                .secure(properties.isSessionCookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private TransactionalEmailService.EmailDeliveryResult sendOtp(AppUser user, String purpose, String clientIp, String registrationId) {
        Instant now = Instant.now();
        String normEmail = normalizeEmail(user.getEmail());
        Optional<AuthOtpToken> lastOpt = otpRepo.findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(normEmail, purpose);
        if (lastOpt.isPresent()) {
            long elapsedSec = Duration.between(lastOpt.get().getCreatedAt(), now).getSeconds();
            int cooldown = properties.getAuthOtpResendCooldownSeconds();
            if (elapsedSec < cooldown) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Please wait " + (cooldown - elapsedSec) + " seconds before requesting a new code.");
            }
        }
        long recentForEmail = otpRepo.countByEmailIgnoreCaseAndPurposeAndCreatedAtAfter(normEmail, purpose, now.minus(Duration.ofHours(1)));
        if (recentForEmail >= MAX_OTP_PER_HOUR) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many verification codes requested. Please try again later.");
        }
        if (clientIp != null && !clientIp.isBlank()) {
            long recentForIp = otpRepo.countByRequestIpAndCreatedAtAfter(clientIp, now.minus(Duration.ofHours(1)));
            if (recentForIp >= MAX_OTP_PER_IP_HOUR) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many verification requests from this network. Please wait before trying again.");
            }
        }

        // Invalidate any previous unused token for the same email+purpose
        lastOpt.ifPresent(prev -> {
            prev.setUsedAt(now);
            otpRepo.save(prev);
        });

        String otpCode = String.format("%06d", secureRandom.nextInt(1_000_000));
        String salt = randomUrlSafeToken(16);
        String otpId = UUID.randomUUID().toString();
        String otpHash = sha256Hex(salt + ":" + otpCode);
        Instant expiresAt = now.plus(Duration.ofMinutes(properties.getAuthOtpExpiryMinutes()));

        AuthOtpToken token = new AuthOtpToken();
        token.setId(otpId);
        token.setEmail(normEmail);
        token.setPurpose(purpose);
        token.setSalt(salt);
        token.setOtpHash(otpHash);
        token.setAttempts(0);
        token.setMaxAttempts(properties.getAuthOtpMaxAttempts());
        token.setRequestIp(clientIp);
        token.setCreatedAt(now);
        token.setExpiresAt(expiresAt);
        otpRepo.save(token);

        if (mongoAuthStore != null) {
            mongoAuthStore.saveAuthOtp(
                    otpId, normEmail, otpHash, salt, purpose, registrationId,
                    clientIp, now, expiresAt, properties.getAuthOtpMaxAttempts(),
                    "PENDING", null, null
            );
        }

        TransactionalEmailService.EmailDeliveryResult delivered = emailService.sendOtpEmail(
                otpId, normEmail, user.getFullName(), otpCode, purpose, properties.getAuthOtpExpiryMinutes()
        );

        if (mongoAuthStore != null) {
            mongoAuthStore.updateOtpDeliveryResult(
                    otpId, purpose, delivered.status(), delivered.messageId(),
                    delivered.delivered() ? null : delivered.failureCategory() + ": " + delivered.providerErrorMessage(),
                    delivered.delivered() ? null : Instant.now()
            );
        }

        if (!delivered.delivered()) {
            // Do not leave a dangling valid OTP if email failed to send (also allows safe retry once DNS verifies)
            token.setUsedAt(Instant.now());
            otpRepo.save(token);
        }
        return delivered;
    }

    private void verifyOtpInternal(String email, String purpose, String otpRaw) {
        String code = otpRaw == null ? "" : otpRaw.trim();
        if (!code.matches("^\\d{6}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid 6-digit code.");
        }
        AuthOtpToken token = otpRepo.findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(email, purpose)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active verification code found. Please request a new code."));

        if (token.getExpiresAt().isBefore(Instant.now())) {
            Instant now = Instant.now();
            token.setUsedAt(now);
            otpRepo.save(token);
            if (mongoAuthStore != null) {
                mongoAuthStore.recordOtpVerificationOutcome(token.getId(), purpose, token.getAttempts(), now);
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "This verification code has expired. Please request a new code.");
        }
        if (token.getAttempts() >= token.getMaxAttempts()) {
            Instant now = Instant.now();
            token.setUsedAt(now);
            otpRepo.save(token);
            if (mongoAuthStore != null) {
                mongoAuthStore.recordOtpVerificationOutcome(token.getId(), purpose, token.getAttempts(), now);
            }
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Please request a new code.");
        }

        String candidateHash = sha256Hex(token.getSalt() + ":" + code);
        if (!constantTimeEquals(candidateHash, token.getOtpHash())) {
            token.setAttempts(token.getAttempts() + 1);
            Instant consumed = null;
            if (token.getAttempts() >= token.getMaxAttempts()) {
                consumed = Instant.now();
                token.setUsedAt(consumed);
            }
            otpRepo.save(token);
            if (mongoAuthStore != null) {
                mongoAuthStore.recordOtpVerificationOutcome(token.getId(), purpose, token.getAttempts(), consumed);
            }
            int left = Math.max(0, token.getMaxAttempts() - token.getAttempts());
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    left > 0 ? "Incorrect verification code. " + left + " attempt(s) remaining."
                            : "Incorrect verification code. Maximum attempts reached; please request a new code.");
        }

        Instant consumed = Instant.now();
        token.setUsedAt(consumed);
        otpRepo.save(token);
        if (mongoAuthStore != null) {
            mongoAuthStore.recordOtpVerificationOutcome(token.getId(), purpose, token.getAttempts(), consumed);
        }
    }

    public void validatePasswordStrength(String password, String confirmPassword) {
        if (password == null || password.length() < 8) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters long.");
        }
        if (password.length() > 128) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at most 128 characters long.");
        }
        if (!password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*") || !password.matches(".*\\d.*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Password must include at least one uppercase letter, one lowercase letter, and one number.");
        }
        if (confirmPassword != null && !password.equals(confirmPassword)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match.");
        }
    }

    private String normalizePurpose(String raw) {
        if (raw == null) return "SIGNUP_VERIFY";
        String up = raw.trim().toUpperCase();
        if ("PASSWORD_RESET".equals(up) || "LOGIN_OTP".equals(up)) return up;
        return "SIGNUP_VERIFY";
    }

    private String normalizeEmail(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase();
    }

    private boolean isValidEmail(String email) {
        return !email.isBlank() && email.length() <= 200 && EMAIL_PATTERN.matcher(email).matches();
    }

    private String randomUrlSafeToken(int numBytes) {
        byte[] bytes = new byte[numBytes];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private String enc(String val) {
        return URLEncoder.encode(val == null ? "" : val, StandardCharsets.UTF_8);
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
