package com.trendvex.backend.controller;

import com.trendvex.backend.dto.IntelligenceReportResponse;
import com.trendvex.backend.dto.RecommendationResponse;
import com.trendvex.backend.service.IntelligenceReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/intelligence")
public class IntelligenceController {

    private final IntelligenceReportService reportService;

    public IntelligenceController(IntelligenceReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/run")
    public IntelligenceReportResponse runAnalysis(
            @RequestParam(name = "platform", defaultValue = "ALL") String platform
    ) {
        return reportService.runIntelligenceAnalysis(platform);
    }

    @GetMapping("/reports/latest")
    public IntelligenceReportResponse getLatestReport() {
        return reportService.getLatestReport();
    }

    @GetMapping("/reports/{runId}")
    public IntelligenceReportResponse getReportByRunId(@PathVariable("runId") String runId) {
        return reportService.getReportByRunId(runId);
    }

    @GetMapping("/operations")
    public Map<String, Object> getOperations() {
        return reportService.getOperationalTelemetry();
    }

    @PostMapping("/recommendations/{id}/decision")
    public RecommendationResponse decideRecommendation(
            @PathVariable("id") String id,
            @RequestBody Map<String, Object> payload
    ) {
        String decision = payload != null && payload.get("decision") != null ? String.valueOf(payload.get("decision")) : "";
        String notes = payload != null && payload.get("notes") != null ? String.valueOf(payload.get("notes")) : null;
        return reportService.updateRecommendationDecision(id, decision, notes);
    }
}
