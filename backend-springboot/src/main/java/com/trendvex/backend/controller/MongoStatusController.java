package com.trendvex.backend.controller;

import com.trendvex.backend.config.TrendvexProperties;
import com.trendvex.backend.exception.ApiException;
import com.trendvex.backend.model.AppUser;
import com.trendvex.backend.service.MongoBackfillService;
import com.trendvex.backend.service.MongoStatusService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * MongoDB Atlas diagnostics and local-to-Mongo synchronization endpoints.
 * Strictly requires authenticated administrator authorization (401 / 403).
 */
@RestController
@RequestMapping("/api/db/mongo")
public class MongoStatusController {

    private final MongoStatusService mongoStatusService;
    private final MongoBackfillService mongoBackfillService;
    private final TrendvexProperties properties;

    @Autowired
    public MongoStatusController(
            MongoStatusService mongoStatusService,
            @Autowired(required = false) MongoBackfillService mongoBackfillService,
            @Autowired(required = false) TrendvexProperties properties
    ) {
        this.mongoStatusService = mongoStatusService;
        this.mongoBackfillService = mongoBackfillService;
        this.properties = properties;
    }

    @GetMapping("/status")
    public Map<String, Object> status(Authentication authentication) {
        requireAdmin(authentication);
        return mongoStatusService.getStatus();
    }

    @PostMapping("/verify-rw")
    public ResponseEntity<Map<String, Object>> verifyReadWrite(Authentication authentication) {
        requireAdmin(authentication);
        Map<String, Object> res = mongoStatusService.verifyReadWrite();
        boolean verified = Boolean.TRUE.equals(res.get("verified"));
        return ResponseEntity.status(verified ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(res);
    }

    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> syncLocalToMongo(Authentication authentication) {
        requireAdmin(authentication);
        if (mongoBackfillService == null) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("synced", false, "message", "Sync service unavailable."));
        }
        Map<String, Object> res = mongoBackfillService.syncAllFromLocalDb();
        boolean ok = Boolean.TRUE.equals(res.get("synced"));
        return ResponseEntity.status(ok ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(res);
    }

    @GetMapping("/collections")
    public Map<String, Object> collectionCounts(Authentication authentication) {
        requireAdmin(authentication);
        if (mongoBackfillService == null) {
            return Map.of("counts", Map.of());
        }
        return Map.of("counts", mongoBackfillService.getCollectionCounts());
    }

    private void requireAdmin(Authentication auth) {
        AppUser user = AuthController.requireUser(auth);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole())
                || (properties != null && properties.isAdminEmail(user.getEmail()));
        if (!isAdmin) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Admin authorization required.");
        }
    }
}
