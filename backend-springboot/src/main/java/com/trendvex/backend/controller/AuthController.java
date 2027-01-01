package com.trendvex.backend.controller;

import com.trendvex.backend.config.SessionAuthFilter;
import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TrendvexProperties properties;

    public AuthController(AuthService authService, TrendvexProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return authService.getPublicConfig();
    }

    @GetMapping("/email-health")
    public Map<String, Object> emailHealth() {
        var s = authService.checkEmailProviderHealth();
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("provider", s.provider());
        out.put("configured", s.configured());
        out.put("api_key_configured", s.configured());
        out.put("api_key_valid", s.healthy());
        out.put("sender_configured", s.configured());
        out.put("sender_domain_verified", s.ready());
        out.put("healthy", s.healthy());
        out.put("ready", s.ready());
        out.put("remaining_daily_quota", s.remainingDailyQuota());
        out.put("status", s.status());
        out.put("detail", s.detail());
        return out;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        AppUser user = currentUser(authentication);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("authenticated", false, "detail", "Not authenticated."));
        }
        return ResponseEntity.ok(Map.of("authenticated", true, "user", authService.toUserDto(user)));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @RequestBody Map<String, Object> body,
            HttpServletRequest req,
            HttpServletResponse res
    ) {
        String fullName = str(body.get("full_name"));
        String email = str(body.get("email"));
        String password = body.get("password") != null ? String.valueOf(body.get("password")) : "";
        String confirm = body.get("confirm_password") != null ? String.valueOf(body.get("confirm_password")) : "";
        boolean terms = Boolean.TRUE.equals(body.get("accept_terms"));
        Map<String, Object> result = authService.registerWithEmail(
                fullName, email, password, confirm, terms, req.getRemoteAddr(), req.getHeader("User-Agent"), res);
        Object code = result.get("code");
        boolean pending = "EMAIL_DOMAIN_NOT_VERIFIED".equals(code) || "PENDING_EMAIL_CONFIG".equals(code);
        return ResponseEntity.status(pending ? HttpStatus.ACCEPTED : HttpStatus.OK).body(result);
    }

    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(@RequestBody Map<String, Object> body, HttpServletRequest req,
            HttpServletResponse res) {
        return authService.verifySignupOtp(
                str(body.get("email")),
                str(body.get("otp")),
                req.getHeader("User-Agent"),
                res);
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<Map<String, Object>> resendOtp(@RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        Map<String, Object> result = authService.resendOtp(str(body.get("email")), str(body.get("purpose")),
                req.getRemoteAddr());
        Object code = result.get("code");
        boolean pending = "EMAIL_DOMAIN_NOT_VERIFIED".equals(code) || "PENDING_EMAIL_CONFIG".equals(code);
        return ResponseEntity.status(pending ? HttpStatus.ACCEPTED : HttpStatus.OK).body(result);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body, HttpServletRequest req,
            HttpServletResponse res) {
        String password = body.get("password") != null ? String.valueOf(body.get("password")) : "";
        boolean rememberMe = body.get("remember_me") == null || Boolean.TRUE.equals(body.get("remember_me"));
        return authService.loginWithPassword(str(body.get("email")), password, rememberMe, req.getHeader("User-Agent"),
                res);
    }

    @PostMapping("/login-otp/request")
    public ResponseEntity<Map<String, Object>> requestLoginOtp(@RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        Map<String, Object> result = authService.requestLoginOtp(str(body.get("email")), req.getRemoteAddr());
        Object code = result.get("code");
        boolean pending = "EMAIL_DOMAIN_NOT_VERIFIED".equals(code) || "PENDING_EMAIL_CONFIG".equals(code);
        return ResponseEntity.status(pending ? HttpStatus.ACCEPTED : HttpStatus.OK).body(result);
    }

    @PostMapping("/login-otp/verify")
    public Map<String, Object> verifyLoginOtp(@RequestBody Map<String, Object> body, HttpServletRequest req,
            HttpServletResponse res) {
        boolean rememberMe = body.get("remember_me") == null || Boolean.TRUE.equals(body.get("remember_me"));
        return authService.verifyLoginOtp(str(body.get("email")), str(body.get("otp")), rememberMe,
                req.getHeader("User-Agent"), res);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@RequestBody Map<String, Object> body,
            HttpServletRequest req) {
        Map<String, Object> result = authService.requestPasswordReset(str(body.get("email")), req.getRemoteAddr());
        Object code = result.get("code");
        boolean pending = "EMAIL_DOMAIN_NOT_VERIFIED".equals(code) || "PENDING_EMAIL_CONFIG".equals(code);
        return ResponseEntity.status(pending ? HttpStatus.ACCEPTED : HttpStatus.OK).body(result);
    }

    @PostMapping("/reset-password")
    public Map<String, Object> resetPassword(@RequestBody Map<String, Object> body) {
        String newPwd = body.get("new_password") != null ? String.valueOf(body.get("new_password")) : "";
        String confirm = body.get("confirm_password") != null ? String.valueOf(body.get("confirm_password")) : "";
        return authService.resetPassword(str(body.get("email")), str(body.get("otp")), newPwd, confirm);
    }

    @PostMapping("/change-password")
    public Map<String, Object> changePassword(
            Authentication authentication,
            @RequestBody Map<String, Object> body,
            HttpServletRequest req,
            HttpServletResponse res) {
        AppUser user = requireUser(authentication);
        String current = body.get("current_password") != null ? String.valueOf(body.get("current_password")) : "";
        String newPwd = body.get("new_password") != null ? String.valueOf(body.get("new_password")) : "";
        String confirm = body.get("confirm_password") != null ? String.valueOf(body.get("confirm_password")) : "";
        return authService.changePassword(user, current, newPwd, confirm, res, req.getHeader("User-Agent"));
    }

    @PostMapping("/delete-account-request")
    public Map<String, Object> deleteAccountRequest(Authentication authentication, HttpServletResponse res) {
        AppUser user = requireUser(authentication);
        return authService.requestAccountDeletion(user, res);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpServletRequest req, HttpServletResponse res) {
        authService.logout(SessionAuthFilter.extractToken(req), res);
        return Map.of("success", true, "message", "Signed out successfully.");
    }

    @GetMapping("/google/start")
    public void googleStart(HttpServletResponse res) throws IOException {
        try {
            String url = authService.buildGoogleAuthorizationUrl(res);
            res.sendRedirect(url);
        } catch (ApiException ex) {
            String msg = URLEncoder.encode(ex.getMessage(), StandardCharsets.UTF_8);
            res.sendRedirect(properties.getAppBaseUrl() + "/?auth_error=" + msg);
        }
    }

    @GetMapping("/google/callback")
    public void googleCallback(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "state", required = false) String state,
            @RequestParam(name = "error", required = false) String error,
            HttpServletRequest req,
            HttpServletResponse res) throws IOException {
        String stateCookie = null;
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (AuthService.OAUTH_STATE_COOKIE.equals(c.getName())) {
                    stateCookie = c.getValue();
                    break;
                }
            }
        }
        try {
            authService.handleGoogleCallback(code, state, stateCookie, error, req.getHeader("User-Agent"), res);
            res.sendRedirect(properties.getAppBaseUrl() + "/dashboard");
        } catch (ApiException ex) {
            String msg = URLEncoder.encode(ex.getMessage(), StandardCharsets.UTF_8);
            res.sendRedirect(properties.getAppBaseUrl() + "/?auth_error=" + msg);
        }
    }

    public static AppUser currentUser(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AppUser user) {
            return user;
        }
        return null;
    }

    public static AppUser requireUser(Authentication authentication) {
        AppUser u = currentUser(authentication);
        if (u == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Please sign in to access this feature.");
        }
        return u;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
