package com.devlogix.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        long totalErrors,
        long totalTroubleshootings,
        long solvedErrors,
        long unsolvedErrors,
        double resolutionRate,
        long favoriteCount,
        List<LanguageCount> languageStats,
        List<DailyCount> dailyStats
) {

    public record ErrorCounts(
            long totalErrors,
            long solvedErrors,
            long unsolvedErrors
    ) {}

    public record TroubleshootingCounts(
            long totalTroubleshootings,
            long favoriteCount
    ) {}

    public record LanguageCount(
            String language,
            long count
    ) {}

    public record DailyCount(
            LocalDate date,
            long count
    ) {}
}