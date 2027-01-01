package com.trendvex.backend.provider;

import com.trendvex.backend.dto.ProviderFetchResult;
import org.springframework.stereotype.Component;

/**
 * Zero-cost default X provider using X's official public oEmbed endpoint ONLY.
 * NEVER invokes paid X API v2 endpoints or scrapes restricted X pages.
 * All numerical performance counters remain null (UNAVAILABLE).
 */
@Component
public class PublicMetadataProvider implements XDataProvider {

    public static final String MODE = "PUBLIC_METADATA_ONLY";

    private final XProvider xProvider;

    public PublicMetadataProvider(XProvider xProvider) {
        this.xProvider = xProvider;
    }

    @Override
    public String modeName() {
        return MODE;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public ProviderFetchResult fetchPost(String postId, String canonicalUrl) {
        return xProvider.fetchPostMetadataOnly(postId, canonicalUrl);
    }

    @Override
    public ProviderFetchResult fetchProfile(String username) {
        return xProvider.fetchProfileMetadataOnly(username);
    }
}
