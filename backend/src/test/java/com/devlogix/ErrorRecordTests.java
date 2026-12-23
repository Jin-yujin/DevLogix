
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
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.http.MediaType;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@Sql({"/troubleshooting.sql", "/ai-analysis.sql"})
class ErrorRecordTests extends AuthTestConfig {
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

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
    void imageAttachmentsAreValidatedPrivateAndSavedAtomicallyForBothRecordTypes() throws Exception {
        byte[] png = pngImage();
        MockPart errorRequest = jsonPart("request", """
                {"title":"이미지 에러","language":"Java","errorMessage":"문제"}
                """);
        var createdError = mockMvc.perform(multipart("/api/errors/with-images")
                        .file(new MockMultipartFile("images", "screen.png", "image/png", png))
                        .part(errorRequest)
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.images.length()").value(1))
                .andExpect(jsonPath("$.data.images[0].contentType").value("image/png"))
                .andReturn();
        Long errorId = jsonMapper.readTree(createdError.getResponse().getContentAsByteArray())
                .at("/data/id").asLong();
        Long errorImageId = jsonMapper.readTree(createdError.getResponse().getContentAsByteArray())
                .at("/data/images/0/id").asLong();

        mockMvc.perform(get("/api/images/{id}", errorImageId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")));
        mockMvc.perform(get("/api/images/{id}", errorImageId).header("Authorization", otherToken))
                .andExpect(status().isNotFound());

        MockPart troubleshootingRequest = jsonPart("request", """
                {"title":"이미지 해결","improvementReason":"근거","resolutionNote":"검증"}
                """);
        var createdTroubleshooting = mockMvc.perform(multipart(
                        "/api/errors/{errorId}/troubleshootings/with-images", errorId)
                        .file(new MockMultipartFile("images", "result.png", "image/png", png))
                        .part(troubleshootingRequest)
                        .header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.images.length()").value(1))
                .andReturn();
        Long troubleshootingId = jsonMapper.readTree(createdTroubleshooting.getResponse().getContentAsByteArray())
                .at("/data/id").asLong();
        Long troubleshootingImageId = jsonMapper.readTree(createdTroubleshooting.getResponse().getContentAsByteArray())
                .at("/data/images/0/id").asLong();
        mockMvc.perform(get("/api/images/{id}", troubleshootingImageId).header("Authorization", token))
                .andExpect(status().isOk());

        MockPart updateRequest = jsonPart("request", """
                {"title":"이미지 에러 수정","language":"Java","errorMessage":"문제"}
                """);
        MockPart retainedImages = jsonPart("keepImageIds", "[]");
        mockMvc.perform(multipart("/api/errors/{id}/with-images", errorId)
                        .part(updateRequest)
                        .part(retainedImages)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images.length()").value(0));
        mockMvc.perform(get("/api/images/{id}", errorImageId).header("Authorization", token))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/troubleshootings/{id}", troubleshootingId).header("Authorization", otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void imageUploadRejectsUnsupportedAndMismatchedFormats() throws Exception {
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, email);
        for (MockMultipartFile image : new MockMultipartFile[]{
                new MockMultipartFile("images", "unsafe.svg", "image/svg+xml", "<svg/>".getBytes()),
                new MockMultipartFile("images", "fake.png", "image/png", "not an image".getBytes()),
                new MockMultipartFile("images", "wrong.jpg", "image/jpeg", pngImage())
        }) {
            mockMvc.perform(multipart("/api/errors/with-images")
                            .file(image)
                            .part(jsonPart("request", """
                                    {"title":"형식 검사","language":"Java","errorMessage":"문제"}
                                    """))
                            .header("Authorization", token))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("잘못된 입력값입니다."));
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM error_records WHERE user_id = ?", Integer.class, userId));
        }

        var tooMany = multipart("/api/errors/with-images")
                .part(jsonPart("request", """
                        {"title":"이미지 개수 검사","language":"Java","errorMessage":"문제"}
                        """))
                .header("Authorization", token);
        for (int i = 0; i < 6; i++) {
            tooMany.file(new MockMultipartFile("images", "screen-" + i + ".png", "image/png", pngImage()));
        }
        mockMvc.perform(tooMany).andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/errors/with-images")
                        .file(new MockMultipartFile("images", "large.png", "image/png",
                                new byte[5 * 1024 * 1024 + 1]))
                        .part(jsonPart("request", """
                                {"title":"이미지 크기 검사","language":"Java","errorMessage":"문제"}
                                """))
                        .header("Authorization", token))
                .andExpect(status().isBadRequest());
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM image_attachments WHERE user_id = ?", Integer.class, userId));
    }

    private MockPart jsonPart(String name, String content) {
        MockPart part = new MockPart(name, content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        part.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return part;
    }

    private byte[] pngImage() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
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
                .andExpect(jsonPath("$.data.title").value("NullPointerException"))
                .andExpect(jsonPath("$.data.details.length()").value(1))
                .andExpect(jsonPath("$.data.details[0].errorMessage").value("Object is null"));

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
                .andExpect(jsonPath("$.data.language").value("Java"))
                .andExpect(jsonPath("$.data.details[0].sortOrder").value(0));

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
                .andExpect(jsonPath("$.data.title").value("Updated Error"))
                .andExpect(jsonPath("$.data.details.length()").value(1))
                .andExpect(jsonPath("$.data.errorMessage").value("Updated message"));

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
    void otherMemoIsOptionalEditableAndLimitedToFiveThousandCharacters() throws Exception {
        var result = mockMvc.perform(post("/api/errors")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {
                                  "title":"메모 테스트",
                                  "language":"Java",
                                  "errorMessage":"문제",
                                  "otherMemo":"첫 줄\\n두 번째 줄"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.otherMemo").value("첫 줄\n두 번째 줄"))
                .andReturn();
        Long id = jsonMapper.readTree(result.getResponse().getContentAsByteArray()).at("/data/id").asLong();

        mockMvc.perform(put("/api/errors/{id}", id)
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {"title":"메모 수정","language":"Java","errorMessage":"문제","otherMemo":"수정된 메모"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.otherMemo").value("수정된 메모"));

        mockMvc.perform(post("/api/errors")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {"title":"메모 제한","language":"Java","errorMessage":"문제","otherMemo":"%s"}
                                """.formatted("😀".repeat(5001))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownershipFiltersAndCascadeAfterPermanentDeletion() throws Exception {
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
        mockMvc.perform(get(path + "/analyses").header("Authorization", token))
                .andExpect(status().isNotFound());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM troubleshootings WHERE error_record_id=?", Integer.class, id));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_analyses WHERE error_record_id=?", Integer.class, id));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM error_details WHERE error_record_id=?", Integer.class, id));
        mockMvc.perform(delete("/api/trash/ERROR/" + id).header("Authorization", token))
                .andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM troubleshootings WHERE error_record_id=?", Integer.class, id));
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ai_analyses WHERE error_record_id=?", Integer.class, id));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM error_details WHERE error_record_id=?", Integer.class, id));
    }

    @Test
    void multipleDetailsAreOrderedSearchableAndReplacedTransactionally() throws Exception {
        String path = "/api/errors";
        mockMvc.perform(post(path).header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {
                                  "title": "multi-file issue",
                                  "language": "JavaScript",
                                  "details": [
                                    {"filePath":"src/first.js","errorMessage":"CHAIN failure in first","codeSnippet":"callNext()"},
                                    {"filePath":"src/second.js","errorMessage":"CHAIN failure in second","codeSnippet":"readValue()"}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.details.length()").value(2))
                .andExpect(jsonPath("$.data.details[0].sortOrder").value(0))
                .andExpect(jsonPath("$.data.details[1].sortOrder").value(1))
                .andExpect(jsonPath("$.data.errorMessage").value("CHAIN failure in first"));

        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE title = 'multi-file issue'", Long.class);
        assertEquals("callNext()", jdbcTemplate.queryForObject(
                "SELECT code_snippet FROM error_records WHERE id = ?", String.class, id));

        mockMvc.perform(get(path).header("Authorization", token).param("keyword", "CHAIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get(path).header("Authorization", token).param("keyword", "src/second.js"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get(path + "/{id}", id).header("Authorization", otherToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put(path + "/{id}", id).header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {
                                  "title": "multi-file issue",
                                  "language": "JavaScript",
                                  "details": [
                                    {"filePath":"src/replacement.js","errorMessage":"replacement","codeSnippet":"fixed()"}
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.details.length()").value(1))
                .andExpect(jsonPath("$.data.details[0].filePath").value("src/replacement.js"));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM error_details WHERE error_record_id = ?", Integer.class, id));
        assertEquals("replacement", jdbcTemplate.queryForObject(
                "SELECT error_message FROM error_records WHERE id = ?", String.class, id));

        for (String invalid : new String[]{
                "{\"title\":\"empty details\",\"language\":\"Java\",\"details\":[]}",
                "{\"title\":\"missing message\",\"language\":\"Java\",\"details\":[{\"filePath\":\"x.js\"}]}"
        }) {
            mockMvc.perform(post(path).header("Authorization", token)
                            .contentType("application/json").content(invalid))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void searchesEveryDetailCaseInsensitivelyAndTrimsKeywordWithOtherFilters() throws Exception {
        mockMvc.perform(post("/api/errors").header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {
                                  "title":"Distinct detail search",
                                  "language":"JavaScript",
                                  "details":[
                                    {"filePath":"src/first.js","errorMessage":"first-only marker","codeSnippet":"firstCode()"},
                                    {"filePath":"src/second.js","errorMessage":"second-only marker","codeSnippet":"secondCode()"},
                                    {"filePath":"src/third.js","errorMessage":"third-only marker","codeSnippet":"thirdCode()"}
                                  ]
                                }
                                """))
                .andExpect(status().isCreated());

        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE title = 'Distinct detail search'", Long.class);

        for (String keyword : new String[]{"  SECOND-ONLY MARKER  ", "  third-only marker  "}) {
            mockMvc.perform(get("/api/errors")
                            .header("Authorization", token)
                            .param("keyword", keyword)
                            .param("language", "JavaScript")
                            .param("status", "UNSOLVED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(1))
                    .andExpect(jsonPath("$.data[0].id").value(id));
        }

        mockMvc.perform(get("/api/errors")
                        .header("Authorization", otherToken)
                        .param("keyword", "third-only marker"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void searchesLegacyFlatErrorMessageWhenNoDetailsExist() throws Exception {
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, email);
        jdbcTemplate.update("""
                INSERT INTO error_records (user_id, title, language, error_message)
                VALUES (?, 'legacy search', 'Java', 'LegacyOnlyNeedle')
                """, userId);

        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("keyword", "  legacyonlyneedle  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].title").value("legacy search"));
    }

    @Test
    void keywordAndLanguageFiltersSupportCaseInsensitivePartialMatches() throws Exception {
        createSearchRecord("generic java record", "Java", "Spring Boot");
        createSearchRecord("generic javascript record", "JavaScript", "Vue");
        createSearchRecord("generic typescript record", "TypeScript", "Spring Security");

        assertKeywordCount("Java", 2);
        assertKeywordCount("javascript", 1);
        assertKeywordCount("javaScript", 1);
        assertKeywordCount("script", 2);
        assertKeywordCount("spring", 2);
        assertLanguageCount("java", 2);
        assertLanguageCount("javaScript", 1);
        assertLanguageCount("script", 2);
        assertLanguageCount("  Java  ", 2);
        assertLanguageCount("   ", 3);
        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("languageExact", "JavaScript"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].language").value("JavaScript"));

        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("keyword", "common")
                        .param("language", "  Java  ")
                        .param("status", "UNSOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        Long typescriptId = jdbcTemplate.queryForObject(
                "SELECT id FROM error_records WHERE title = 'generic typescript record'", Long.class);
        mockMvc.perform(patch("/api/errors/{id}/status", typescriptId)
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("{\"status\":\"SOLVED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("keyword", "common")
                        .param("language", "script")
                        .param("status", "SOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(typescriptId));
    }

    private void createSearchRecord(String title, String language, String framework) throws Exception {
        mockMvc.perform(post("/api/errors")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content("""
                                {
                                  "title":"%s",
                                  "language":"%s",
                                  "framework":"%s",
                                  "errorMessage":"common error"
                                }
                                """.formatted(title, language, framework)))
                .andExpect(status().isCreated());
    }

    private void assertKeywordCount(String keyword, int expected) throws Exception {
        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("keyword", keyword))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(expected));
    }

    private void assertLanguageCount(String language, int expected) throws Exception {
        mockMvc.perform(get("/api/errors")
                        .header("Authorization", token)
                        .param("language", language))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(expected));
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
