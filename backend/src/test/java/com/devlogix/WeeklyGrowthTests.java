package com.devlogix;

import com.devlogix.ai.GmsClient;
import com.devlogix.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class WeeklyGrowthTests extends AuthTestConfig {
    private static final String ROOT = "/api/growth-reports/weekly";
    private static final String WEEK = "2026-12-21";
    private static final String ANALYSIS = """
            {
              "activitySummary":"주간 오류와 재시도 개선을 기록했습니다.",
              "technicalProblems":["요청 시간 초과"], "repeatedPatterns":[],
              "learningFromWhy":["무한 재시도를 방지한다."], "problemSolvingChanges":[],
              "skillGaps":[], "nextWeekGoals":["재시도 조건을 테스트한다."],
              "portfolioCandidates":[
                {"troubleshootingId":"621","reason":"판단 근거가 기록되어 있습니다."},
                {"troubleshootingId":"623","reason":"삭제된 기록"},
                {"troubleshootingId":"627","reason":"다른 사용자의 기록"}
              ]
            }
            """;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired JwtService jwt;
    @MockitoBean GmsClient gms;
    String owner;
    String other;
    String empty;

    @TestConfiguration
    static class ReviewClock {
        @Bean @Primary Clock weeklyTestClock() {
            return Clock.fixed(Instant.parse("2026-12-23T03:00:00Z"), ZoneId.of("Asia/Seoul"));
        }
    }

    @BeforeEach
    void setup() throws Exception {
        db.update("""
                INSERT INTO users(id,email,password,nickname) VALUES (601,'growth@test.example','hash','성장'),
                    (602,'growth-other@test.example','hash','다른 사용자'), (603,'growth-empty@test.example','hash','빈 사용자')
                """);
        owner = "Bearer " + jwt.issue(601L);
        other = "Bearer " + jwt.issue(602L);
        empty = "Bearer " + jwt.issue(603L);
        error(611, 601, "2026-12-21 00:00:00", "UNSOLVED");
        error(612, 601, "2026-12-27 23:59:59", "UNSOLVED");
        error(613, 601, "2026-12-20 23:59:59", "UNSOLVED");
        error(614, 601, "2026-12-28 00:00:00", "UNSOLVED");
        error(615, 601, "2026-12-22 00:00:00", "SOLVED");
        error(616, 602, "2026-12-21 00:00:00", "SOLVED");
        error(617, 601, "2026-12-14 00:00:00", "SOLVED");
        db.update("UPDATE error_records SET deleted_at = CURRENT_TIMESTAMP WHERE id = 615");
        troubleshooting(621, 611, "분석 가능한 재시도 기록", "재시도를 제한합니다.");
        troubleshooting(622, 611, "삭제된 트러블슈팅", "숨겨야 합니다.");
        troubleshooting(623, 615, "부모가 삭제된 트러블슈팅", "숨겨야 합니다.");
        troubleshooting(627, 616, "타인 링크", "다른 사용자입니다.");
        db.update("UPDATE troubleshootings SET deleted_at = CURRENT_TIMESTAMP WHERE id = 622");
        for (String status : new String[]{"SOLVED", "SOLVED"}) {
            updateStatus(611, status);
        }
        for (String status : new String[]{"SOLVED", "UNSOLVED", "SOLVED"}) {
            updateStatus(613, status);
        }
        assertEquals(3, db.queryForObject("""
                SELECT COUNT(*) FROM error_status_history WHERE status = 'SOLVED' AND error_record_id IN (611,613)
                """, Integer.class));
        db.update("""
                INSERT INTO ai_analyses (error_record_id,root_cause,explanation,solution,created_at)
                VALUES (611,'원인','설명','해결','2026-12-23 12:00:00'),
                       (615,'삭제된 원인','설명','해결','2026-12-23 12:00:00')
                """);
        db.update("""
                INSERT INTO troubleshooting_improvement_analyses(troubleshooting_id,summary,stability,performance,
                    maintainability,considerations,suggested_effect,model_name,analyzed_at,input_hash,input_snapshot)
                VALUES (621,'a','b','c','d','e','f','mock','2026-12-23 12:00:00',?,'{}')
                """, "0".repeat(64));
        when(gms.getModel()).thenReturn("mock-model");
        when(gms.chat(anyString())).thenReturn(ANALYSIS);
    }

    @Test
    void aggregatesSeoulWeekUsingHistoryAndActiveOwnerRecords() throws Exception {
        mvc.perform(get(ROOT + "/statistics").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.weekStart").value(WEEK))
                .andExpect(jsonPath("$.data.weekEnd").value("2026-12-27"))
                .andExpect(jsonPath("$.data.timeZone").value("Asia/Seoul"))
                .andExpect(jsonPath("$.data.newErrors").value(2))
                .andExpect(jsonPath("$.data.solvedErrors").value(2))
                .andExpect(jsonPath("$.data.solvedNewErrors").value(1))
                .andExpect(jsonPath("$.data.unresolvedNewErrors").value(1))
                .andExpect(jsonPath("$.data.newErrorResolutionRate").value(50.0))
                .andExpect(jsonPath("$.data.troubleshootings").value(1))
                .andExpect(jsonPath("$.data.whyEntries").value(1))
                .andExpect(jsonPath("$.data.errorAiAnalyses").value(1))
                .andExpect(jsonPath("$.data.improvementAiAnalyses").value(1))
                .andExpect(jsonPath("$.data.languages[0].name").value("Java"))
                .andExpect(jsonPath("$.data.frameworks[0].name").value("Spring"))
                .andExpect(jsonPath("$.data.comparison.errorChange").value(0))
                .andExpect(jsonPath("$.data.comparison.solvedChange").value(2));
        mvc.perform(get(ROOT).param("weekStart", "2026-12-28").header("Authorization", owner))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT).param("weekStart", "2026-12-22").header("Authorization", owner))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT).param("weekStart", "broken").header("Authorization", owner))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ROOT)).andExpect(status().isUnauthorized());
        verify(gms, never()).chat(anyString());
    }

    @Test
    void preservesEditedAnalysisAndRestrictsDeletedSourcesUntilRestored() throws Exception {
        troubleshooting(625, 612, "남은 포트폴리오", "시간 초과에 대비합니다.");
        String withSecondCandidate = ANALYSIS.replace(
                "{\"troubleshootingId\":\"623\",\"reason\":\"삭제된 기록\"}",
                "{\"troubleshootingId\":\"625\",\"reason\":\"611의 변경 내용을 참고했습니다.\"}");
        when(gms.chat(anyString())).thenReturn(withSecondCandidate);
        db.update("UPDATE troubleshootings SET resolution_note = ? WHERE id = 621", "password=demo-credential-value");
        mvc.perform(get(ROOT).param("weekStart", WEEK).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.generatedAt").doesNotExist());
        verify(gms, never()).chat(anyString());
        mvc.perform(post(ROOT + "/generate").param("weekStart", WEEK).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.stale").value(false))
                .andExpect(jsonPath("$.data.analysis.portfolioCandidates.length()").value(2))
                .andExpect(jsonPath("$.data.analysis.portfolioCandidates[0].troubleshootingId").value("621"));
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gms).chat(prompt.capture());
        assertTrue(prompt.getValue().contains("재시도를 제한합니다."));
        for (String omitted : new String[]{"demo-credential-value", "raw-source-code", "부모가 삭제된", "타인 링크"}) {
            assertFalse(prompt.getValue().contains(omitted));
        }
        mvc.perform(get(ROOT).header("Authorization", other))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.analysis").doesNotExist());
        mvc.perform(get(ROOT).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.modelName").value("mock-model"));
        mvc.perform(post(ROOT + "/generate").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.analysis.activitySummary").isString());
        verify(gms, times(1)).chat(anyString());

        when(gms.chat(anyString())).thenThrow(new IllegalStateException("mock failure"));
        mvc.perform(post(ROOT + "/regenerate").header("Authorization", owner)).andExpect(status().isBadGateway());
        mvc.perform(get(ROOT).header("Authorization", owner))
                .andExpect(jsonPath("$.data.analysis.activitySummary").value("주간 오류와 재시도 개선을 기록했습니다."));

        mvc.perform(put("/api/troubleshootings/621").header("Authorization", owner)
                        .contentType("application/json")
                        .content("""
                                {"title":"분석 가능한 재시도 기록","improvementReason":"WHY 변경"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(get(ROOT).header("Authorization", owner)).andExpect(jsonPath("$.data.stale").value(true))
                .andExpect(jsonPath("$.data.analysis.activitySummary").value("주간 오류와 재시도 개선을 기록했습니다."))
                .andExpect(jsonPath("$.data.analysisRestriction").doesNotExist())
                .andExpect(jsonPath("$.data.generatedAt").value("2026-12-23T12:00:00"))
                .andExpect(jsonPath("$.data.modelName").value("mock-model"));
        verify(gms, times(2)).chat(anyString());
        doReturn(withSecondCandidate.replace("주간 오류와 재시도 개선을 기록했습니다.", "새 분석 결과"))
                .when(gms).chat(anyString());
        mvc.perform(post(ROOT + "/regenerate").header("Authorization", owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stale").value(false))
                .andExpect(jsonPath("$.data.analysis.activitySummary").value("새 분석 결과"));

        mvc.perform(delete("/api/errors/611").header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get("/api/troubleshootings/621").header("Authorization", owner)).andExpect(status().isNotFound());
        mvc.perform(get(ROOT).header("Authorization", owner)).andExpect(jsonPath("$.data.stale").value(true))
                .andExpect(jsonPath("$.data.analysis").doesNotExist())
                .andExpect(jsonPath("$.data.analysisRestriction").value("SOURCE_DELETED"))
                .andExpect(jsonPath("$.data.availableCandidates.length()").value(1))
                .andExpect(jsonPath("$.data.availableCandidates[0].troubleshootingId").value("625"))
                .andExpect(jsonPath("$.data.availableCandidates[0].title").value("남은 포트폴리오"))
                .andExpect(jsonPath("$.data.availableCandidates[0].reason").doesNotExist())
                .andExpect(jsonPath("$.data.statistics.troubleshootings").value(1));
        mvc.perform(post("/api/trash/ERROR/611/restore").header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get(ROOT).header("Authorization", owner))
                .andExpect(jsonPath("$.data.analysisRestriction").doesNotExist())
                .andExpect(jsonPath("$.data.analysis.activitySummary").value("새 분석 결과"));
        assertEquals(1, db.queryForObject("""
                SELECT COUNT(*) FROM weekly_growth_reports WHERE user_id = 601 AND week_start = '2026-12-21'
                """, Integer.class));
    }

    @Test
    void restrictsLegacyReportWithUnverifiableSourcesAndKeepsOnlyOwnedActiveCandidateTitles() throws Exception {
        db.update("""
                INSERT INTO weekly_growth_reports(user_id,week_start,week_end,statistics_snapshot,report_content,
                    evidence_snapshot,evidence_hash,model_name,generated_at)
                VALUES (601,'2026-12-21','2026-12-27','{}',?,'{"errors":[]}',?,'old-model','2026-12-22 12:00:00')
                """, ANALYSIS, "0".repeat(64));
        mvc.perform(get(ROOT).header("Authorization", owner))
                .andExpect(jsonPath("$.data.analysis").doesNotExist())
                .andExpect(jsonPath("$.data.analysisRestriction").value("LEGACY_EVIDENCE"))
                .andExpect(jsonPath("$.data.availableCandidates.length()").value(1))
                .andExpect(jsonPath("$.data.availableCandidates[0].title").value("분석 가능한 재시도 기록"))
                .andExpect(jsonPath("$.data.modelName").value("old-model"));
        verify(gms, never()).chat(anyString());
    }

    @Test
    void combinesCanonicalLanguageVariantsWithoutChangingSeparateLanguagesOrTypos() throws Exception {
        for (long id : new long[]{630, 631, 632}) error(id, 601, "2026-12-23 12:00:00", "UNSOLVED");
        db.update("UPDATE error_records SET language = ' javascript ' WHERE id = 630");
        db.update("UPDATE error_records SET language = 'JAVASCRIPT' WHERE id = 631");
        db.update("UPDATE error_records SET language = 'JavaScriptt' WHERE id = 632");
        mvc.perform(get(ROOT + "/statistics").header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.languages.length()").value(3))
                .andExpect(jsonPath("$.data.languages[0].name").value("Java"))
                .andExpect(jsonPath("$.data.languages[1].name").value("JavaScript"))
                .andExpect(jsonPath("$.data.languages[1].count").value(2))
                .andExpect(jsonPath("$.data.languages[2].name").value("JavaScriptt"));
        assertEquals(" javascript ", db.queryForObject("SELECT language FROM error_records WHERE id=630", String.class));
    }

    @Test
    void returnsInsufficientDataWithoutCallingGms() throws Exception {
        mvc.perform(post(ROOT + "/generate").header("Authorization", empty))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.insufficientData").value(true))
                .andExpect(jsonPath("$.data.evidenceRecordCount").value(0));
        verify(gms, never()).chat(anyString());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM weekly_growth_reports WHERE user_id = 603", Integer.class));
    }

    @Test
    void excludesClearlyMeaninglessRecordsFromAiEvidenceEvenWhenTheyCountAsActivity() throws Exception {
        error(635, 603, "2026-12-22 12:00:00", "UNSOLVED");
        error(636, 603, "2026-12-22 12:00:00", "UNSOLVED");
        db.update("UPDATE error_records SET title = 'ㄱㄱㄱ' WHERE id IN (635,636)");
        troubleshooting(637, 635, "의미 있는 제목", "qwerqwer");
        mvc.perform(post(ROOT + "/generate").header("Authorization", empty))
                .andExpect(jsonPath("$.data.statistics.newErrors").value(2))
                .andExpect(jsonPath("$.data.insufficientData").value(true))
                .andExpect(jsonPath("$.data.evidenceRecordCount").value(0));
        verify(gms, never()).chat(anyString());
    }

    @Test
    void rejectsOverlappingGenerationAndDoesNotSaveIfEvidenceChangesDuringAnalysis() throws Exception {
        doAnswer(call -> {
            mvc.perform(post(ROOT + "/generate").header("Authorization", owner))
                    .andExpect(status().isConflict());
            mvc.perform(delete("/api/troubleshootings/621").header("Authorization", owner))
                    .andExpect(status().isOk());
            return ANALYSIS;
        }).when(gms).chat(anyString());

        mvc.perform(post(ROOT + "/generate").header("Authorization", owner))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.success").value(false));
        verify(gms, times(1)).chat(anyString());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM weekly_growth_reports WHERE user_id = 601", Integer.class));
    }

    private void updateStatus(long id, String status) throws Exception {
        mvc.perform(patch("/api/errors/" + id + "/status").header("Authorization", owner)
                        .contentType("application/json").content("{\"status\":\"" + status + "\"}"))
                .andExpect(status().isOk());
    }

    private void error(long id, long user, String created, String status) {
        db.update("""
                INSERT INTO error_records(id,user_id,title,language,framework,error_message,code_snippet,created_at,status)
                VALUES (?,?,'연결 오류','Java','Spring','오류','raw-source-code',?,?)
                """, id, user, created, status);
    }

    private void troubleshooting(long id, long error, String title, String why) {
        db.update("""
                INSERT INTO troubleshootings(id,error_record_id,title,improvement_reason,original_code,created_at)
                VALUES (?,?,?,?,'raw-source-code','2026-12-23 03:00:00')
                """, id, error, title, why);
    }
}
