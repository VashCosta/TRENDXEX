package com.trendvex.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "trendvex")
public class TrendvexProperties {

    private String youtubeApiKey = "";
    private String instagramAccessToken = "";
    private String instagramBusinessAccountId = "";
    private String xBearerToken = "";
    private String xRetrievalMode = "PUBLIC_METADATA_ONLY";
    private boolean xApiEnabled = true;
    private String xApiAccessMode = "UNKNOWN";
    private boolean xApiAllowBillableReads = false;
    private double xApiMonthlyBudgetUsd = 0.0;
    private String xApiKey = "";
    private String xApiSecret = "";
    private String aiProvider = "gemini";
    private String xaiApiKey = "";
    private String xaiModel = "grok-4.7";
    private String xaiBaseUrl = "https://api.grok.com/v1/responses";
    private String groqModel = "openai/gpt-oss-120b";
    private boolean grokEnabled = false;
    private boolean grokAllowBillableApi = false;
    private int xaiTimeoutSeconds = 20;
    private int xaiMaxRetries = 2;
    private double xaiMaxBudgetUsd = 0.25;
    private boolean xaiEnableWebSearch = false;
    private boolean xaiEnableXSearch = false;
    private String openaiApiKey = "";
    private String geminiApiKey = "";
    private boolean geminiEnabled = true;
    private boolean geminiFreeOnly = true;
    private boolean geminiUseSearchGrounding = false;
    private String geminiModel = "gemini-2.5-flash";

    // Auth, Google OAuth, Email & Enquiry settings
    private String googleClientId = "";
    private String googleClientSecret = "";
    private String googleOauthRedirectUri = "http://localhost:3000/api/auth/google/callback";
    private boolean emailDeliveryEnabled = true;
    private String emailProvider = "APPS_SCRIPT";
    private String googleAppsScriptMailUrl = "";
    private String googleAppsScriptRelaySecret = "";
    private boolean emailSendEnquiryAck = false;
    private String emailProviderApiKey = "";
    private String emailFromAddress = "";
    private String enquiryReceiverEmail = "vashcosta1@gmail.com";
    private String resendWebhookSecret = "";
    private String adminEmails = "vashcosta1@gmail.com";
    private boolean outboxWorkerEnabled = true;
    private String appBaseUrl = "http://localhost:3000";
    private boolean sessionCookieSecure = false;
    private boolean socialAuthEnabled = false;
    private boolean authRequireEmailOtp = true;
    private int authOtpExpiryMinutes = 5;
    private int authOtpResendCooldownSeconds = 60;
    private int authOtpMaxAttempts = 5;

    public String getYoutubeApiKey() {
        return youtubeApiKey == null ? "" : youtubeApiKey.trim();
    }

    public void setYoutubeApiKey(String youtubeApiKey) {
        this.youtubeApiKey = youtubeApiKey;
    }

    public String getInstagramAccessToken() {
        return instagramAccessToken == null ? "" : instagramAccessToken.trim();
    }

    public void setInstagramAccessToken(String instagramAccessToken) {
        this.instagramAccessToken = instagramAccessToken;
    }

    public String getInstagramBusinessAccountId() {
        return instagramBusinessAccountId == null ? "" : instagramBusinessAccountId.trim();
    }

    public void setInstagramBusinessAccountId(String instagramBusinessAccountId) {
        this.instagramBusinessAccountId = instagramBusinessAccountId;
    }

    public String getXBearerToken() {
        return xBearerToken == null ? "" : xBearerToken.trim();
    }

    public void setXBearerToken(String xBearerToken) {
        this.xBearerToken = xBearerToken;
    }

    public String getXRetrievalMode() {
        return (xRetrievalMode == null || xRetrievalMode.isBlank())
                ? "PUBLIC_METADATA_ONLY"
                : xRetrievalMode.trim().toUpperCase();
    }

    public void setXRetrievalMode(String xRetrievalMode) {
        this.xRetrievalMode = xRetrievalMode;
    }

    public String getXApiKey() {
        return xApiKey == null ? "" : xApiKey.trim();
    }

