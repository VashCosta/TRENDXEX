package com.trendvex.backend.provider;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.service.GrokClientService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Optional Grok AI Provider adapter.
 * Strictly guarded by GROK_ENABLED=false and GROK_ALLOW_BILLABLE_API=false defaults.
 * Never disables the X dashboard when off or unavailable.
 */
@Service
public class GrokAiProvider {

    private final TrendvexProperties properties;
    private final GrokClientService grokClientService;

    public GrokAiProvider(TrendvexProperties properties, GrokClientService grokClientService) {
        this.properties = properties;
        this.grokClientService = grokClientService;
    }

    public boolean isBillableAllowed() {
        return properties.isGrokEnabled() && properties.isGrokAllowBillableApi();
    }

    public Map<String, Object> getStatus() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("provider", "GROK");
        out.put("enabled", properties.isGrokEnabled());
        out.put("allow_billable_api", properties.isGrokAllowBillableApi());
        out.put("key_type", grokClientService.detectKeyType());
        out.put("model", properties.getXaiModel());
        out.put("manual_import_supported", true);
        out.put("status", isBillableAllowed() ? "AUTHORIZED" : "DISABLED_FREE_ONLY");
        out.put("note", isBillableAllowed()
                ? "Grok API authorized for optional advanced research."
                : "Grok API is disabled by default (GROK_ENABLED=false). Use Gemini Free-Tier or import Grok research manually.");
        return out;
    }

    public GrokClientService.GrokReasoningResult researchOptional(String systemPrompt, String userPrompt) {
        if (!isBillableAllowed()) {
            return new GrokClientService.GrokReasoningResult(
                    false, "GROK_DISABLED", properties.getXaiModel(), "DISABLED_FREE_ONLY",
                    "Grok API is disabled in strict free-only mode. Falling back gracefully to Gemini / local intelligence.",
                    false, 0, 0, 0.0, 0L, null
            );
        }
        return grokClientService.reasonWithEvidence(systemPrompt, userPrompt, Map.of(), false, false, 0.10);
    }
}
