package com.devlogix.growth.dto;

import java.time.LocalDateTime;
import java.util.List;

public record WeeklyGrowthResponse(
        WeeklyGrowthStats statistics,
        WeeklyGrowthAnalysis analysis,
        String modelName,
        LocalDateTime generatedAt,
        boolean stale,
        AnalysisRestriction analysisRestriction,
        List<WeeklyGrowthAnalysis.PortfolioCandidate> availableCandidates,
        boolean insufficientData,
        int evidenceRecordCount
) {
    public enum AnalysisRestriction {
        SOURCE_DELETED, LEGACY_EVIDENCE
    }
}
