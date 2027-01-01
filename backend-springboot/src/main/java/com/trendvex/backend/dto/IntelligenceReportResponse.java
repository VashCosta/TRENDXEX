package com.trendvex.backend.dto;

import java.util.List;
import java.util.Map;

public class IntelligenceReportResponse {
    private String runId;
    private String status;
    private String sourceMode;
    private String generatedAt;
    private Map<String, Object> accountOverview;
    private Map<String, Object> dataCoverage;
    private Map<String, Object> performanceSummary;
    private List<FindingResponse> keyFindings;
    private List<EvidenceResponse> evidence;
    private List<String> possibleExplanationsSummary;
    private List<String> confidenceAndLimitations;
    private List<RecommendationResponse> recommendedActions;
    private List<ExperimentResponse> proposedExperiments;
    private Map<String, Object> historicalComparison;
    private String nextEvaluationDate;
    private int rejectedInsightsCount;
    private List<String> validationAuditNotes;

    public String getRunId() { return runId; }
    public void setRunId(String runId) { this.runId = runId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSourceMode() { return sourceMode; }
    public void setSourceMode(String sourceMode) { this.sourceMode = sourceMode; }

    public String getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }

    public Map<String, Object> getAccountOverview() { return accountOverview; }
    public void setAccountOverview(Map<String, Object> accountOverview) { this.accountOverview = accountOverview; }

    public Map<String, Object> getDataCoverage() { return dataCoverage; }
    public void setDataCoverage(Map<String, Object> dataCoverage) { this.dataCoverage = dataCoverage; }

    public Map<String, Object> getPerformanceSummary() { return performanceSummary; }
    public void setPerformanceSummary(Map<String, Object> performanceSummary) { this.performanceSummary = performanceSummary; }

    public List<FindingResponse> getKeyFindings() { return keyFindings; }
    public void setKeyFindings(List<FindingResponse> keyFindings) { this.keyFindings = keyFindings; }

    public List<EvidenceResponse> getEvidence() { return evidence; }
    public void setEvidence(List<EvidenceResponse> evidence) { this.evidence = evidence; }

    public List<String> getPossibleExplanationsSummary() { return possibleExplanationsSummary; }
    public void setPossibleExplanationsSummary(List<String> possibleExplanationsSummary) { this.possibleExplanationsSummary = possibleExplanationsSummary; }

    public List<String> getConfidenceAndLimitations() { return confidenceAndLimitations; }
    public void setConfidenceAndLimitations(List<String> confidenceAndLimitations) { this.confidenceAndLimitations = confidenceAndLimitations; }

    public List<RecommendationResponse> getRecommendedActions() { return recommendedActions; }
    public void setRecommendedActions(List<RecommendationResponse> recommendedActions) { this.recommendedActions = recommendedActions; }

    public List<ExperimentResponse> getProposedExperiments() { return proposedExperiments; }
    public void setProposedExperiments(List<ExperimentResponse> proposedExperiments) { this.proposedExperiments = proposedExperiments; }

    public Map<String, Object> getHistoricalComparison() { return historicalComparison; }
    public void setHistoricalComparison(Map<String, Object> historicalComparison) { this.historicalComparison = historicalComparison; }

    public String getNextEvaluationDate() { return nextEvaluationDate; }
    public void setNextEvaluationDate(String nextEvaluationDate) { this.nextEvaluationDate = nextEvaluationDate; }

    public int getRejectedInsightsCount() { return rejectedInsightsCount; }
    public void setRejectedInsightsCount(int rejectedInsightsCount) { this.rejectedInsightsCount = rejectedInsightsCount; }

    public List<String> getValidationAuditNotes() { return validationAuditNotes; }
    public void setValidationAuditNotes(List<String> validationAuditNotes) { this.validationAuditNotes = validationAuditNotes; }
}