    public void setXApiKey(String xApiKey) {
        this.xApiKey = xApiKey;
    }

    public String getXApiSecret() {
        return xApiSecret == null ? "" : xApiSecret.trim();
    }

    public void setXApiSecret(String xApiSecret) {
        this.xApiSecret = xApiSecret;
    }

    public String getAiProvider() {
        return aiProvider == null ? "local" : aiProvider.trim().toLowerCase();
    }

    public void setAiProvider(String aiProvider) {
        this.aiProvider = aiProvider;
    }

    public String getOpenaiApiKey() {
        return openaiApiKey == null ? "" : openaiApiKey.trim();
    }

    public void setOpenaiApiKey(String openaiApiKey) {
        this.openaiApiKey = openaiApiKey;
    }

    public String getGeminiApiKey() {
        return geminiApiKey == null ? "" : geminiApiKey.trim();
    }

    public void setGeminiApiKey(String geminiApiKey) {
        this.geminiApiKey = geminiApiKey;
    }

    public boolean isXApiEnabled() { return xApiEnabled; }
    public void setXApiEnabled(boolean xApiEnabled) { this.xApiEnabled = xApiEnabled; }

    public String getXApiAccessMode() {
        return xApiAccessMode == null || xApiAccessMode.isBlank() ? "UNKNOWN" : xApiAccessMode.trim().toUpperCase();
    }
    public void setXApiAccessMode(String xApiAccessMode) { this.xApiAccessMode = xApiAccessMode; }

    public boolean isXApiAllowBillableReads() { return xApiAllowBillableReads; }
    public void setXApiAllowBillableReads(boolean xApiAllowBillableReads) { this.xApiAllowBillableReads = xApiAllowBillableReads; }

    public double getXApiMonthlyBudgetUsd() { return Math.max(0.0, xApiMonthlyBudgetUsd); }
    public void setXApiMonthlyBudgetUsd(double xApiMonthlyBudgetUsd) { this.xApiMonthlyBudgetUsd = xApiMonthlyBudgetUsd; }

    public boolean isGrokEnabled() { return grokEnabled; }
    public void setGrokEnabled(boolean grokEnabled) { this.grokEnabled = grokEnabled; }

    public boolean isGrokAllowBillableApi() { return grokAllowBillableApi; }
    public void setGrokAllowBillableApi(boolean grokAllowBillableApi) { this.grokAllowBillableApi = grokAllowBillableApi; }

    public boolean isGeminiEnabled() { return geminiEnabled; }
    public void setGeminiEnabled(boolean geminiEnabled) { this.geminiEnabled = geminiEnabled; }

    public boolean isGeminiFreeOnly() { return geminiFreeOnly; }
    public void setGeminiFreeOnly(boolean geminiFreeOnly) { this.geminiFreeOnly = geminiFreeOnly; }

    public boolean isGeminiUseSearchGrounding() { return geminiUseSearchGrounding; }
    public void setGeminiUseSearchGrounding(boolean geminiUseSearchGrounding) { this.geminiUseSearchGrounding = geminiUseSearchGrounding; }

    public String getGeminiModel() {
        return geminiModel == null || geminiModel.isBlank() ? "gemini-2.5-flash" : geminiModel.trim();
    }
    public void setGeminiModel(String geminiModel) { this.geminiModel = geminiModel; }

    public String getXaiApiKey() {
        return xaiApiKey == null ? "" : xaiApiKey.trim();
    }

    public void setXaiApiKey(String xaiApiKey) {
        this.xaiApiKey = xaiApiKey;
    }

    public String getXaiModel() {
        return xaiModel == null || xaiModel.isBlank() ? "grok-4.7" : xaiModel.trim();
    }

    public void setXaiModel(String xaiModel) {
        this.xaiModel = xaiModel;
    }

    public String getXaiBaseUrl() {
        return xaiBaseUrl == null || xaiBaseUrl.isBlank() ? "https://api.grok.com/v1/responses" : xaiBaseUrl.trim();
    }

    public void setXaiBaseUrl(String xaiBaseUrl) {
        this.xaiBaseUrl = xaiBaseUrl;
    }

