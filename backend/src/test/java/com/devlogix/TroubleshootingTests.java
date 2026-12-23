package com.devlogix;

import com.devlogix.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql("/troubleshooting.sql")
class TroubleshootingTests extends AuthTestConfig {
    private static final String ROOT = "/api/troubleshootings";
    private static final String ERROR = "/api/errors/101/troubleshootings";
    private static final String BODY = """
            {"title":"재시도 제한","improvementReason":"중복 방지","resolutionNote":"로그 확인",
             "originalCode":"  before();","improvedCode":"  after();","improvementEffect":"호출 감소",
             "otherMemo":"추가 메모"}
            """;

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    private String owner;
    private String other;

    @BeforeEach
    void setup() {
        owner = "Bearer " + jwt.issue(101L);
        other = "Bearer " + jwt.issue(102L);
        for (int id : new int[]{101, 102, 103}) {
            db.update("INSERT INTO users(id,email,password,nickname) VALUES (?,?,?,?)",
                    id, id + "@example.com", UUID.randomUUID().toString(), "테스트");
            db.update("INSERT INTO error_records(id,user_id,title,language,error_message) VALUES (?,?,?,?,?)",
                    id, id == 103 ? 101 : id, "연결 오류", "Java", "timeout");
        }
    }

    private MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String content) {
        return request.contentType("application/json").content(content);
    }

    private String create() throws Exception {
        var result = mvc.perform(body(post(ERROR), BODY).header("Authorization", owner))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isFavorite").value(false))
                .andExpect(jsonPath("$.data.errorTitle").value("연결 오류"))
                .andReturn();
        return ROOT + "/" + json.readTree(result.getResponse().getContentAsByteArray()).at("/data/id").asLong();
    }

    @Test
    void createReadUpdateDelete() throws Exception {
        String path = create();
        mvc.perform(get(path).header("Authorization", owner)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalCode").value("  before();"))
                .andExpect(jsonPath("$.data.improvedCode").value("  after();"))
                .andExpect(jsonPath("$.data.improvementReason").value("중복 방지"))
                .andExpect(jsonPath("$.data.otherMemo").value("추가 메모"));
        setFavorite(path, true);
        mvc.perform(body(put(path), """
                {"title":"수정","improvementReason":"WHY","otherMemo":"수정 메모","errorRecordId":102,"userId":102,
                 "isFavorite":false,"createdAt":"2000-01-01"}
                """).header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("수정"))
                .andExpect(jsonPath("$.data.otherMemo").value("수정 메모"))
                .andExpect(jsonPath("$.data.errorRecordId").value(101))
                .andExpect(jsonPath("$.data.isFavorite").value(true));
        mvc.perform(delete(path).header("Authorization", owner)).andExpect(status().isOk());
        mvc.perform(get(path).header("Authorization", owner)).andExpect(status().isNotFound());
        assertEquals("UNSOLVED", db.queryForObject("SELECT status FROM error_records WHERE id=101", String.class));
    }

    private void setFavorite(String path, boolean state) throws Exception {
        mvc.perform(body(patch(path + "/favorite"), "{\"isFavorite\":" + state + "}").header("Authorization", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.isFavorite").value(state));
    }

    private void count(String path, String token, int size) throws Exception {
        mvc.perform(get(path).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(size));
    }

    @Test
    void scopedListsAndIdempotentFavorite() throws Exception {
        String path = create();
        mvc.perform(body(post("/api/errors/103/troubleshootings"), BODY).header("Authorization", owner))
                .andExpect(status().isCreated());
        setFavorite(path, true);
        setFavorite(path, true);
        count(ROOT, owner, 2);
        count(ERROR, owner, 1);
        count(ROOT, other, 0);
        count(ROOT + "/favorites", owner, 1);
        count(ROOT + "/favorites", other, 0);
        setFavorite(path, false);
        count(ROOT + "/favorites", owner, 0);
    }

    @Test
    void foreignAndMissingRecords() throws Exception {
        String path = create();
        for (String target : new String[]{path, ROOT + "/99999"}) {
            for (var req : new MockHttpServletRequestBuilder[]{get(target), body(put(target), BODY),
                    body(patch(target + "/favorite"), "{\"isFavorite\":true}"), delete(target)}) {
                mvc.perform(req.header("Authorization", other)).andExpect(status().isNotFound())
                        .andExpect(jsonPath("$.success").value(false));
            }
        }
        for (String target : new String[]{ERROR, "/api/errors/99999/troubleshootings"}) {
            mvc.perform(get(target).header("Authorization", other)).andExpect(status().isNotFound());
            mvc.perform(body(post(target), BODY).header("Authorization", other)).andExpect(status().isNotFound());
        }
        count(ROOT, owner, 1);
        count(ROOT + "/favorites", owner, 0);
    }

    @Test
    void unauthorized() throws Exception {
        for (var req : new MockHttpServletRequestBuilder[]{get(ROOT), get(ERROR), post(ERROR), get(ROOT + "/1"),
                put(ROOT + "/1"), delete(ROOT + "/1"), get(ROOT + "/favorites"), patch(ROOT + "/1/favorite")}) {
            mvc.perform(req).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void invalidInput() throws Exception {
        for (var data : new Object[]{Map.of(), Map.of("title", " ", "improvementReason", "why"),
                Map.of("title", "title", "improvementReason", "  "),
                Map.of("title", "a".repeat(201), "improvementReason", "why"),
        Map.of("title", "title", "improvementReason", "가".repeat(21846)),
        Map.of("title", "title", "improvementReason", "why", "otherMemo", "😀".repeat(5001))}) {
            mvc.perform(body(post(ERROR), json.writeValueAsString(data)).header("Authorization", owner))
                    .andExpect(status().isBadRequest());
        }
        for (String id : new String[]{"0", "-1", "abc", "9223372036854775808"}) {
            mvc.perform(get(ROOT + "/" + id).header("Authorization", owner)).andExpect(status().isBadRequest());
        }
        for (String data : new String[]{"{}", "{\"isFavorite\":\"true\"}", "{\"isFavorite\":null}"}) {
            mvc.perform(body(patch(ROOT + "/1/favorite"), data).header("Authorization", owner))
                    .andExpect(status().isBadRequest());
        }
    }
}
