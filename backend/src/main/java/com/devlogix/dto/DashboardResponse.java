package com.devlogix.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DashboardResponse(
        int periodDays,
        LocalDate periodStart,
        LocalDate periodEnd,
        long totalErrors,
        long totalTroubleshootings,
        long solvedErrors,
        long unsolvedErrors,
        double resolutionRate,
        long favoriteCount,
        long errorsWithTroubleshooting,
        double troubleshootingRate,
        long errorsWithAiAnalysis,
        double aiAnalysisRate,
        long solvedWithoutTroubleshooting,
        long aiWithoutTroubleshooting,
        List<LanguageCount> languageStats,
        List<FrameworkCount> frameworkStats,
        List<DailyCount> dailyStats,
        List<DailyCount> dailyTroubleshootingStats,
        PeriodChanges periodChanges,
        List<UnresolvedError> oldestUnresolvedErrors,
        List<UnresolvedError> recentUnresolvedErrors,
        List<RecentError> recentErrors,
        List<RecentTroubleshooting> recentTroubleshootings,
        List<RecentAiAnalysis> recentAiAnalyses,
        List<FavoriteLink> favoriteTroubleshootings,
        List<String> recommendations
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

    public record KnowledgeCounts(
            long totalErrors,
            long errorsWithTroubleshooting,
            long errorsWithAiAnalysis,
            long solvedWithoutTroubleshooting,
            long aiWithoutTroubleshooting
    ) {}

    public record LanguageCount(
            String language,
            long count,
            long solvedCount,
            long unsolvedCount,
            double resolutionRate
    ) {}

    public record LanguageCounts(
            String language,
            long count,
            long solvedCount,
            long unsolvedCount
    ) {}

    public record FrameworkCount(String framework, long count) {}

    public record DailyCount(
            LocalDate date,
            long count
    ) {}

    public record PeriodChanges(
            long currentErrorCount,
            long previousErrorCount,
            long errorCountChange,
            Double errorChangePercent,
            long currentTroubleshootingCount,
            long previousTroubleshootingCount,
            long troubleshootingCountChange,
            Double troubleshootingChangePercent
    ) {}

    public record UnresolvedError(
            long id,
            String title,
            String language,
            LocalDateTime createdAt,
            long ageDays
    ) {}

    public record RecentError(
            long id,
            String title,
            String language,
            String status,
            LocalDateTime createdAt
    ) {}

    public record RecentTroubleshooting(
            long id,
            String title,
            long errorRecordId,
            String errorTitle,
            LocalDateTime createdAt
    ) {}

    public record RecentAiAnalysis(
            long id,
            long errorRecordId,
            String errorTitle,
            LocalDateTime createdAt
    ) {}

    public record FavoriteLink(
            long id,
            String title,
            long errorRecordId,
            String errorTitle
    ) {}
}