    public String getGroqModel() {
        return groqModel == null || groqModel.isBlank() ? "openai/gpt-oss-120b" : groqModel.trim();
    }

    public void setGroqModel(String groqModel) {
        this.groqModel = groqModel;
    }

    public int getXaiTimeoutSeconds() {
        return xaiTimeoutSeconds <= 0 ? 20 : Math.min(xaiTimeoutSeconds, 60);
    }

    public void setXaiTimeoutSeconds(int xaiTimeoutSeconds) {
        this.xaiTimeoutSeconds = xaiTimeoutSeconds;
    }

    public int getXaiMaxRetries() {
        return Math.max(0, Math.min(xaiMaxRetries, 4));
    }

    public void setXaiMaxRetries(int xaiMaxRetries) {
        this.xaiMaxRetries = xaiMaxRetries;
    }

    public double getXaiMaxBudgetUsd() {
        return xaiMaxBudgetUsd <= 0 ? 0.25 : xaiMaxBudgetUsd;
    }

    public void setXaiMaxBudgetUsd(double xaiMaxBudgetUsd) {
        this.xaiMaxBudgetUsd = xaiMaxBudgetUsd;
    }

    public boolean isXaiEnableWebSearch() {
        return xaiEnableWebSearch;
    }

    public void setXaiEnableWebSearch(boolean xaiEnableWebSearch) {
        this.xaiEnableWebSearch = xaiEnableWebSearch;
    }

    public boolean isXaiEnableXSearch() {
        return xaiEnableXSearch;
    }

    public void setXaiEnableXSearch(boolean xaiEnableXSearch) {
        this.xaiEnableXSearch = xaiEnableXSearch;
    }

    public String getGoogleClientId() {
        return googleClientId == null ? "" : googleClientId.trim();
    }

    public void setGoogleClientId(String googleClientId) {
        this.googleClientId = googleClientId;
    }

    public String getGoogleClientSecret() {
        return googleClientSecret == null ? "" : googleClientSecret.trim();
    }

    public void setGoogleClientSecret(String googleClientSecret) {
        this.googleClientSecret = googleClientSecret;
    }

    public String getGoogleOauthRedirectUri() {
        return (googleOauthRedirectUri == null || googleOauthRedirectUri.isBlank())
                ? "http://localhost:3000/api/auth/google/callback"
                : googleOauthRedirectUri.trim();
    }

    public void setGoogleOauthRedirectUri(String googleOauthRedirectUri) {
        this.googleOauthRedirectUri = googleOauthRedirectUri;
    }

    public boolean isEmailDeliveryEnabled() {
        return emailDeliveryEnabled;
    }

    public void setEmailDeliveryEnabled(boolean emailDeliveryEnabled) {
        this.emailDeliveryEnabled = emailDeliveryEnabled;
    }

