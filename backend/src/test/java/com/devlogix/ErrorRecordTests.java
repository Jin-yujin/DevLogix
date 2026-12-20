
package com.devlogix;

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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class ErrorRecordTests {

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
                email, "test-only", "TestUser");

        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                otherEmail, "test-only", "OtherUser");
    }

    @Test
    void crudTest() throws Exception {

        // 1. 에러 등록 테스트
        mockMvc.perform(post("/api/errors")
                        .with(user(email))
                        .with(csrf())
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
                .andExpect(jsonPath("$.title")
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
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title")
                        .value("NullPointerException"));

        // 3. 에러 검색 및 필터링 테스트
        mockMvc.perform(get("/api/errors")
                        .with(user(email))
                        .param("keyword", "NullPointer")
                        .param("language", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 4. 상세 조회 테스트
        mockMvc.perform(get("/api/errors/{id}", id)
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("Java"));

        // 5. 다른 사용자의 기록 접근 차단 테스트
        mockMvc.perform(get("/api/errors/{id}", id)
                        .with(user(otherEmail)))
                .andExpect(status().isNotFound());

        // 6. 에러 수정 테스트
        mockMvc.perform(put("/api/errors/{id}", id)
                        .with(user(email))
                        .with(csrf())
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
                .andExpect(jsonPath("$.title")
                        .value("Updated Error"));

        // 7. 해결 상태 변경 테스트
        mockMvc.perform(patch("/api/errors/{id}/status", id)
                        .with(user(email))
                        .with(csrf())
                        .contentType("application/json")
                        .content("""
                            {
                                "status": "SOLVED"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLVED"));

        // 8. 에러 삭제 테스트
        mockMvc.perform(delete("/api/errors/{id}", id)
                        .with(user(email))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // 9. 삭제 결과 확인
        mockMvc.perform(get("/api/errors/{id}", id)
                        .with(user(email)))
                .andExpect(status().isNotFound());
    }
}
