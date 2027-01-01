package com.trendvex.backend.provider;

import com.trendvex.backend.dto.ProviderFetchResult;
import org.springframework.stereotype.Component;

/**
 * Paid X API v2 provider (activated ONLY when X_RETRIEVAL_MODE=PAID_X_API).
 * Retains public_oembed strictly as a metadata fallback when API v2 access is unavailable.
 */
@Component
public class PaidXApiProvider implements XDataProvider {

    public static final String MODE = "PAID_X_API";

    private final XProvider xProvider;

    public PaidXApiProvider(XProvider xProvider) {
        this.xProvider = xProvider;
    }

    @Override
    public String modeName() {
        return MODE;
    }

    @Override
    public boolean isAvailable() {
        return xProvider.isConfigured();
    }

    @Override
    public ProviderFetchResult fetchPost(String postId, String canonicalUrl) {
        return xProvider.fetchPostManaged(postId, canonicalUrl, false);
    }

    @Override
    public ProviderFetchResult fetchProfile(String username) {
        return xProvider.fetchProfileManaged(username, false);
    }
}