    public String getEmailProvider() {
        return (emailProvider == null || emailProvider.isBlank())
                ? "APPS_SCRIPT"
                : emailProvider.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public void setEmailProvider(String emailProvider) {
        this.emailProvider = emailProvider;
    }

    public String getGoogleAppsScriptMailUrl() {
        return googleAppsScriptMailUrl == null ? "" : googleAppsScriptMailUrl.trim();
    }

    public void setGoogleAppsScriptMailUrl(String googleAppsScriptMailUrl) {
        this.googleAppsScriptMailUrl = googleAppsScriptMailUrl;
    }

    public String getGoogleAppsScriptRelaySecret() {
        return googleAppsScriptRelaySecret == null ? "" : googleAppsScriptRelaySecret.trim();
    }

    public void setGoogleAppsScriptRelaySecret(String googleAppsScriptRelaySecret) {
        this.googleAppsScriptRelaySecret = googleAppsScriptRelaySecret;
    }

    public boolean isEmailSendEnquiryAck() {
        return emailSendEnquiryAck;
    }

    public void setEmailSendEnquiryAck(boolean emailSendEnquiryAck) {
        this.emailSendEnquiryAck = emailSendEnquiryAck;
    }

    public String getEmailProviderApiKey() {
        return emailProviderApiKey == null ? "" : emailProviderApiKey.trim();
    }

    public void setEmailProviderApiKey(String emailProviderApiKey) {
        this.emailProviderApiKey = emailProviderApiKey;
    }

    public String getEmailFromAddress() {
        return emailFromAddress == null ? "" : emailFromAddress.trim();
    }

    public void setEmailFromAddress(String emailFromAddress) {
        this.emailFromAddress = emailFromAddress;
    }

    public String getEnquiryReceiverEmail() {
        return (enquiryReceiverEmail == null || enquiryReceiverEmail.isBlank())
                ? "vashcosta1@gmail.com"
                : enquiryReceiverEmail.trim();
    }

    public void setEnquiryReceiverEmail(String enquiryReceiverEmail) {
        this.enquiryReceiverEmail = enquiryReceiverEmail;
    }

    public String getResendWebhookSecret() {
        return resendWebhookSecret == null ? "" : resendWebhookSecret.trim();
    }

    public void setResendWebhookSecret(String resendWebhookSecret) {
        this.resendWebhookSecret = resendWebhookSecret;
    }

    public String getAdminEmails() {
        return (adminEmails == null || adminEmails.isBlank()) ? "vashcosta1@gmail.com" : adminEmails.trim();
    }

    public void setAdminEmails(String adminEmails) {
        this.adminEmails = adminEmails;
    }

    public boolean isAdminEmail(String email) {
        if (email == null || email.isBlank()) return false;
        String norm = email.trim().toLowerCase(java.util.Locale.ROOT);
        for (String entry : getAdminEmails().split(",")) {
            if (norm.equals(entry.trim().toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public boolean isOutboxWorkerEnabled() {
        return outboxWorkerEnabled;
    }

    public void setOutboxWorkerEnabled(boolean outboxWorkerEnabled) {
        this.outboxWorkerEnabled = outboxWorkerEnabled;
    }

    public String getAppBaseUrl() {
        return (appBaseUrl == null || appBaseUrl.isBlank())
                ? "http://localhost:3000"
                : appBaseUrl.trim().replaceAll("/+$", "");
    }

    public void setAppBaseUrl(String appBaseUrl) {
        this.appBaseUrl = appBaseUrl;
    }

    public boolean isSessionCookieSecure() {
        return sessionCookieSecure;
    }

    public void setSessionCookieSecure(boolean sessionCookieSecure) {
        this.sessionCookieSecure = sessionCookieSecure;
    }

    public boolean isSocialAuthEnabled() {
        return socialAuthEnabled;
    }

    public void setSocialAuthEnabled(boolean socialAuthEnabled) {
        this.socialAuthEnabled = socialAuthEnabled;
    }

    public boolean isAuthRequireEmailOtp() {
        return authRequireEmailOtp;
    }

    public void setAuthRequireEmailOtp(boolean authRequireEmailOtp) {
        this.authRequireEmailOtp = authRequireEmailOtp;
    }

    public int getAuthOtpExpiryMinutes() {
        return authOtpExpiryMinutes <= 0 ? 5 : Math.min(authOtpExpiryMinutes, 30);
    }

    public void setAuthOtpExpiryMinutes(int authOtpExpiryMinutes) {
        this.authOtpExpiryMinutes = authOtpExpiryMinutes;
    }

    public int getAuthOtpResendCooldownSeconds() {
        return authOtpResendCooldownSeconds <= 0 ? 60 : Math.min(authOtpResendCooldownSeconds, 600);
    }

    public void setAuthOtpResendCooldownSeconds(int authOtpResendCooldownSeconds) {
        this.authOtpResendCooldownSeconds = authOtpResendCooldownSeconds;
    }

    public int getAuthOtpMaxAttempts() {
        return authOtpMaxAttempts <= 0 ? 5 : Math.min(authOtpMaxAttempts, 10);
    }

    public void setAuthOtpMaxAttempts(int authOtpMaxAttempts) {
        this.authOtpMaxAttempts = authOtpMaxAttempts;
    }
}
