package com.devlogix.service;

import com.devlogix.dto.DashboardResponse;
import com.devlogix.mapper.DashboardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final DashboardMapper dashboardMapper;

    public DashboardResponse getDashboard(Long userId, int days) {

        // 1. 전체 에러 및 해결 상태 집계
        DashboardResponse.ErrorCounts errors =
                dashboardMapper.countErrors(userId);

        // 2. 트러블슈팅 및 즐겨찾기 집계
        DashboardResponse.TroubleshootingCounts troubleshooting =
                dashboardMapper.countTroubleshootings(userId);

        // 3. 에러 해결률 계산
        double resolutionRate = 0;

        if (errors.totalErrors() > 0) {
            resolutionRate =
                    (double) errors.solvedErrors()
                            / errors.totalErrors() * 100;

            resolutionRate =
                    Math.round(resolutionRate * 10) / 10.0;
        }

        // 4. 언어별 에러 통계
        List<DashboardResponse.LanguageCount> languageStats =
                dashboardMapper.countByLanguage(userId);

        // 5. 기간별 통계 조회
        LocalDate today = LocalDate.now(
                ZoneId.of("Asia/Seoul"));

        LocalDate startDate =
                today.minusDays(days - 1L);

        List<DashboardResponse.DailyCount> rawDailyStats =
                dashboardMapper.countByDate(
                        userId,
                        startDate.atStartOfDay(),
                        today.plusDays(1).atStartOfDay()
                );

        // 날짜별 발생 건수 저장
        Map<LocalDate, Long> countMap = new HashMap<>();

        for (DashboardResponse.DailyCount item : rawDailyStats) {
            countMap.put(item.date(), item.count());
        }

        // 에러가 발생하지 않은 날짜는 0건으로 채움
        List<DashboardResponse.DailyCount> dailyStats =
                new ArrayList<>();

        for (LocalDate date = startDate;
             !date.isAfter(today);
             date = date.plusDays(1)) {

            dailyStats.add(
                    new DashboardResponse.DailyCount(
                            date,
                            countMap.getOrDefault(date, 0L)
                    )
            );
        }

        // 6. 전체 통계 응답 반환
        return new DashboardResponse(
                errors.totalErrors(),
                troubleshooting.totalTroubleshootings(),
                errors.solvedErrors(),
                errors.unsolvedErrors(),
                resolutionRate,
                troubleshooting.favoriteCount(),
                languageStats,
                dailyStats
        );
    }
}