package com.trendvex.backend.service;

import com.trendvex.backend.model.EvidenceRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class InsightValidationService {

    public static final String STATUS_VERIFIED = "VERIFIED";
    public static final String STATUS_OBSERVED_PATTERN = "OBSERVED_PATTERN";
    public static final String STATUS_HYPOTHESIS = "HYPOTHESIS";
    public static final String STATUS_INSUFFICIENT_DATA = "INSUFFICIENT_DATA";
    public static final String STATUS_UNAVAILABLE = "UNAVAILABLE";
    public static final String STATUS_CONFLICTING_DATA = "CONFLICTING_DATA";

    private static final Pattern OVERCLAIM_PATTERN = Pattern.compile(
            "\\b(guarantees?|guaranteed|proves?|proven causal|definitely caused by|100% certain|will definitely|always causes)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PRIVATE_YT_CLAIM = Pattern.compile(
            "\\b(retention curve|watch time retention|thumbnail ctr|click-through rate|viewer demographics)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern TRENDING_CLAIM_PATTERN = Pattern.compile(
            "\\b(is trending|currently trending|trending hashtag|trending topic|going viral|went viral|viral hit)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PERFORMANCE_CLAIM_PATTERN = Pattern.compile(
            "\\b(high engagement|low engagement|strong engagement|weak engagement|flood of replies|double the average|above average|below average|outperformed|underperformed)\\b",
            Pattern.CASE_INSENSITIVE
    );

    public record ValidationResult(
            boolean valid,
            String resolvedStatus,
            List<String> violations
    ) {}

    public ValidationResult validateFinding(
            String statement,
            List<String> referencedEvidenceIds,
            Map<String, EvidenceRecord> availableEvidence,
            String requestedStatus,
            boolean isActionableRecommendation,
            boolean hasPrivateAnalyticsAccess
    ) {
        return validateFinding(
                statement, referencedEvidenceIds, availableEvidence,
                requestedStatus, isActionableRecommendation, hasPrivateAnalyticsAccess,
                true, true
        );
    }

    public ValidationResult validateFinding(
            String statement,
            List<String> referencedEvidenceIds,
            Map<String, EvidenceRecord> availableEvidence,
            String requestedStatus,
            boolean isActionableRecommendation,
            boolean hasPrivateAnalyticsAccess,
            boolean hasPerformanceMetrics,
            boolean hasExternalResearchAccess
    ) {
        List<String> violations = new ArrayList<>();

        if (statement == null || statement.isBlank()) {
            violations.add("Finding statement cannot be empty.");
            return new ValidationResult(false, STATUS_INSUFFICIENT_DATA, violations);
        }

        // 1. Check evidence references exist
        if (referencedEvidenceIds == null || referencedEvidenceIds.isEmpty()) {
            violations.add("Missing evidence references: every factual finding must cite at least one evidence ID.");
            return new ValidationResult(false, STATUS_INSUFFICIENT_DATA, violations);
        }

        List<EvidenceRecord> linked = new ArrayList<>();
        for (String id : referencedEvidenceIds) {
            EvidenceRecord ev = availableEvidence.get(id);
            if (ev == null) {
                violations.add("Referenced evidence ID '" + id + "' does not exist in this analysis run.");
            } else {
                linked.add(ev);
            }
        }

        if (linked.isEmpty()) {
            return new ValidationResult(false, STATUS_INSUFFICIENT_DATA, violations);
        }

        // 2. Check underlying metric validity, source, conflict, unavailability
        Set<String> statuses = linked.stream().map(EvidenceRecord::getStatus).collect(Collectors.toSet());
        boolean hasValidSource = linked.stream().allMatch(e -> e.getSource() != null && !e.getSource().isBlank());
        if (!hasValidSource) {
            violations.add("One or more linked evidence records lack a valid data source.");
        }

        // 3. Check compatible measurement periods across linked records
        Set<String> periods = linked.stream()
                .map(EvidenceRecord::getMeasurementPeriod)
                .filter(p -> p != null && !p.isBlank() && !"UNAVAILABLE".equalsIgnoreCase(p))
                .collect(Collectors.toSet());
        if (periods.size() > 1) {
            violations.add("Incompatible measurement periods compared together: " + periods);
        }

        // 4. Reject overconfident causal claims
        if (OVERCLAIM_PATTERN.matcher(statement).find()) {
            violations.add("Statement overstates certainty with unsupported causal or guaranteed-outcome language.");
        }

        // 5. Reject claims about private analytics metrics when OAuth access is absent
        if (!hasPrivateAnalyticsAccess && PRIVATE_YT_CLAIM.matcher(statement).find()) {
            violations.add("Statement references private analytics metrics (retention, CTR, demographics) without authorized data.");
        }

        // 5b. Reject unsupported trending / viral claims without external live research
        if (!hasExternalResearchAccess && TRENDING_CLAIM_PATTERN.matcher(statement).find()) {
            violations.add("Unsupported trending claim: cannot claim a topic or hashtag is trending without verified external research data.");
        }

        // 5c. Reject unsupported engagement / performance claims when numeric metrics are absent
        if (!hasPerformanceMetrics && PERFORMANCE_CLAIM_PATTERN.matcher(statement).find()) {
            violations.add("Unsupported performance claim: cannot characterize engagement or performance levels when public metrics are unavailable.");
        }

        // 6. Actionability check for recommendations
        if (isActionableRecommendation && statement.trim().length() < 15) {
            violations.add("Recommendation lacks sufficient actionable specificity.");
        }

        // 7. Determine honest finding status
        String resolved;
        if (statuses.contains(STATUS_CONFLICTING_DATA)) {
            resolved = STATUS_CONFLICTING_DATA;
        } else if (statuses.contains(STATUS_UNAVAILABLE) && linked.size() == 1) {
            resolved = STATUS_UNAVAILABLE;
        } else if (statuses.contains(STATUS_INSUFFICIENT_DATA) && STATUS_VERIFIED.equalsIgnoreCase(requestedStatus)) {
            resolved = STATUS_INSUFFICIENT_DATA;
        } else if (!violations.isEmpty()) {
            return new ValidationResult(false, STATUS_INSUFFICIENT_DATA, violations);
        } else {
            resolved = requestedStatus != null ? requestedStatus.toUpperCase(Locale.ROOT) : STATUS_OBSERVED_PATTERN;
        }

        return new ValidationResult(violations.isEmpty(), resolved, violations);
    }

    public ValidationResult verifyEngagementCalculation(Long views, Long likes, Long comments, Long shares, Double reportedRate) {
        List<String> violations = new ArrayList<>();
        if (views == null || views <= 0) {
            if (reportedRate != null) {
                violations.add("Invalid engagement rate: cannot report a rate when denominator (views) is null or zero.");
                return new ValidationResult(false, STATUS_INSUFFICIENT_DATA, violations);
            }
            return new ValidationResult(true, STATUS_UNAVAILABLE, violations);
        }
        if (reportedRate == null) {
            return new ValidationResult(true, STATUS_UNAVAILABLE, violations);
        }
        long l = likes != null ? likes : 0L;
        long c = comments != null ? comments : 0L;
        long s = shares != null ? shares : 0L;
        double expected = Math.round((((l + c + s) / (double) views) * 100.0) * 100.0) / 100.0;
        if (Math.abs(expected - reportedRate) > 0.15) {
            violations.add("Calculation mismatch: reported engagement rate " + reportedRate +
                    "% differs from computed " + expected + "%.");
            return new ValidationResult(false, STATUS_CONFLICTING_DATA, violations);
        }
        return new ValidationResult(true, STATUS_VERIFIED, violations);
    }
}
