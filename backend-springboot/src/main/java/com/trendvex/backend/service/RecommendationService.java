package com.trendvex.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trendvex.backend.model.EvidenceRecord;
import com.trendvex.backend.model.PerformanceFinding;
import com.trendvex.backend.model.Recommendation;
import com.trendvex.backend.service.OutcomeEvaluationService.LearningAdjustment;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RecommendationService {

    public record RecommendationGenerationResult(
            List<Recommendation> recommendations,
            int rejectedCount,
            List<String> validationAuditNotes
    ) {}

    private final InsightValidationService validationService;
    private final OutcomeEvaluationService outcomeEvaluationService;
    private final ObjectMapper objectMapper;

    public RecommendationService(
            InsightValidationService validationService,
            OutcomeEvaluationService outcomeEvaluationService,
            ObjectMapper objectMapper
    ) {
        this.validationService = validationService;
        this.outcomeEvaluationService = outcomeEvaluationService;
        this.objectMapper = objectMapper;
    }

    public RecommendationGenerationResult generateForFindings(
            String runId,
            List<PerformanceFinding> findings,
            Map<String, EvidenceRecord> evidenceMap
    ) {
        List<Recommendation> approved = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        int rejected = 0;

        for (PerformanceFinding f : findings) {
            if ("DATA_CONFLICT".equals(f.getProblemCategory())) {
                continue;
            }
            List<String> evIds = parseIds(f.getEvidenceIdsJson());
            LearningAdjustment adj = outcomeEvaluationService.getLearningAdjustment(f.getProblemCategory());

            RecommendationDraft draft = buildDraftForFinding(f);
            if (draft == null) continue;

            var check = validationService.validateFinding(
                    draft.action + " " + draft.whyTest,
                    evIds,
                    evidenceMap,
                    f.getStatus(),
                    true,
                    false
            );

            if (!check.valid() && "INSUFFICIENT_DATA".equals(check.resolvedStatus()) &&
                    !"INSUFFICIENT_SAMPLE".equals(f.getProblemCategory())) {
                rejected++;
                notes.add("Rejected recommendation for " + f.getFindingCode() + ": " + String.join("; ", check.violations()));
                continue;
            }

            double basePriority = "HIGH".equals(f.getConfidence()) ? 85.0 : ("MEDIUM".equals(f.getConfidence()) ? 68.0 : 50.0);
            double finalPriority = Math.max(10.0, Math.min(100.0, basePriority + adj.priorityDelta()));

            Recommendation rec = new Recommendation();
            rec.setId(UUID.randomUUID().toString());
            rec.setAnalysisRunId(runId);
            rec.setFindingId(f.getId());
            rec.setPlatform(f.getPlatform());
            rec.setProblemCategory(f.getProblemCategory());
            rec.setAction(draft.action);
            rec.setWhyTest(draft.whyTest);
            rec.setHowToImplement(draft.howToImplement);
            rec.setPrimaryMetric(draft.primaryMetric);
            rec.setSecondaryMetrics(draft.secondaryMetrics);
            rec.setEvaluationWindow(draft.evaluationWindow);
            rec.setEvidenceIdsJson(f.getEvidenceIdsJson());
            rec.setEvidenceStrength(f.getConfidence());
            rec.setRelevanceScore(draft.relevance);
            rec.setPriorityScore(Math.round(finalPriority * 10.0) / 10.0);
            rec.setLearningAdjustmentNote(adj.note());
            rec.setStatus("PENDING");
            rec.setCreatedAt(Instant.now());
            rec.setUpdatedAt(Instant.now());
            approved.add(rec);
        }

        approved.sort(Comparator.comparingDouble(Recommendation::getPriorityScore).reversed());
        return new RecommendationGenerationResult(approved, rejected, notes);
    }

    private RecommendationDraft buildDraftForFinding(PerformanceFinding f) {
        return switch (f.getProblemCategory()) {
            case "INCONSISTENT_PERFORMANCE" -> new RecommendationDraft(
                    "Keep your next few uploads consistent while testing one fresh hook",
                    "Your views swing noticeably from post to post. Changing just one thing at a time helps you quickly see what your audience actually loves.",
                    "Publish 2 videos in your usual style and 2 with a punchier opening line, then compare them after 2 weeks.",
                    "Views",
                    "Likes and comments",
                    "2 weeks",
                    0.9
            );
            case "TOP_PERFORMER_IDENTIFIED" -> new RecommendationDraft(
                    "Double down on the topic behind your standout hit",
                    "Your top upload beat your usual reach by a wide margin—your audience clearly wants more on this subject.",
                    "Make a short follow-up answering the top questions viewers asked in the comments and check how it tracks after 2 weeks.",
                    "Views",
                    "Comments and likes",
                    "2 weeks",
                    0.86
            );
            case "LOW_ENGAGEMENT" -> new RecommendationDraft(
                    "Spark conversation with one clear question for viewers",
                    "Fewer viewers are reacting or commenting compared to your usual posts. A direct, friendly prompt gives people an easy reason to join in.",
                    "Ask one specific question near the start or pin it as the top comment—keep it simple and easy to answer.",
                    "Engagement Rate",
                    "Comments and likes",
                    "2 weeks",
                    0.82
            );
            case "INSUFFICIENT_SAMPLE" -> new RecommendationDraft(
                    "Add a couple more posts so we can spot real trends",
                    "We need at least 3 posts to compare your performance fairly and give you sharper growth ideas.",
                    "Paste another recent YouTube or X link from your profile to unlock side-by-side comparisons.",
                    "Videos analysed",
                    "Typical views",
                    "1 week",
                    0.95
            );
            default -> null;
        };
    }

    private List<String> parseIds(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            return List.of();
        }
    }

    private record RecommendationDraft(
            String action,
            String whyTest,
            String howToImplement,
            String primaryMetric,
            String secondaryMetrics,
            String evaluationWindow,
            double relevance
    ) {}
}
