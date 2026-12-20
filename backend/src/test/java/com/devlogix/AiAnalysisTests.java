package com.devlogix;

import com.devlogix.ai.GmsClient;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AiAnalysisTests {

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

        email = UUID.randomUUID() + "@test.com";
        otherEmail = UUID.randomUUID() + "@test.com";

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, "test-only", "TestUser");

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                otherEmail, "test-only", "OtherUser");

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
                                .with(user(email))
                                .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.rootCause")
                        .value("객체가 null입니다."))
                .andExpect(jsonPath("$.modelName")
                        .value("gpt-4o-mini"));


        // 2. AI 재분석
        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .with(user(email))
                                .with(csrf()))
                .andExpect(status().isCreated());


        // 3. 분석 이력 조회
        mockMvc.perform(
                        get("/api/errors/{id}/analyses", errorId)
                                .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rootCause")
                        .value("객체가 null입니다."));


        // 4. 다른 회원의 분석 이력 접근 차단
        mockMvc.perform(
                        get("/api/errors/{id}/analyses", errorId)
                                .with(user(otherEmail)))
                .andExpect(status().isNotFound());


        // 5. 다른 회원의 에러 분석 요청 차단
        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .with(user(otherEmail))
                                .with(csrf()))
                .andExpect(status().isNotFound());


        // 6. 잘못된 AI 응답 처리
        when(gmsClient.chat(anyString()))
                .thenReturn("잘못된 JSON 응답");

        mockMvc.perform(
                        post("/api/errors/{id}/analyze", errorId)
                                .with(user(email))
                                .with(csrf()))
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
}