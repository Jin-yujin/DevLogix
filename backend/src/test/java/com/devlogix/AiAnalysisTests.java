package com.devlogix;

import com.devlogix.ai.GmsClient;
import com.devlogix.auth.security.JwtService;
import org.springframework.test.context.jdbc.Sql;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class AiAnalysisTests extends AuthTestConfig {

    @Autowired
    private JwtService jwt;

    private String token;
    private String otherToken;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private GmsClient gmsClient;

    private MockMvc mockMvc;

    private String email;
    private String otherEmail;
    private Long errorId;


    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        email = UUID.randomUUID() + "@test.example";
        otherEmail = UUID.randomUUID() + "@test.com";

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, UUID.randomUUID().toString(), "TestUser");

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                otherEmail, UUID.randomUUID().toString(), "OtherUser");

        token = bearer(email);
        otherToken = bearer(otherEmail);

        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?",
                Long.class, email);

        jdbcTemplate.update("""
                INSERT INTO error_records (
                    user_id, title, language,
                    framework, error_message, code_snippet
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                userId,
                "NullPointerException",
                "Java",
                "Spring Boot",
                "Object is null",
                "user.getName();");

        errorId = jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE user_id = ?",
                Long.class, userId);

        when(gmsClient.getModel())
                .thenReturn("gpt-4o-mini");

        when(gmsClient.chat(anyString()))
                .thenReturn("""
                        {
                            "rootCause": "객체가 null입니다.",
                            "explanation": "초기화되지 않은 객체에 접근했습니다.",
                            "solution": "객체를 초기화하고 null 여부를 확인하세요.",
                            "suggestedCode": "if (user != null) {}"
                        }
                        """);
    }


    @Test
    void analysisTest() throws Exception {

        // 1. AI 에러 분석 및 저장
        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.rootCause")
                        .value("객체가 null입니다."))
                .andExpect(jsonPath("$.data.modelName")
                        .value("gpt-4o-mini"));


        // 2. AI 재분석
        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .header("Authorization", token))
                .andExpect(status().isCreated());


        // 3. 분석 이력 조회
        mockMvc.perform(
                        get("/api/errors/{id}/analyses", errorId)
                                .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].rootCause")
                        .value("객체가 null입니다."));


        // 4. 다른 회원의 분석 이력 접근 차단
        mockMvc.perform(
                        get("/api/errors/{id}/analyses", errorId)
                                .header("Authorization", otherToken))
                .andExpect(status().isNotFound());


        // 5. 다른 회원의 에러 분석 요청 차단
        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .header("Authorization", otherToken))
                .andExpect(status().isNotFound());


        // 6. 잘못된 AI 응답 처리
        when(gmsClient.chat(anyString()))
                .thenReturn("잘못된 JSON 응답");

        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .header("Authorization", token))
                .andExpect(status().isBadGateway());


        // 7. 실제 DB 저장 개수 확인
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM ai_analyses
                WHERE error_record_id = ?
                """,
                Integer.class, errorId);

        assertEquals(2, count.intValue());

        verify(gmsClient, times(3)).chat(anyString());
    }

    @Test
    void optionalSuggestedCodeAndDeletionDuringAnalysis() throws Exception {
        String content = """
                {"rootCause":"원인","explanation":"설명","solution":"설정 확인","suggestedCode":null}
                """;
        when(gmsClient.chat(anyString())).thenReturn(content).thenAnswer(invocation -> {
            jdbcTemplate.update("DELETE FROM error_records WHERE id = ?", errorId);
            return content;
        });
        mockMvc.perform(post("/api/errors/{id}/analyze", errorId).header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.errorRecordId").value(errorId))
                .andExpect(jsonPath("$.data.suggestedCode").doesNotExist());
        mockMvc.perform(post("/api/errors/{id}/analyze", errorId).header("Authorization", token))
                .andExpect(status().isNotFound());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_analyses WHERE error_record_id = ?", Integer.class, errorId));
    }

    @Test
    void rejectsSensitiveInputBeforeSending() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO error_details
                    (error_record_id, file_path, error_message, code_snippet, sort_order)
                VALUES (?, ?, ?, ?, ?)
                """, errorId, "src/auth.js", "auth error", "{\"api_key\":\"\"}", 0);
        mockMvc.perform(post("/api/errors/{id}/analyze", errorId).header("Authorization", token))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        verify(gmsClient, never()).chat(anyString());
    }

    @Test
    void includesAllDetailsInStableOrder() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO error_details
                    (error_record_id, file_path, error_message, code_snippet, sort_order)
                VALUES (?, ?, ?, ?, ?), (?, ?, ?, ?, ?), (?, ?, ?, ?, ?)
                """,
                errorId, "src/first.js", "first file failure", "firstCall()", 0,
                errorId, "src/second.js", "second file failure", "readResult()", 1,
                errorId, "src/third.js", "third file failure", "renderResult()", 2);

        mockMvc.perform(post("/api/errors/{id}/analyze", errorId).header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rootCause").value("객체가 null입니다."));

        var prompt = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(gmsClient).chat(prompt.capture());
        String value = prompt.getValue();
        assertTrue(value.indexOf("src/first.js") < value.indexOf("src/second.js"));
        assertTrue(value.indexOf("src/second.js") < value.indexOf("src/third.js"));
        assertTrue(value.contains("first file failure"));
        assertTrue(value.contains("second file failure"));
        assertTrue(value.contains("third file failure"));
        assertTrue(value.contains("firstCall()"));
        assertTrue(value.contains("readResult()"));
        assertTrue(value.contains("renderResult()"));
        assertTrue(value.contains("근본 원인과"));
        assertTrue(value.contains("파일 사이의 데이터 흐름"));
        assertTrue(value.contains("수정이 필요한 파일의 경로와 수정 방향"));
        assertTrue(value.contains("각 단계는 줄을 바꾸어 구분"));
        assertTrue(value.contains("API 응답 구조"));
    }

    @Test
    void normalizesMissingSuggestedCodeAndPreservesReadableSolutionLines() throws Exception {
        String solution = "1. 첫 번째 단계입니다.\n2. 다음 파일을 확인합니다.";
        for (String suggestedCode : new String[]{"null", "\"null\"", "\" Undefined \"", "\"\"", "\"   \""}) {
            when(gmsClient.chat(anyString())).thenReturn("""
                    {"rootCause":"원인","explanation":"첫 문장\\n둘째 문장",
                     "solution":"1. 첫 번째 단계입니다.\\n2. 다음 파일을 확인합니다.",
                     "suggestedCode":%s}
                    """.formatted(suggestedCode));

            mockMvc.perform(post("/api/errors/{id}/analyze", errorId)
                            .header("Authorization", token))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.data.suggestedCode").doesNotExist())
                    .andExpect(jsonPath("$.data.solution").value(solution));
        }

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_analyses WHERE error_record_id = ? AND suggested_code IS NOT NULL",
                Integer.class, errorId));
    }

    @Test
    void normalizesLegacyRecommendationWhenReadingWithoutChangingTheStoredRow() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO ai_analyses(error_record_id,root_cause,explanation,solution,suggested_code)
                VALUES (?,'원인','설명','해결',' undefined ')
                """, errorId);
        mockMvc.perform(get("/api/errors/{id}/analyses", errorId).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].suggestedCode").doesNotExist());
        assertEquals(" undefined ", jdbcTemplate.queryForObject(
                "SELECT suggested_code FROM ai_analyses WHERE error_record_id = ?", String.class, errorId));
    }

    @Test
    void keepsNullKeywordInsideSuggestedSourceCode() throws Exception {
        String source = "const value = null;\nreturn value;";
        when(gmsClient.chat(anyString())).thenReturn("""
                {"rootCause":"원인","explanation":"설명","solution":"1. 확인합니다.",
                 "suggestedCode":"const value = null;\\nreturn value;"}
                """);

        mockMvc.perform(post("/api/errors/{id}/analyze", errorId)
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.suggestedCode").value(source));
    }

    @Test
    void failuresDoNotSaveOrExposeUpstreamDetails() throws Exception {
        when(gmsClient.chat(anyString())).thenReturn("", "{}", "{\"rootCause\":23}",
                "{\"rootCause\":\"a\",\"solution\":\"b\",\"explanation\":\"c\"} trailing")
                .thenThrow(new IllegalStateException("upstream detail"));
        for (int n = 0; n < 5; n++) {
            mockMvc.perform(post("/api/errors/{id}/analyze", errorId).header("Authorization", token))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.message").value("AI 분석에 실패했습니다."));
        }
        mockMvc.perform(get("/api/errors/{id}/analyses", errorId).header("Authorization", token))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    private String bearer(String address) {
        Long id = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, address);
        return "Bearer " + jwt.issue(id);
    }
}
