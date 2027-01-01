package com.trendvex.backend.controller;

import com.trendvex.backend.service.GrokClientService;
import com.trendvex.backend.service.GrokToolExecutorService;
import com.trendvex.backend.service.ResearchIntelligenceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/grok")
public class GrokIntelligenceController {

    private final GrokClientService grokClient;
    private final ResearchIntelligenceService researchService;
    private final GrokToolExecutorService toolExecutor;

    public GrokIntelligenceController(
            GrokClientService grokClient,
            ResearchIntelligenceService researchService,
            GrokToolExecutorService toolExecutor
    ) {
        this.grokClient = grokClient;
        this.researchService = researchService;
        this.toolExecutor = toolExecutor;
    }

    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        return grokClient.getStatusSummary();
    }

    @PostMapping("/investigate")
    public Map<String, Object> investigate(@RequestBody(required = false) Map<String, Object> body) {
        String platform = body != null && body.get("platform") != null ? String.valueOf(body.get("platform")) : "ALL";
        boolean webSearch = body != null && Boolean.TRUE.equals(body.get("enableWebSearch"));
        boolean xSearch = body != null && Boolean.TRUE.equals(body.get("enableXSearch"));
        return researchService.investigate(platform, webSearch, xSearch);
    }

    @GetMapping("/research")
    public Map<String, Object> getResearch() {
        return researchService.getResearchOverview();
    }

    @PostMapping("/tools/execute")
    @SuppressWarnings("unchecked")
    public Map<String, Object> executeTool(@RequestBody Map<String, Object> body) {
        String name = body != null && body.get("tool") != null ? String.valueOf(body.get("tool")) : "";
        Map<String, Object> args = body != null && body.get("args") instanceof Map<?, ?> m
                ? (Map<String, Object>) m
                : Map.of();
        return toolExecutor.executeTool(name, args);
    }
}
