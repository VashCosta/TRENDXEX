package com.trendvex.backend.controller;

import com.trendvex.backend.dto.AnalysisJobRequest;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.service.AnalysisJobService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/analysis/jobs")
public class AnalysisJobController {

    private final AnalysisJobService jobService;

    public AnalysisJobController(AnalysisJobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> submitJob(
            @Valid @RequestBody AnalysisJobRequest request,
            HttpServletRequest httpRequest,
            Authentication authentication
    ) {
        AppUser user = AuthController.requireUser(authentication);
        String clientKey = user.getId() + ":" + httpRequest.getRemoteAddr();
        Map<String, Object> created = jobService.submitJob(request.getSocialUrl(), clientKey, user.getId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(created);
    }

    @GetMapping("/{analysisId}")
    public Map<String, Object> getJobStatus(
            @PathVariable("analysisId") String analysisId,
            @RequestHeader(name = "X-Job-Token", required = false) String headerToken,
            @RequestParam(name = "token", required = false) String queryToken,
            Authentication authentication
    ) {
        AppUser user = AuthController.requireUser(authentication);
        String token = (headerToken != null && !headerToken.isBlank()) ? headerToken : queryToken;
        return jobService.getJobStatus(analysisId, token, user.getId());
    }

    @GetMapping(path = "/{analysisId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamJob(
            @PathVariable("analysisId") String analysisId,
            @RequestHeader(name = "X-Job-Token", required = false) String headerToken,
            @RequestParam(name = "token", required = false) String queryToken,
            Authentication authentication
    ) {
        AppUser user = AuthController.requireUser(authentication);
        String token = (headerToken != null && !headerToken.isBlank()) ? headerToken : queryToken;
        return jobService.streamJob(analysisId, token, user.getId());
    }
}
