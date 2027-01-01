package com.trendvex.backend.controller;

import com.trendvex.backend.service.LLMService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/studio")
public class AiStudioController {

    private final LLMService llmService;

    public AiStudioController(LLMService llmService) {
        this.llmService = llmService;
    }

    @PostMapping("/generate-content")
    public Map<String, Object> generateContent(@RequestBody Map<String, Object> body) {
        Map<String, Object> draft = llmService.generateHumanContentDraft(body != null ? body : Map.of());
        return Map.of("success", true, "data", draft);
    }

    @PostMapping("/insights")
    public Map<String, Object> generateInsights(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = llmService.generateHumanInsightsBundle(body != null ? body : Map.of());
        if (result == null) {
            return Map.of("success", false, "fallback", true);
        }
        return Map.of("success", true, "data", result);
    }
}
