package com.trendvex.backend.controller;

import com.trendvex.backend.model.ManualResearchImport;
import com.trendvex.backend.model.XCompetitor;
import com.trendvex.backend.service.XIntelligencePlatformService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/x/intel")
public class XIntelligenceController {

    private final XIntelligencePlatformService intelService;

    public XIntelligenceController(XIntelligencePlatformService intelService) {
        this.intelService = intelService;
    }

    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        return intelService.buildOverview();
    }

    @GetMapping("/providers")
    public Map<String, Object> getProviders() {
        return intelService.getProviderStatus();
    }

    @PostMapping("/import/json")
    @SuppressWarnings("unchecked")
    public Map<String, Object> importJson(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> posts = body.get("posts") instanceof List<?> l
                ? (List<Map<String, Object>>) l
                : List.of();
        boolean asComp = Boolean.TRUE.equals(body.get("competitor"));
        return intelService.importJsonPosts(posts, asComp);
    }

    @PostMapping("/import/csv")
    public Map<String, Object> importCsv(@RequestBody Map<String, Object> body) {
        String csv = body.get("csv") != null ? String.valueOf(body.get("csv")) : "";
        boolean asComp = Boolean.TRUE.equals(body.get("competitor"));
        return intelService.importCsvPosts(csv, asComp);
    }

    @PostMapping("/import/grok-research")
    @SuppressWarnings("unchecked")
    public ManualResearchImport importGrokResearch(@RequestBody Map<String, Object> body) {
        String topic = body.get("topic") != null ? String.valueOf(body.get("topic")) : "X Topic Research";
        String summary = body.get("summary") != null ? String.valueOf(body.get("summary")) : "";
        String sourceLabel = body.get("source_label") != null ? String.valueOf(body.get("source_label")) : "GROK_MANUAL_IMPORT";
        List<String> urls = body.get("source_urls") instanceof List<?> l
                ? l.stream().map(String::valueOf).toList()
                : List.of();
        return intelService.importManualGrokResearch(topic, summary, urls, sourceLabel);
    }

    @GetMapping("/competitors")
    public List<Map<String, Object>> listCompetitors() {
        return intelService.listCompetitorComparisons();
    }

    @PostMapping("/competitors")
    public XCompetitor addCompetitor(@RequestBody Map<String, Object> body) {
        String handle = body.get("handle") != null ? String.valueOf(body.get("handle")) : "";
        String display = body.get("display_name") != null ? String.valueOf(body.get("display_name")) : "";
        String notes = body.get("notes") != null ? String.valueOf(body.get("notes")) : "";
        return intelService.addCompetitor(handle, display, notes);
    }

    @DeleteMapping("/competitors/{handle}")
    public Map<String, Object> deleteCompetitor(@PathVariable("handle") String handle) {
        intelService.deleteCompetitor(handle);
        return Map.of("deleted", handle);
    }

    @PostMapping("/advisor")
    public Map<String, Object> askAdvisor(@RequestBody Map<String, Object> body) {
        String q = body.get("question") != null ? String.valueOf(body.get("question")) : "Summarize my latest X posts.";
        return intelService.askGrowthAdvisor(q);
    }

    @PostMapping("/strategy")
    public Map<String, Object> generateStrategy(@RequestBody(required = false) Map<String, Object> body) {
        String niche = body != null && body.get("niche") != null ? String.valueOf(body.get("niche")) : "";
        return intelService.generateContentStrategy(niche);
    }

    @GetMapping("/export/csv")
    public ResponseEntity<String> exportCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"trendvex-x-intelligence.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(intelService.exportCsv());
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"trendvex-x-intelligence.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(intelService.exportPdf());
    }
}
