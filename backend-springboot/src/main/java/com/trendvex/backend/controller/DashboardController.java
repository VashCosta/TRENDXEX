package com.trendvex.backend.controller;

import com.trendvex.backend.dto.AnalyticsResponse;
import com.trendvex.backend.dto.DashboardResponse;
import com.trendvex.backend.dto.SocialAccountResponse;
import com.trendvex.backend.service.DashboardService;
import com.trendvex.backend.service.XAnalyticsEngineService;
import com.trendvex.backend.service.XDataService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboardService;
    private final XDataService xDataService;
    private final XAnalyticsEngineService xAnalyticsEngineService;

    public DashboardController(
            DashboardService dashboardService,
            XDataService xDataService,
            XAnalyticsEngineService xAnalyticsEngineService
    ) {
        this.dashboardService = dashboardService;
        this.xDataService = xDataService;
        this.xAnalyticsEngineService = xAnalyticsEngineService;
    }

    @GetMapping("/dashboard/overview")
    public DashboardResponse getOverview(
            @RequestParam(name = "platform", defaultValue = "all") String platform,
            @RequestParam(name = "dateRange", defaultValue = "all") String dateRange
    ) {
        return dashboardService.getOverview(platform, dateRange);
    }

    @GetMapping("/instagram/analytics")
    public AnalyticsResponse getInstagramAnalytics() {
        return dashboardService.getPlatformAnalytics("instagram");
    }

    @GetMapping("/youtube/analytics")
    public AnalyticsResponse getYouTubeAnalytics() {
        return dashboardService.getPlatformAnalytics("youtube");
    }

    @GetMapping("/x/analytics")
    public AnalyticsResponse getXAnalytics() {
        return dashboardService.getPlatformAnalytics("x");
    }

    @GetMapping("/x/status")
    public Map<String, Object> getXOperationalStatus() {
        return xDataService.getOperationalStatus();
    }

    @GetMapping("/x/dashboard")
    public Map<String, Object> getXFreeAccessDashboard(
            @RequestParam(name = "refresh", defaultValue = "false") boolean refresh
    ) {
        return xAnalyticsEngineService.buildDashboardFromStored(refresh);
    }

    @GetMapping("/x/export/csv")
    public ResponseEntity<String> exportXAnalyticsCsv() {
        Map<String, Object> dashboard = xAnalyticsEngineService.buildDashboardFromStored(false);
        String csv = xAnalyticsEngineService.exportCsv(dashboard);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"trendvex-x-analytics.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/content/performance")
    public List<Map<String, Object>> getContentPerformance(
            @RequestParam(name = "platform", defaultValue = "all") String platform,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "sortBy", defaultValue = "latest") String sortBy
    ) {
        return dashboardService.getContentPerformance(platform, search, sortBy);
    }

    @GetMapping("/integrations/status")
    public List<SocialAccountResponse> getIntegrationStatuses() {
        return dashboardService.getIntegrationStatuses();
    }

    @PostMapping("/integrations/{platform}/connect")
    public SocialAccountResponse connectIntegration(
            @PathVariable("platform") String platform,
            @RequestBody(required = false) Map<String, Object> body
    ) {
        String handle = body != null && body.get("handle") != null ? String.valueOf(body.get("handle")) : null;
        return dashboardService.verifyAndConnectIntegration(platform, handle);
    }
}
