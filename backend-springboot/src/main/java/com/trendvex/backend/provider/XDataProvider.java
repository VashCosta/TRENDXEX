package com.trendvex.backend.provider;

import com.trendvex.backend.dto.ProviderFetchResult;

/**
 * Interchangeable X data retrieval contract.
 * Default implementation: PublicMetadataProvider (zero-cost, no paid X API v2 calls).
 * Future upgrade path: PaidXApiProvider (enabled via X_RETRIEVAL_MODE=PAID_X_API).
 */
public interface XDataProvider {

    String modeName();

    boolean isAvailable();

    ProviderFetchResult fetchPost(String postId, String canonicalUrl);

    ProviderFetchResult fetchProfile(String username);
}
