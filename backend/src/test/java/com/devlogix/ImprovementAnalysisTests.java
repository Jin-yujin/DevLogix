package com.devlogix;

import com.devlogix.ai.GmsClient;
import com.devlogix.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class ImprovementAnalysisTests extends AuthTestConfig {
    private static final String RESPONSE = """
            {
              "hasEvidence":true,
              "summary":"입력 검증을 추가했습니다.",
              "stability":"잘못된 입력을 조기에 차단합니다.",
              "performance":"측정 자료가 없어 성능 효과는 판단할 수 없습니다.",
              "maintainability":"검증 조건이 한 곳에 모였습니다.",
              "considerations":"기존 입력 사례를 회귀 테스트해야 합니다.",
              "suggestedEffect":"잘못된 입력을 저장 전에 검증하도록 개선했습니다."
            }
            """;

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate db;
    @Autowired JsonMapper mapper;
    @MockitoBean GmsClient gmsClient;

    private Long ownErrorId;
    private Long otherErrorId;
    private String ownerToken;
    private String otherToken;

    @BeforeEach
    void setUp() {
        insertUser(301L);
        insertUser(302L);
        ownErrorId = insertError(301L, "오류 상세를 참고해 주세요.");
        otherErrorId = insertError(302L, "다른 사용자의 기록입니다.");
        ownerToken = bearer(301L);
        otherToken = bearer(302L);

        when(gmsClient.getModel()).thenReturn("gpt-4o-mini");
        when(gmsClient.chat(anyString())).thenReturn(RESPONSE);
    }

    @Test
    void returnsStructuredAnalysisWithoutPersistingIt() throws Exception {
        mvc.perform(post(path(ownErrorId))
                        .header("Authorization", ownerToken)
                        .contentType("application/json")
                        .content(request("return oldValue;", "return newValue;")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary").value("입력 검증을 추가했습니다."))
                .andExpect(jsonPath("$.data.performance")
                        .value("측정 자료가 없어 성능 효과는 판단할 수 없습니다."))
                .andExpect(jsonPath("$.data.suggestedEffect")
                        .value("잘못된 입력을 저장 전에 검증하도록 개선했습니다."));

        var prompt = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(gmsClient).chat(prompt.capture());
        assertTrue(prompt.getValue().contains("return oldValue;"));
        assertTrue(prompt.getValue().contains("return newValue;"));
        assertEquals(0, count("SELECT COUNT(*) FROM ai_analyses WHERE error_record_id = ?", ownErrorId));
        assertEquals(0, count("SELECT COUNT(*) FROM troubleshootings WHERE error_record_id = ?", ownErrorId));
    }

    @Test
    void includesMultipleErrorDetailsInOrder() throws Exception {
        db.update("""
                INSERT INTO error_details
                    (error_record_id, file_path, error_message, code_snippet, sort_order)
                VALUES (?, ?, ?, ?, ?), (?, ?, ?, ?, ?)
                """, ownErrorId, "src/second.js", "second error", "second()", 1,
                ownErrorId, "src/first.js", "first error", "first()", 0);

        mvc.perform(post(path(ownErrorId))
                        .header("Authorization", ownerToken)
                        .contentType("application/json")
                        .content(request("before()", "after()")))
                .andExpect(status().isOk());

        var prompt = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(gmsClient).chat(prompt.capture());
        String value = prompt.getValue();
        assertTrue(value.indexOf("src/first.js") < value.indexOf("src/second.js"));
        assertTrue(value.contains("first error"));
        assertTrue(value.contains("second error"));
    }

    @Test
    void rejectsUnauthenticatedAndForeignErrorAccessBeforeCallingGms() throws Exception {
        mvc.perform(post(path(ownErrorId))
                        .contentType("application/json")
                        .content(request("before()", "after()")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path(ownErrorId))
                        .header("Authorization", otherToken)
                        .contentType("application/json")
                        .content(request("before()", "after()")))
                .andExpect(status().isNotFound());
        mvc.perform(post(path(otherErrorId))
                        .header("Authorization", ownerToken)
                        .contentType("application/json")
                        .content(request("before()", "after()")))
                .andExpect(status().isNotFound());
        verify(gmsClient, never()).chat(anyString());
    }

    @Test
    void rejectsMissingOrUnchangedCodeAndSensitiveValues() throws Exception {
        for (String body : new String[]{
                request("", "after()"),
                request("same()", "same()"),
                request("  same(); ", "same();"),
                request("ㄱㄴㄷ", "ㅏㅓㅗ"),
                request("asdfasdf", "qwerqwer"),
                request("aaaa", "aaaaa"),
                request("before()", "after()").replace("잘못된 입력을 사전에 처리합니다.", "ㄱㄱㄱ"),
                request("before()", "after()").replace("잘못된 입력을 사전에 처리합니다.", "   "),
                request("const api_key = 'private-value';", "after()")
        }) {
            mvc.perform(post(path(ownErrorId))
                            .header("Authorization", ownerToken)
                            .contentType("application/json")
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }
        verify(gmsClient, never()).chat(anyString());
    }

    @Test
    void acceptsShortSqlSettingsCommandsAndPseudocodeWithoutMakingUpARecommendation() throws Exception {
        when(gmsClient.chat(anyString())).thenReturn("""
                {"hasEvidence":false,"suggestedEffect":"근거 없는 추천"}
                """);
        for (String[] change : new String[][]{
                {"SELECT 0", "SELECT 1"}, {"enabled=false", "enabled=true"}, {"exit 1", "exit 0"}, {"x", "y"}
        }) {
            mvc.perform(post(path(ownErrorId)).header("Authorization", ownerToken)
                            .contentType("application/json").content(request(change[0], change[1])))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.summary").value("실제 개선을 판단할 근거가 부족합니다."))
                    .andExpect(jsonPath("$.data.suggestedEffect").value(""));
        }
        verify(gmsClient, times(4)).chat(anyString());
    }
    @Test
    void mapsMissingKeyTimeoutAndInvalidJsonToGatewayError() throws Exception {
        when(gmsClient.chat(anyString()))
                .thenThrow(new IllegalStateException("missing key"))
                .thenThrow(new IllegalStateException("timeout"))
                .thenReturn("not-json");

        for (int attempt = 0; attempt < 3; attempt++) {
            mvc.perform(post(path(ownErrorId))
                            .header("Authorization", ownerToken)
                            .contentType("application/json")
                            .content(request("before()", "after()")))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.message").value("AI 분석에 실패했습니다."));
        }
        assertEquals(0, count("SELECT COUNT(*) FROM ai_analyses WHERE error_record_id = ?", ownErrorId));
    }

    @Test
    void regularTroubleshootingSaveStillWorksAfterAnalysisFailure() throws Exception {
        when(gmsClient.chat(anyString())).thenThrow(new IllegalStateException("upstream"));
        mvc.perform(post(path(ownErrorId))
                        .header("Authorization", ownerToken)
                        .contentType("application/json")
                        .content(request("before()", "after()")))
                .andExpect(status().isBadGateway());

        mvc.perform(post("/api/errors/" + ownErrorId + "/troubleshootings")
                        .header("Authorization", ownerToken)
                        .contentType("application/json")
                        .content("""
                                {"title":"수정 기록","improvementReason":"WHY"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.improvementReason").value("WHY"));
    }

    @Test
    void savesRealPreviewAndKeepsItWhenInputsChange() throws Exception {
        var input = mapper.readTree(request("before()", "after()")).deepCopy();
        var result = mvc.perform(post(path(ownErrorId)).header("Authorization", ownerToken)
                        .contentType("application/json").content(mapper.writeValueAsString(input)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.analysisProof").isString())
                .andReturn();
        var analysis = (tools.jackson.databind.node.ObjectNode) mapper.readTree(
                result.getResponse().getContentAsByteArray()).path("data");
        var payload = (tools.jackson.databind.node.ObjectNode) input;
        payload.put("title", "수정 기록");
        payload.put("improvementEffect", "직접 확인");
        payload.set("improvementAnalysis", analysis);
        String root = "/api/errors/" + ownErrorId + "/troubleshootings";

        var changed = payload.deepCopy().put("improvedCode", "different()");
        mvc.perform(post(root).header("Authorization", ownerToken).contentType("application/json")
                        .content(mapper.writeValueAsString(changed)))
                .andExpect(status().isConflict());
        var forged = payload.deepCopy();
        ((tools.jackson.databind.node.ObjectNode) forged.path("improvementAnalysis")).put("summary", "위조한 결과");
        mvc.perform(post(root).header("Authorization", ownerToken).contentType("application/json")
                        .content(mapper.writeValueAsString(forged)))
                .andExpect(status().isBadRequest());
        assertEquals(0, count("SELECT COUNT(*) FROM troubleshootings WHERE error_record_id = ?", ownErrorId));

        var created = mvc.perform(post(root).header("Authorization", ownerToken).contentType("application/json")
                        .content(mapper.writeValueAsString(payload)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.improvementAnalysis.stale").value(false))
                .andExpect(jsonPath("$.data.improvementAnalysis.modelName").value("gpt-4o-mini"))
                .andExpect(jsonPath("$.data.improvementAnalysis.analysisProof").doesNotExist())
                .andExpect(jsonPath("$.data.improvementEffect").value("직접 확인"))
                .andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsByteArray()).at("/data/id").asLong();
        String detail = "/api/troubleshootings/" + id;
        mvc.perform(get(detail).header("Authorization", otherToken)).andExpect(status().isNotFound());
        mvc.perform(get(detail).header("Authorization", ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.improvementAnalysis.summary")
                        .value("입력 검증을 추가했습니다."));

        payload.remove("improvementAnalysis");
        payload.put("improvementReason", "새로운 WHY");
        mvc.perform(put(detail).header("Authorization", ownerToken).contentType("application/json")
                        .content(mapper.writeValueAsString(payload)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.improvementAnalysis.stale").value(true))
                .andExpect(jsonPath("$.data.improvementAnalysis.inputSnapshot.improvementReason")
                        .value("잘못된 입력을 사전에 처리합니다."))
                .andExpect(jsonPath("$.data.improvementReason").value("새로운 WHY"));
        assertEquals(1, count("SELECT COUNT(*) FROM troubleshooting_improvement_analyses WHERE troubleshooting_id = ?", id));
        verify(gmsClient, times(1)).chat(anyString());
    }

    private void insertUser(Long id) {
        db.update("INSERT INTO users (id, email, password, nickname) VALUES (?, ?, ?, ?)",
                id, UUID.randomUUID() + "@test.example", "hash", "Test");
    }

    private Long insertError(Long userId, String message) {
        db.update("""
                INSERT INTO error_records (user_id, title, language, error_message)
                VALUES (?, ?, ?, ?)
                """, userId, "통합 오류", "Java", message);
        return db.queryForObject("SELECT MAX(id) FROM error_records WHERE user_id = ?", Long.class, userId);
    }

    private String bearer(Long userId) {
        return "Bearer " + jwt.issue(userId);
    }

    private String path(Long errorId) {
        return "/api/errors/" + errorId + "/troubleshootings/improvement-analysis";
    }

    private String request(String before, String after) {
        return """
                {"originalCode":%s,"improvedCode":%s,
                 "resolutionNote":"재현 후 원인을 찾았습니다.",
                 "improvementReason":"잘못된 입력을 사전에 처리합니다."}
                """.formatted(json(before), json(after));
    }

    private String json(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private int count(String sql, Long errorId) {
        return db.queryForObject(sql, Integer.class, errorId);
    }
}
