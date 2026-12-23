package com.devlogix.growth.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.List;

public record WeeklyGrowthAnalysis(
        String activitySummary,
        List<String> technicalProblems,
        List<String> repeatedPatterns,
        List<String> learningFromWhy,
        List<String> problemSolvingChanges,
        List<String> skillGaps,
        List<String> nextWeekGoals,
        List<PortfolioCandidate> portfolioCandidates
) {
    public record PortfolioCandidate(
            @JsonFormat(shape = JsonFormat.Shape.STRING) long troubleshootingId,
            String title,
            String reason
    ) {}
}
