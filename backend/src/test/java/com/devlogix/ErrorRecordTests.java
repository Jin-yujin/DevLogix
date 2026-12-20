
package com.devlogix;

import com.devlogix.auth.security.JwtService;
import org.springframework.test.context.jdbc.Sql;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class ErrorRecordTests extends AuthTestConfig {

    @Autowired
    private JwtService jwt;

    private String token;
    private String otherToken;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;
    private String email;
    private String otherEmail;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        email = UUID.randomUUID() + "@test.example";
        otherEmail = UUID.randomUUID() + "@test.example";

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, UUID.randomUUID().toString(), "TestUser");

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                otherEmail, UUID.randomUUID().toString(), "OtherUser");

        token = bearer(email);
        otherToken = bearer(otherEmail);
    }

    @Test
    void crudTest() throws Exception {

        // 1. 에러 등록 테스트
        mockMvc.perform(post("/api/errors")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                            {
                                "title": "NullPointerException",
                                "language": "Java",
                                "framework": "Spring Boot",
                                "errorMessage": "Object is null",
                                "codeSnippet": "user.getName()"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title")
                        .value("NullPointerException"));

        Long id = jdbcTemplate.queryForObject("""
                SELECT e.id
                FROM error_records e
                JOIN users u ON e.user_id = u.id
                WHERE u.email = ?
                  AND e.title = 'NullPointerException'
                """, Long.class, email);

        // 2. 에러 목록 조회 테스트
        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title")
                        .value("NullPointerException"));

        // 3. 에러 검색 및 필터링 테스트
        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("keyword", "NullPointer")
                        .param("language", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        // 4. 상세 조회 테스트
        mockMvc.perform(get("/api/errors/{id}", id)
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.language").value("Java"));

        // 5. 다른 사용자의 기록 접근 차단 테스트
        mockMvc.perform(get("/api/errors/{id}", id)
                        .header("Authorization", otherToken))
                .andExpect(status().isNotFound());

        // 6. 에러 수정 테스트
        mockMvc.perform(put("/api/errors/{id}", id)
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                            {
                                "title": "Updated Error",
                                "language": "Java",
                                "framework": "Spring Boot",
                                "errorMessage": "Updated message",
                                "codeSnippet": "if(user != null) {}"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title")
                        .value("Updated Error"));

        // 7. 해결 상태 변경 테스트
        mockMvc.perform(patch("/api/errors/{id}/status", id)
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                            {
                                "status": "SOLVED"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLVED"));

        // 8. 에러 삭제 테스트
        mockMvc.perform(delete("/api/errors/{id}", id)
                        .header("Authorization", token))
                .andExpect(status().isOk());

        // 9. 삭제 결과 확인
        mockMvc.perform(get("/api/errors/{id}", id)
                        .header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void ownershipFiltersAndCascade() throws Exception {
        String body = """
                {"title":"timeout","language":"Java","errorMessage":"read failed","userId":-1}
                """;
        mockMvc.perform(post("/api/errors").header("Authorization", token)
                        .contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.status").value("UNSOLVED"));
        Long id = jdbcTemplate.queryForObject("SELECT id FROM error_records WHERE title='timeout'", Long.class);
        String path = "/api/errors/" + id;
        mockMvc.perform(get("/api/errors").header("Authorization", otherToken))
                .andExpect(jsonPath("$.data.length()").value(0));
        for (var req : java.util.List.of(put(path).content(body), delete(path),
                patch(path + "/status").content("{\"status\":\"SOLVED\"}"))) {
            mockMvc.perform(req.header("Authorization", otherToken).contentType("application/json"))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.success").value(false));
        }
        mockMvc.perform(get("/api/errors").header("Authorization", token)
                        .param("keyword", "failed").param("language", "Java").param("status", "UNSOLVED"))
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/errors").header("Authorization", token).param("status", "SOLVED"))
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(post(path + "/troubleshootings").header("Authorization", token)
                        .contentType("application/json").content("{\"title\":\"test\",\"improvementReason\":\"why\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.errorRecordId").value(id));
        jdbcTemplate.update("INSERT INTO ai_analyses(error_record_id, root_cause, explanation, solution) VALUES (?, 'a','b','c')", id);
        mockMvc.perform(delete(path).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM troubleshootings WHERE error_record_id=?", Integer.class, id));
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_analyses WHERE error_record_id=?", Integer.class, id));
    }

    @Test
    void invalidRequestsAndMissingJwt() throws Exception {
        String path = "/api/errors/1";
        for (var req : java.util.List.of(get("/api/errors"), post("/api/errors"), get(path),
                put(path), delete(path), patch(path + "/status"), post(path + "/analyze"), get(path + "/analyses"))) {
            mockMvc.perform(req).andExpect(status().isUnauthorized());
        }
        for (var req : java.util.List.of(get("/api/errors/abc"), get("/api/errors/0"),
                get("/api/errors").param("status", "INVALID"), post("/api/errors").content("{}"),
                patch(path + "/status").content("{\"status\":\"INVALID\"}"))) {
            mockMvc.perform(req.header("Authorization", token).contentType("application/json"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        }
    }

    private String bearer(String address) {
        Long id = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, address);
        return "Bearer " + jwt.issue(id);
    }
}
