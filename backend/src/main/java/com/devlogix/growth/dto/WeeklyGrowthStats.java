package com.devlogix.growth.dto;

import java.time.LocalDate;
import java.util.List;

public record WeeklyGrowthStats(
        LocalDate weekStart,
        LocalDate weekEnd,
        String timeZone,
        long newErrors,
        long solvedErrors,
        long solvedNewErrors,
        long unresolvedNewErrors,
        double newErrorResolutionRate,
        long troubleshootings,
        long whyEntries,
        long errorAiAnalyses,
        long improvementAiAnalyses,
        List<TechnologyCount> languages,
        List<TechnologyCount> frameworks,
        WeekComparison comparison,
        String definitions
) {
    public record TechnologyCount(String name, long count) {}

    public record WeekComparison(
            long errorChange,
            long solvedChange,
            long troubleshootingChange,
            long whyChange,
            boolean hasActivity
    ) {}
}
