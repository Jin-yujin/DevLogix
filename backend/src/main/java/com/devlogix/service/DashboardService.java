package com.devlogix.service;

import com.devlogix.dto.DashboardResponse;
import com.devlogix.mapper.DashboardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private final DashboardMapper dashboardMapper;

    public DashboardResponse getDashboard(Long userId, int days) {
        DashboardResponse.ErrorCounts errors = dashboardMapper.countErrors(userId);
        DashboardResponse.TroubleshootingCounts troubleshooting =
                dashboardMapper.countTroubleshootings(userId);
        DashboardResponse.KnowledgeCounts knowledge = dashboardMapper.countKnowledge(userId);

        LocalDate today = LocalDate.now(ZONE);
        LocalDate startDate = today.minusDays(days - 1L);
        LocalDate previousStart = startDate.minusDays(days);
        List<DashboardResponse.DailyCount> dailyErrors = fillDaily(
                dashboardMapper.countByDate(
                        userId,
                        startDate.atStartOfDay(),
                        today.plusDays(1).atStartOfDay()),
                startDate,
                today);
        List<DashboardResponse.DailyCount> dailyTroubleshootings = fillDaily(
                dashboardMapper.countTroubleshootingsByDate(
                        userId,
                        startDate.atStartOfDay(),
                        today.plusDays(1).atStartOfDay()),
                startDate,
                today);

        long currentErrors = dashboardMapper.countErrorsByRange(
                userId, startDate.atStartOfDay(), today.plusDays(1).atStartOfDay());
        long previousErrors = dashboardMapper.countErrorsByRange(
                userId, previousStart.atStartOfDay(), startDate.atStartOfDay());
        long currentTroubleshootings = dashboardMapper.countTroubleshootingsByRange(
                userId, startDate.atStartOfDay(), today.plusDays(1).atStartOfDay());
        long previousTroubleshootings = dashboardMapper.countTroubleshootingsByRange(
                userId, previousStart.atStartOfDay(), startDate.atStartOfDay());

        List<DashboardResponse.LanguageCount> languages = dashboardMapper.countLanguageStatus(userId)
                .stream()
                .map(item -> new DashboardResponse.LanguageCount(
                        item.language(),
                        item.count(),
                        item.solvedCount(),
                        item.unsolvedCount(),
                        rate(item.solvedCount(), item.count())))
                .toList();

        List<DashboardResponse.UnresolvedError> oldest = age(
                dashboardMapper.oldestUnresolved(userId), today);
        List<DashboardResponse.UnresolvedError> recentUnresolved = age(
                dashboardMapper.recentUnresolved(userId), today);

        return new DashboardResponse(
                days,
                startDate,
                today,
                errors.totalErrors(),
                troubleshooting.totalTroubleshootings(),
                errors.solvedErrors(),
                errors.unsolvedErrors(),
                rate(errors.solvedErrors(), errors.totalErrors()),
                troubleshooting.favoriteCount(),
                knowledge.errorsWithTroubleshooting(),
                rate(knowledge.errorsWithTroubleshooting(), knowledge.totalErrors()),
                knowledge.errorsWithAiAnalysis(),
                rate(knowledge.errorsWithAiAnalysis(), knowledge.totalErrors()),
                knowledge.solvedWithoutTroubleshooting(),
                knowledge.aiWithoutTroubleshooting(),
                languages,
                dashboardMapper.countByFramework(userId),
                dailyErrors,
                dailyTroubleshootings,
                new DashboardResponse.PeriodChanges(
                        currentErrors,
                        previousErrors,
                        currentErrors - previousErrors,
                        percentChange(currentErrors, previousErrors),
                        currentTroubleshootings,
                        previousTroubleshootings,
                        currentTroubleshootings - previousTroubleshootings,
                        percentChange(currentTroubleshootings, previousTroubleshootings)),
                oldest,
                recentUnresolved,
                dashboardMapper.recentErrors(userId),
                dashboardMapper.recentTroubleshootings(userId),
                dashboardMapper.recentAiAnalyses(userId),
                dashboardMapper.favoriteTroubleshootings(userId),
                recommendations(knowledge, errors, languages));
    }

    private List<DashboardResponse.DailyCount> fillDaily(
            List<DashboardResponse.DailyCount> raw,
            LocalDate start,
            LocalDate end
    ) {
        Map<LocalDate, Long> counts = new HashMap<>();
        raw.forEach(item -> counts.put(item.date(), item.count()));
        List<DashboardResponse.DailyCount> result = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            result.add(new DashboardResponse.DailyCount(date, counts.getOrDefault(date, 0L)));
        }
        return result;
    }

    private List<DashboardResponse.UnresolvedError> age(
            List<DashboardResponse.UnresolvedError> items,
            LocalDate today
    ) {
        return items.stream()
                .map(item -> new DashboardResponse.UnresolvedError(
                        item.id(),
                        item.title(),
                        item.language(),
                        item.createdAt(),
                        Math.max(0, ChronoUnit.DAYS.between(item.createdAt().toLocalDate(), today))))
                .toList();
    }

    private double rate(long numerator, long denominator) {
        if (denominator == 0) return 0;
        return Math.round((double) numerator / denominator * 1000) / 10.0;
    }

    private Double percentChange(long current, long previous) {
        if (previous == 0) return null;
        return Math.round(((double) current - previous) / previous * 1000) / 10.0;
    }

    private List<String> recommendations(
            DashboardResponse.KnowledgeCounts knowledge,
            DashboardResponse.ErrorCounts errors,
            List<DashboardResponse.LanguageCount> languages
    ) {
        List<String> items = new ArrayList<>();
        if (knowledge.solvedWithoutTroubleshooting() > 0) {
            items.add("해결 완료된 에러 " + knowledge.solvedWithoutTroubleshooting()
                    + "개를 트러블슈팅으로 정리해 재사용 가능한 지식으로 남겨 보세요.");
        }
        if (knowledge.aiWithoutTroubleshooting() > 0) {
            items.add("AI 분석 후 트러블슈팅으로 정리되지 않은 에러 "
                    + knowledge.aiWithoutTroubleshooting() + "개가 있습니다.");
        }
        languages.stream()
                .filter(item -> item.unsolvedCount() > 0)
                .max((left, right) -> Long.compare(left.unsolvedCount(), right.unsolvedCount()))
                .ifPresent(item -> items.add(item.language() + " 관련 미해결 에러가 "
                        + item.unsolvedCount() + "개 있습니다."));
        if (errors.totalErrors() == 0) {
            return List.of();
        }
        return List.copyOf(items);
    }
}
