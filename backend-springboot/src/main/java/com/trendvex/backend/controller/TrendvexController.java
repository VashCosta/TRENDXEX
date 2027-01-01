package com.trendvex.backend.controller;

import com.trendvex.backend.dto.AnalyzeUrlRequest;
import com.trendvex.backend.dto.PlatformStatus;
import com.trendvex.backend.dto.UrlDetectionResult;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.service.AnalysisService;
import com.trendvex.backend.service.ReportService;
import com.trendvex.backend.service.UrlDetectorService;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@Validated
public class TrendvexController {

    private final AnalysisService analysisService;
    private final UrlDetectorService urlDetectorService;
    private final ReportService reportService;

    public TrendvexController(
            AnalysisService analysisService,
            UrlDetectorService urlDetectorService,
            ReportService reportService
    ) {
        this.analysisService = analysisService;
        this.urlDetectorService = urlDetectorService;
        this.reportService = reportService;
    }

    @GetMapping("/")
    public Map<String, Object> root() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("name", "TRENDVEX API");
        res.put("tagline", "Decode the Trend. Dominate the Feed.");
        res.put("runtime", "Spring Boot (Java 17)");
        res.put("health_check", "/api/health");
        return res;
    }

    @GetMapping("/api/health")
    public Map<String, Object> healthCheck() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "healthy");
        res.put("service", "TRENDVEX Backend API");
        res.put("version", "1.0.0");
        return res;
    }

    @GetMapping("/api/platforms")
    public List<PlatformStatus> getPlatforms() {
        return analysisService.getPlatformStatuses();
    }

    @PostMapping("/api/detect-url")
    public UrlDetectionResult detectUrl(@Valid @RequestBody AnalyzeUrlRequest payload) {
        return urlDetectorService.detectUrl(payload.getUrl());
    }

    @PostMapping("/api/analyze-url")
    public Map<String, Object> analyzeUrl(@Valid @RequestBody AnalyzeUrlRequest payload, Authentication authentication) {
        AppUser user = AuthController.requireUser(authentication);
        return analysisService.analyzeUrl(payload.getUrl(), user.getId());
    }

    @GetMapping("/api/analyses")
    public List<Map<String, Object>> listAnalyses(
            @RequestParam(name = "limit", defaultValue = "50") @Min(1) @Max(100) int limit,
            Authentication authentication
    ) {
        AppUser user = AuthController.requireUser(authentication);
        return analysisService.listAnalysesForUser(user.getId(), limit);
    }

    @GetMapping("/api/analyses/{analysisId}")
    public Map<String, Object> getAnalysis(@PathVariable("analysisId") String analysisId, Authentication authentication) {
        AppUser user = AuthController.requireUser(authentication);
        Map<String, Object> record = analysisService.getAnalysisByIdForUser(analysisId, user.getId());
        if (record == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Analysis record not found.");
        }
        return record;
    }

    @GetMapping("/api/analyses/{analysisId}/report")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable("analysisId") String analysisId,
            @RequestParam(name = "format", defaultValue = "csv") String format,
            Authentication authentication
    ) {
        AppUser user = AuthController.requireUser(authentication);
        if (!"csv".equals(format) && !"pdf".equals(format)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Format must be 'csv' or 'pdf'.");
        }

        Map<String, Object> record = analysisService.getAnalysisByIdForUser(analysisId, user.getId());
        if (record == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Analysis record not found.");
        }

        String contentId = record.get("content_id") != null ? String.valueOf(record.get("content_id")) : "report";
        String cleanTitle = contentId.replace("/", "_");
        String platform = String.valueOf(record.getOrDefault("platform", "report"));

        if ("csv".equals(format)) {
            byte[] csvBytes = reportService.generateCsv(record).getBytes(StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"trendvex_" + platform + "_" + cleanTitle + ".csv\"")
                    .body(csvBytes);
        } else {
            byte[] pdfBytes = reportService.generatePdf(record);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"trendvex_" + platform + "_" + cleanTitle + ".pdf\"")
                    .body(pdfBytes);
        }
    }

    @DeleteMapping("/api/analyses/{analysisId}")
    public Map<String, Object> deleteAnalysis(@PathVariable("analysisId") String analysisId, Authentication authentication) {
        AppUser user = AuthController.requireUser(authentication);
        boolean success = analysisService.deleteAnalysisForUser(analysisId, user.getId());
        if (!success) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Analysis record not found or already deleted.");
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("deleted_id", analysisId);
        return res;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Map.of("detail", ex.getMessage()));
    }
}
