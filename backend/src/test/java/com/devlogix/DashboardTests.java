
package com.devlogix;

import com.devlogix.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.ZoneId;
import java.sql.Timestamp;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class DashboardTests extends AuthTestConfig {

    @Autowired
    private JwtService jwt;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;
    private Long userId;
    private Long otherUserId;
    private String token;
    private String otherToken;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        userId = createUser();
        otherUserId = createUser();

        token = "Bearer " + jwt.issue(userId);
        otherToken = "Bearer " + jwt.issue(otherUserId);

        today = LocalDate.now(ZoneId.of("Asia/Seoul"));
    }

    // 전체 통계 및 사용자별 데이터 분리 검증
    @Test
    void dashboardStatistics() throws Exception {

        Long error1 = createError(
                userId, "Error 1", "Java",
                "SOLVED", today);

        Long error2 = createError(
                userId, "Error 2", "Java",
                "UNSOLVED", today.minusDays(2));

        jdbcTemplate.update("""
                INSERT INTO error_details
                    (error_record_id, file_path, error_message, sort_order)
                VALUES (?, ?, ?, ?), (?, ?, ?, ?)
                """,
                error1, "src/one.js", "detail one", 0,
                error1, "src/two.js", "detail two", 1);

        Long error3 = createError(
                userId, "Error 3", "Python",
                "SOLVED", today.minusDays(40));

        Long otherError = createError(
                otherUserId, "Other Error", "JavaScript",
                "UNSOLVED", today);

        createTroubleshooting(error1, true);
        createTroubleshooting(error2, false);
        createTroubleshooting(error1, false);
        createTroubleshooting(otherError, true);
        createAiAnalysis(error1);
        createAiAnalysis(error1);
        createAiAnalysis(error3);

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", token)
                        .param("days", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalErrors").value(3))
                .andExpect(jsonPath("$.data.totalTroubleshootings").value(3))
                .andExpect(jsonPath("$.data.solvedErrors").value(2))
                .andExpect(jsonPath("$.data.unsolvedErrors").value(1))
                .andExpect(jsonPath("$.data.resolutionRate").value(66.7))
                .andExpect(jsonPath("$.data.favoriteCount").value(1))
                .andExpect(jsonPath("$.data.errorsWithTroubleshooting").value(2))
                .andExpect(jsonPath("$.data.troubleshootingRate").value(66.7))
                .andExpect(jsonPath("$.data.errorsWithAiAnalysis").value(2))
                .andExpect(jsonPath("$.data.aiAnalysisRate").value(66.7))
                .andExpect(jsonPath("$.data.solvedWithoutTroubleshooting").value(1))
                .andExpect(jsonPath("$.data.aiWithoutTroubleshooting").value(1))
                .andExpect(jsonPath("$.data.languageStats.length()").value(2))
                .andExpect(jsonPath("$.data.languageStats[0].language").value("Java"))
                .andExpect(jsonPath("$.data.languageStats[0].count").value(2))
                .andExpect(jsonPath("$.data.languageStats[0].solvedCount").value(1))
                .andExpect(jsonPath("$.data.languageStats[0].unsolvedCount").value(1))
                .andExpect(jsonPath("$.data.languageStats[0].resolutionRate").value(50.0))
                .andExpect(jsonPath("$.data.languageStats[1].language").value("Python"))
                .andExpect(jsonPath("$.data.languageStats[1].count").value(1))
                .andExpect(jsonPath("$.data.frameworkStats.length()").value(2))
                .andExpect(jsonPath("$.data.periodDays").value(3))
                .andExpect(jsonPath("$.data.periodStart").value(today.minusDays(2).toString()))
                .andExpect(jsonPath("$.data.periodEnd").value(today.toString()))
                .andExpect(jsonPath("$.data.periodChanges.currentErrorCount").value(2))
                .andExpect(jsonPath("$.data.periodChanges.previousErrorCount").value(0))
                .andExpect(jsonPath("$.data.periodChanges.errorCountChange").value(2))
                .andExpect(jsonPath("$.data.periodChanges.errorChangePercent")
                        .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.dailyStats.length()").value(3))
                .andExpect(jsonPath("$.data.dailyStats[0].date")
                        .value(today.minusDays(2).toString()))
                .andExpect(jsonPath("$.data.dailyStats[0].count").value(1))
                .andExpect(jsonPath("$.data.dailyStats[1].count").value(0))
                .andExpect(jsonPath("$.data.dailyStats[2].count").value(1))
                .andExpect(jsonPath("$.data.dailyTroubleshootingStats.length()").value(3))
                .andExpect(jsonPath("$.data.dailyTroubleshootingStats[2].count").value(3))
                .andExpect(jsonPath("$.data.periodChanges.currentTroubleshootingCount").value(3))
                .andExpect(jsonPath("$.data.oldestUnresolvedErrors[0].id").value(error2))
                .andExpect(jsonPath("$.data.oldestUnresolvedErrors[0].ageDays").value(2))
                .andExpect(jsonPath("$.data.recentUnresolvedErrors[0].id").value(error2))
                .andExpect(jsonPath("$.data.recentErrors.length()").value(3))
                .andExpect(jsonPath("$.data.recentTroubleshootings.length()").value(3))
                .andExpect(jsonPath("$.data.recentAiAnalyses.length()").value(3))
                .andExpect(jsonPath("$.data.favoriteTroubleshootings.length()").value(1))
                .andExpect(jsonPath("$.data.recommendations.length()").value(3));

        // 다른 사용자는 본인의 데이터만 조회
        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalErrors").value(1))
                .andExpect(jsonPath("$.data.totalTroubleshootings").value(1))
                .andExpect(jsonPath("$.data.favoriteCount").value(1))
                .andExpect(jsonPath("$.data.errorsWithTroubleshooting").value(1))
                .andExpect(jsonPath("$.data.errorsWithAiAnalysis").value(0))
                .andExpect(jsonPath("$.data.aiAnalysisRate").value(0.0))
                .andExpect(jsonPath("$.data.dailyStats.length()").value(30));
    }

    // 기록이 없는 신규 회원 검증
    @Test
    void emptyDashboard() throws Exception {

        mockMvc.perform(get("/api/dashboard")
                        .header("Authorization", token)
                        .param("days", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalErrors").value(0))
                .andExpect(jsonPath("$.data.totalTroubleshootings").value(0))
                .andExpect(jsonPath("$.data.solvedErrors").value(0))
                .andExpect(jsonPath("$.data.unsolvedErrors").value(0))
                .andExpect(jsonPath("$.data.resolutionRate").value(0.0))
                .andExpect(jsonPath("$.data.favoriteCount").value(0))
                .andExpect(jsonPath("$.data.languageStats.length()").value(0))
                .andExpect(jsonPath("$.data.dailyStats.length()").value(3))
                .andExpect(jsonPath("$.data.dailyStats[0].count").value(0))
                .andExpect(jsonPath("$.data.dailyStats[1].count").value(0))
                .andExpect(jsonPath("$.data.dailyStats[2].count").value(0));
    }

    // 비로그인 접근 및 잘못된 조회 기간 검증
    @Test
    void invalidRequests() throws Exception {

        mockMvc.perform(get("/api/dashboard"))
                .andExpect(status().isUnauthorized());

        for (String days : new String[]{"0", "91", "abc"}) {
            mockMvc.perform(get("/api/dashboard")
                            .header("Authorization", token)
                            .param("days", days))
                    .andExpect(status().isBadRequest());
        }
    }

    private Long createUser() {

        String email = UUID.randomUUID() + "@test.example";

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, UUID.randomUUID().toString(), "DashboardUser"
        );

        return jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?",
                Long.class, email
        );
    }

    private Long createError(
            Long ownerId, String title, String language,
            String status, LocalDate date) {

        jdbcTemplate.update("""
                INSERT INTO error_records
            (user_id, title, language, framework, error_message, status, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
            ownerId, title, language, "Java".equals(language) ? "Spring Boot" : "FastAPI",
            "Test error", status,
                Timestamp.valueOf(date.atTime(12, 0))
        );

        return jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE user_id = ? AND title = ?",
                Long.class, ownerId, title
        );
    }

    private void createTroubleshooting(Long errorId, boolean favorite) {

        jdbcTemplate.update("""
                INSERT INTO troubleshootings
                (error_record_id, title, improvement_reason, is_favorite)
                VALUES (?, ?, ?, ?)
                """,
                errorId, "Test troubleshooting", "Test reason", favorite
        );
    }

    private void createAiAnalysis(Long errorId) {
        jdbcTemplate.update("""
                INSERT INTO ai_analyses
                    (error_record_id, root_cause, explanation, solution, model_name)
                VALUES (?, 'cause', 'explanation', 'solution', 'mock-model')
                """, errorId);
    }
}
