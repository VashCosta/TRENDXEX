package com.trendvex.backend.controller;

import com.trendvex.backend.dto.EvidenceResponse;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.repository.EvidenceRepository;
import com.trendvex.backend.service.InsightValidationService;
import com.trendvex.backend.service.IntelligenceReportService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/evidence")
public class EvidenceController {

    private final EvidenceRepository evidenceRepository;
    private final IntelligenceReportService reportService;
    private final InsightValidationService validationService;

    public EvidenceController(
            EvidenceRepository evidenceRepository,
            IntelligenceReportService reportService,
            InsightValidationService validationService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.reportService = reportService;
        this.validationService = validationService;
    }

    @GetMapping
    public List<EvidenceResponse> listEvidence(@RequestParam(name = "runId", required = false) String runId) {
        List<EvidenceRecord> records = (runId != null && !runId.isBlank())
                ? evidenceRepository.findByAnalysisRunIdOrderByEvidenceCodeAsc(runId)
                : evidenceRepository.findTop100ByOrderByRetrievedAtDesc();
        return records.stream().map(reportService::toEvidenceResponse).toList();
    }

    @GetMapping("/{evidenceCode}")
    public EvidenceResponse getByCode(@PathVariable("evidenceCode") String evidenceCode) {
        EvidenceRecord ev = evidenceRepository.findFirstByEvidenceCodeOrderByRetrievedAtDesc(evidenceCode)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Evidence record not found: " + evidenceCode));
        return reportService.toEvidenceResponse(ev);
    }

    @PostMapping("/validate-claim")
    public Map<String, Object> validateClaim(@RequestBody Map<String, Object> body) {
        String statement = body != null && body.get("statement") != null ? String.valueOf(body.get("statement")) : "";
        List<String> evIds = body != null && body.get("evidence_ids") instanceof List<?> rawList
                ? rawList.stream().map(String::valueOf).toList()
                : List.of();
        String requestedStatus = body != null && body.get("requested_status") != null
                ? String.valueOf(body.get("requested_status"))
                : InsightValidationService.STATUS_OBSERVED_PATTERN;

        Map<String, EvidenceRecord> evMap = new LinkedHashMap<>();
        for (String id : evIds) {
            evidenceRepository.findFirstByEvidenceCodeOrderByRetrievedAtDesc(id)
                    .ifPresent(ev -> evMap.put(ev.getEvidenceCode(), ev));
        }

        var res = validationService.validateFinding(statement, evIds, evMap, requestedStatus, false, false);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("valid", res.valid());
        out.put("resolved_status", res.resolvedStatus());
        out.put("violations", res.violations());
        return out;
    }
}
