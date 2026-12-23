package com.devlogix;

import com.devlogix.auth.security.JwtService;
import com.devlogix.controller.TestController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProductionDocsTests extends AuthTestConfig {
    @Autowired MockMvc mvc;
    @Autowired ApplicationContext context;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void docsAndTestEndpointsAreNotRegistered() throws Exception {
        assertTrue(context.getBeansOfType(TestController.class).isEmpty());
        String email = UUID.randomUUID() + "@test.example";
        jdbcTemplate.update(
                "INSERT INTO users (email, password, nickname) VALUES (?, ?, ?)",
                email, "test-hash", "Test");
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, email);
        String token = "Bearer " + jwt.issue(userId);
        for (String path : new String[]{"/swagger-ui.html", "/swagger-ui/index.html",
                "/v3/api-docs", "/v3/api-docs/swagger-config", "/api/test", "/api/test/response"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", token)).andExpect(status().isNotFound());
        }
    }
}
